package com.panalsuite.mobile.ui.screens.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.panalsuite.mobile.data.local.entity.TicketEntity
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.toUserMessage
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.notifications.TicketEventNotifier
import com.panalsuite.mobile.notifications.ticketNotifier
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.domain.model.TicketWorkflow
import com.panalsuite.mobile.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommentItem(
    val id: Long,
    val authorName: String,
    val authorRole: Role?,
    val message: String,
    val createdAt: Long,
    val canDelete: Boolean = false
)

data class HistoryItem(
    val id: Long,
    val description: String,
    val authorName: String,
    val createdAt: Long
)

data class TicketDetailUiState(
    val isLoading: Boolean = true,
    val ticket: TicketEntity? = null,
    val requesterName: String = "",
    val assigneeName: String? = null,
    val canManage: Boolean = false,
    val canAssign: Boolean = false,
    val nextStatuses: List<TicketStatus> = emptyList(),
    val comments: List<CommentItem> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val isWorking: Boolean = false,
    val errorMessage: String? = null,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false,
    val isDeleted: Boolean = false
)

private data class ActionState(
    val isRefreshing: Boolean = true,
    val isWorking: Boolean = false,
    val errorMessage: String? = null,
    val isDeleted: Boolean = false
)

data class CommentFormState(
    val text: String = "",
    val error: Int? = null
)

class TicketDetailViewModel(
    private val repository: TicketRepository,
    private val user: UserEntity,
    private val ticketId: Long,
    private val notifier: TicketEventNotifier = TicketEventNotifier.None
) : ViewModel() {

    private val canManage = user.role != Role.REQUESTER
    private val actionState = MutableStateFlow(ActionState())

    val uiState: StateFlow<TicketDetailUiState> = combine(
        repository.observeTicket(ticketId),
        repository.observeUsers(),
        repository.observeComments(ticketId),
        repository.observeHistory(ticketId),
        actionState
    ) { ticket, users, comments, history, action ->
        val usersById = users.associateBy { it.id }
        TicketDetailUiState(
            isLoading = ticket == null && action.isRefreshing,
            isWorking = action.isWorking,
            errorMessage = action.errorMessage,
            isDeleted = action.isDeleted,
            canEdit = ticket != null &&
                    ticket.status != TicketStatus.CLOSED &&
                    isOwnerOrSupervisor(ticket),
            canDelete = ticket != null &&
                    ticket.status == TicketStatus.OPEN &&
                    isOwnerOrSupervisor(ticket),
            ticket = ticket,
            requesterName = ticket?.let { usersById[it.requesterId]?.fullName }.orEmpty(),
            assigneeName = ticket?.assigneeId?.let { usersById[it]?.fullName },
            canManage = canManage,
            canAssign = ticket != null &&
                    user.role == Role.RESOLVER &&
                    ticket.assigneeId != user.id &&
                    ticket.status != TicketStatus.CLOSED,
            nextStatuses = if (ticket != null && canManage) {
                TicketWorkflow.nextStatuses(ticket.status)
            } else {
                emptyList()
            },
            comments = comments.map { comment ->
                val author = usersById[comment.authorId]
                CommentItem(
                    id = comment.id,
                    authorName = author?.fullName.orEmpty(),
                    authorRole = author?.role,
                    message = comment.message,
                    createdAt = comment.createdAt,
                    canDelete = comment.authorId == user.id &&
                            ticket?.status != TicketStatus.CLOSED
                )
            },
            history = history.map { entry ->
                HistoryItem(
                    id = entry.id,
                    description = entry.description,
                    authorName = usersById[entry.authorId]?.fullName.orEmpty(),
                    createdAt = entry.createdAt
                )
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TicketDetailUiState()
    )

    private val _form = MutableStateFlow(CommentFormState())
    val form: StateFlow<CommentFormState> = _form.asStateFlow()

    fun onCommentChange(text: String) {
        _form.update { it.copy(text = text, error = null) }
    }

    init {
        refresh()
    }

    fun refresh() {
        actionState.update { it.copy(isRefreshing = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.refreshTicketDetail(ticketId)
            actionState.update {
                it.copy(
                    isRefreshing = false,
                    errorMessage = result.exceptionOrNull()?.toUserMessage()
                )
            }
        }
    }

    fun onErrorDismissed() {
        actionState.update { it.copy(errorMessage = null) }
    }

    fun onSendComment() {
        val message = _form.value.text
        val error = Validators.validateComment(message)
        if (error != null) {
            _form.update { it.copy(error = error) }
            return
        }
        runAction(onSuccess = { _form.value = CommentFormState() }) {
            repository.addComment(ticketId, user, message)
        }
    }

    fun onStatusChange(newStatus: TicketStatus) {
        val title = uiState.value.ticket?.title.orEmpty()
        runAction(onSuccess = { notifier.ticketStatusChanged(ticketId, title, newStatus) }) {
            repository.changeStatus(ticketId, newStatus, user)
        }
    }

    fun onAssignToMe() {
        runAction { repository.assignToMe(ticketId, user) }
    }

    fun onDeleteTicket() {
        if (actionState.value.isWorking) return
        actionState.update { it.copy(isWorking = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.deleteTicket(ticketId)
            actionState.update {
                it.copy(
                    isWorking = false,
                    isDeleted = result.isSuccess,
                    errorMessage = result.exceptionOrNull()?.toUserMessage()
                )
            }
        }
    }

    fun onDeleteComment(commentId: Long) {
        runAction { repository.deleteComment(ticketId, commentId) }
    }

    private fun isOwnerOrSupervisor(ticket: TicketEntity): Boolean =
        user.role == Role.SUPERVISOR || ticket.requesterId == user.id

    private fun runAction(
        onSuccess: () -> Unit = {},
        action: suspend () -> Result<Unit>
    ) {
        if (actionState.value.isWorking) return
        actionState.update { it.copy(isWorking = true, errorMessage = null) }
        viewModelScope.launch {
            val result = action()
            if (result.isSuccess) onSuccess()
            actionState.update {
                it.copy(
                    isWorking = false,
                    errorMessage = result.exceptionOrNull()?.toUserMessage()
                )
            }
        }
    }

    companion object {
        fun factory(
            repository: TicketRepository,
            user: UserEntity,
            ticketId: Long
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { TicketDetailViewModel(repository, user, ticketId, ticketNotifier()) }
        }
    }
}
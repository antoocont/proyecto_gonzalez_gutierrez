package com.panalsuite.mobile.ui.screens.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.toUserMessage
import com.panalsuite.mobile.data.repository.NewTicket
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.notifications.TicketEventNotifier
import com.panalsuite.mobile.notifications.ticketNotifier
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateTicketUiState(
    val title: String = "",
    val description: String = "",
    val branch: String = "",
    val category: TicketCategory? = null,
    val priority: Priority = Priority.MEDIUM,
    val titleError: Int? = null,
    val descriptionError: Int? = null,
    val branchError: Int? = null,
    val categoryError: Int? = null,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val saveErrorMessage: String? = null,
    val createdTicketId: Long? = null
)

class CreateTicketViewModel(
    private val repository: TicketRepository,
    private val user: UserEntity,
    private val editingTicketId: Long? = null,
    private val notifier: TicketEventNotifier = TicketEventNotifier.None
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTicketUiState(isEditing = editingTicketId != null))
    val uiState: StateFlow<CreateTicketUiState> = _uiState.asStateFlow()

    init {
        editingTicketId?.let { loadTicket(it) }
    }

    private fun loadTicket(ticketId: Long) {
        viewModelScope.launch {
            val ticket = repository.findTicket(ticketId) ?: return@launch
            _uiState.update {
                it.copy(
                    title = ticket.title,
                    description = ticket.description,
                    branch = ticket.branch,
                    category = ticket.category,
                    priority = ticket.priority
                )
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, descriptionError = null) }
    }

    fun onBranchChange(value: String) {
        _uiState.update { it.copy(branch = value, branchError = null) }
    }

    fun onCategorySelect(value: TicketCategory) {
        _uiState.update { it.copy(category = value, categoryError = null) }
    }

    fun onPrioritySelect(value: Priority) {
        _uiState.update { it.copy(priority = value) }
    }

    fun onCreatedHandled() {
        _uiState.update { it.copy(createdTicketId = null) }
    }

    fun onSubmit() {
        val current = _uiState.value
        if (current.isSaving) return

        val titleError = Validators.validateTicketTitle(current.title)
        val descriptionError = Validators.validateTicketDescription(current.description)
        val branchError = Validators.validateBranch(current.branch)
        val categoryError = Validators.validateCategory(current.category)
        val category = current.category

        if (titleError != null || descriptionError != null || branchError != null || category == null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    descriptionError = descriptionError,
                    branchError = branchError,
                    categoryError = categoryError
                )
            }
            return
        }

        val draft = NewTicket(
            title = current.title,
            description = current.description,
            branch = current.branch,
            category = category,
            priority = current.priority
        )
        _uiState.update { it.copy(isSaving = true, saveErrorMessage = null) }
        viewModelScope.launch {
            val result = if (editingTicketId == null) {
                repository.createTicket(requester = user, draft = draft)
            } else {
                repository.updateTicket(editingTicketId, user, draft).map { editingTicketId }
            }
            result.onSuccess { ticketId ->
                if (editingTicketId == null) notifier.ticketCreated(ticketId, draft.title.trim())
                _uiState.value = CreateTicketUiState(
                    isEditing = editingTicketId != null,
                    createdTicketId = ticketId
                )
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, saveErrorMessage = error.toUserMessage())
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: TicketRepository,
            user: UserEntity,
            editingTicketId: Long? = null
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CreateTicketViewModel(repository, user, editingTicketId, ticketNotifier())
            }
        }
    }
}
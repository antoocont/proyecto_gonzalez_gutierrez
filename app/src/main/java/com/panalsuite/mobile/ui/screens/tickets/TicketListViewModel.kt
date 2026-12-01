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
import com.panalsuite.mobile.domain.model.TicketStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TicketListUiState(
    val tickets: List<TicketEntity> = emptyList(),
    val statusFilter: TicketStatus? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

private data class SyncState(
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

class TicketListViewModel(
    private val repository: TicketRepository,
    private val user: UserEntity
) : ViewModel() {

    private val statusFilter = MutableStateFlow<TicketStatus?>(null)
    private val syncState = MutableStateFlow(SyncState())

    val uiState: StateFlow<TicketListUiState> = combine(
        repository.observeTicketsFor(user),
        statusFilter,
        syncState
    ) { tickets, filter, sync ->
        TicketListUiState(
            tickets = if (filter == null) tickets else tickets.filter { it.status == filter },
            statusFilter = filter,
            isRefreshing = sync.isRefreshing,
            errorMessage = sync.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TicketListUiState(isRefreshing = true)
    )

    init {
        refresh()
    }

    fun refresh() {
        if (syncState.value.isRefreshing) return
        syncState.value = SyncState(isRefreshing = true)
        viewModelScope.launch {
            val result = repository.refreshTicketsFor(user)
            syncState.value = SyncState(
                isRefreshing = false,
                errorMessage = result.exceptionOrNull()?.toUserMessage()
            )
        }
    }

    fun onErrorDismissed() {
        syncState.update { it.copy(errorMessage = null) }
    }

    fun onStatusFilterChange(status: TicketStatus?) {
        statusFilter.value = status
    }

    companion object {
        fun factory(repository: TicketRepository, user: UserEntity): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { TicketListViewModel(repository, user) }
            }
    }
}
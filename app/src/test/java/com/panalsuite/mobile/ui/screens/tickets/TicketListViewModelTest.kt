package com.panalsuite.mobile.ui.screens.tickets

import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.panalsuite.mobile.data.remote.RemoteException
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test



class TicketListViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>()
    private val room = MutableStateFlow(
        listOf(
            TestData.ticket(1, TicketStatus.OPEN),
            TestData.ticket(2, TicketStatus.IN_PROGRESS),
            TestData.ticket(3, TicketStatus.OPEN)
        )
    )

    private fun createViewModel(): TicketListViewModel {
        every { repository.observeTicketsFor(TestData.camila) } returns room
        return TicketListViewModel(repository, TestData.camila)
    }

    @Test
    fun init_refreshesFromServerAndShowsTickets() = runTest {
        coEvery { repository.refreshTicketsFor(TestData.camila) } returns Result.success(Unit)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertEquals(3, state.tickets.size)
        assertFalse(state.isRefreshing)
        assertNull(state.errorMessage)
        coVerify(exactly = 1) { repository.refreshTicketsFor(TestData.camila) }
    }

    @Test
    fun refreshFailure_showsErrorButKeepsCachedTickets() = runTest {
        coEvery { repository.refreshTicketsFor(any()) } returns
                Result.failure(RemoteException("No se pudo conectar con el servidor."))
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertEquals("No se pudo conectar con el servidor.", state.errorMessage)
        assertEquals(3, state.tickets.size)

        viewModel.onErrorDismissed()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun statusFilter_showsOnlyMatchingTickets() = runTest {
        coEvery { repository.refreshTicketsFor(any()) } returns Result.success(Unit)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onStatusFilterChange(TicketStatus.OPEN)
        assertEquals(listOf(1L, 3L), viewModel.uiState.value.tickets.map { it.id })
        assertEquals(TicketStatus.OPEN, viewModel.uiState.value.statusFilter)

        viewModel.onStatusFilterChange(null)
        assertEquals(3, viewModel.uiState.value.tickets.size)
    }

    @Test
    fun roomChanges_updateTheListAutomatically() = runTest {
        coEvery { repository.refreshTicketsFor(any()) } returns Result.success(Unit)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        room.value = listOf(TestData.ticket(8))

        assertEquals(listOf(8L), viewModel.uiState.value.tickets.map { it.id })
    }

    @Test
    fun refresh_isIgnoredWhileAnotherRefreshIsRunning() = runTest {
        val pending = CompletableDeferred<Result<Unit>>()
        coEvery { repository.refreshTicketsFor(any()) } coAnswers { pending.await() }
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertTrue(viewModel.uiState.value.isRefreshing)
        viewModel.refresh()
        pending.complete(Result.success(Unit))

        coVerify(exactly = 1) { repository.refreshTicketsFor(any()) }
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun factory_createsViewModel() {
        coEvery { repository.refreshTicketsFor(any()) } returns Result.success(Unit)
        every { repository.observeTicketsFor(any()) } returns room

        val viewModel = TicketListViewModel.factory(repository, TestData.camila)
            .create(TicketListViewModel::class.java, MutableCreationExtras())

        assertTrue(viewModel is TicketListViewModel)
    }
}

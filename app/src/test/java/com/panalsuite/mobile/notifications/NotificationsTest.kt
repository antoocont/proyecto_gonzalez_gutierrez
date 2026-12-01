package com.panalsuite.mobile.notifications

import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import com.panalsuite.mobile.ui.screens.create.CreateTicketViewModel
import com.panalsuite.mobile.ui.screens.tickets.TicketDetailViewModel
import com.panalsuite.mobile.util.NotificationPermissionPolicy
import com.panalsuite.mobile.util.NotificationPermissionStatus
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Prueba el recurso nativo (notificaciones) sin dispositivo: la política del permiso
 * POST_NOTIFICATIONS y que los ViewModels avisen al notificador (simulado con MockK).
 */
class NotificationsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>(relaxed = true)
    private val notifier = mockk<TicketEventNotifier>(relaxed = true)

    @Test
    fun permissionPolicy_coversEveryState() {
        fun resolve(granted: Boolean, canRequest: Boolean, requested: Boolean, rationale: Boolean) =
            NotificationPermissionPolicy.resolve(granted, canRequest, requested, rationale)

        assertEquals(NotificationPermissionStatus.GRANTED, resolve(true, false, true, false))
        assertEquals(NotificationPermissionStatus.NOT_REQUESTED, resolve(false, true, false, false))
        assertEquals(NotificationPermissionStatus.DENIED, resolve(false, true, true, true))
        assertEquals(NotificationPermissionStatus.PERMANENTLY_DENIED, resolve(false, true, true, false))
        assertEquals(NotificationPermissionStatus.PERMANENTLY_DENIED, resolve(false, false, false, false))
    }

    @Test
    fun createTicket_success_notifiesWithTheNewId() = runTest {
        coEvery { repository.createTicket(any(), any()) } returns Result.success(8)
        val viewModel = CreateTicketViewModel(repository, TestData.camila, notifier = notifier)

        viewModel.onTitleChange("  Caja sin red ")
        viewModel.onDescriptionChange("La caja 2 no conecta a la red")
        viewModel.onBranchChange("Tienda Centro")
        viewModel.onCategorySelect(TicketCategory.STORE)
        viewModel.onPrioritySelect(Priority.HIGH)
        viewModel.onSubmit()

        verify { notifier.ticketCreated(8, "Caja sin red") }
    }

    @Test
    fun editTicket_doesNotNotifyCreation() = runTest {
        coEvery { repository.findTicket(6) } returns TestData.ticket(6)
        coEvery { repository.updateTicket(any(), any(), any()) } returns Result.success(Unit)
        val viewModel = CreateTicketViewModel(repository, TestData.camila, 6, notifier)

        viewModel.onSubmit()

        verify(exactly = 0) { notifier.ticketCreated(any(), any()) }
    }

    @Test
    fun statusChange_success_notifiesNewStatus() = runTest {
        every { repository.observeTicket(1) } returns flowOf(TestData.ticket(1, TicketStatus.OPEN))
        every { repository.observeUsers() } returns flowOf(TestData.users)
        every { repository.observeComments(1) } returns flowOf(emptyList())
        every { repository.observeHistory(1) } returns flowOf(emptyList())
        coEvery { repository.refreshTicketDetail(1) } returns Result.success(Unit)
        coEvery { repository.changeStatus(1, TicketStatus.IN_PROGRESS, TestData.diego) } returns Result.success(Unit)
        val viewModel = TicketDetailViewModel(repository, TestData.diego, 1, notifier)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onStatusChange(TicketStatus.IN_PROGRESS)

        verify { notifier.ticketStatusChanged(1, "Ticket 1", TicketStatus.IN_PROGRESS) }
    }

    @Test
    fun statusChange_failure_doesNotNotify() = runTest {
        every { repository.observeTicket(1) } returns flowOf(TestData.ticket(1, TicketStatus.OPEN))
        every { repository.observeUsers() } returns flowOf(TestData.users)
        every { repository.observeComments(1) } returns flowOf(emptyList())
        every { repository.observeHistory(1) } returns flowOf(emptyList())
        coEvery { repository.refreshTicketDetail(1) } returns Result.success(Unit)
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.failure(IllegalStateException())
        val viewModel = TicketDetailViewModel(repository, TestData.diego, 1, notifier)

        viewModel.onStatusChange(TicketStatus.RESOLVED)

        verify(exactly = 0) { notifier.ticketStatusChanged(any(), any(), any()) }
    }

    @Test
    fun noneNotifier_doesNothing() {
        TicketEventNotifier.None.ticketCreated(1, "x")
        TicketEventNotifier.None.ticketStatusChanged(1, "x", TicketStatus.CLOSED)
    }
}

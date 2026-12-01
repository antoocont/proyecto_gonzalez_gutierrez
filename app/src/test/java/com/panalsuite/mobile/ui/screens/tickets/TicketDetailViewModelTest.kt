package com.panalsuite.mobile.ui.screens.tickets

import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.panalsuite.mobile.R
import com.panalsuite.mobile.data.local.entity.TicketEntity
import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.data.remote.RemoteException
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test


class TicketDetailViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>(relaxed = true)
    private val ticketFlow = MutableStateFlow<TicketEntity?>(null)

    private fun TestScope.createViewModel(
        user: UserEntity,
        ticket: TicketEntity?,
        refresh: Result<Unit> = Result.success(Unit)
    ): TicketDetailViewModel {
        ticketFlow.value = ticket
        every { repository.observeTicket(1) } returns ticketFlow
        every { repository.observeUsers() } returns flowOf(TestData.users)
        every { repository.observeComments(1) } returns flowOf(
            listOf(TestData.comment(10, 1, TestData.camila.id), TestData.comment(11, 1, TestData.diego.id))
        )
        every { repository.observeHistory(1) } returns flowOf(listOf(TestData.history(20, 1, TestData.diego.id)))
        coEvery { repository.refreshTicketDetail(1) } returns refresh
        val viewModel = TicketDetailViewModel(repository, user, 1)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun requesterOwner_ofOpenTicket_canEditAndDeleteButNotManage() = runTest {
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1, TicketStatus.OPEN))

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Camila Rojas", state.requesterName)
        assertNull(state.assigneeName)
        assertTrue(state.canEdit)
        assertTrue(state.canDelete)
        assertFalse(state.canManage)
        assertFalse(state.canAssign)
        assertTrue(state.nextStatuses.isEmpty())
        assertTrue(state.comments.first { it.id == 10L }.canDelete)
        assertFalse(state.comments.first { it.id == 11L }.canDelete)
        assertEquals(Role.RESOLVER, state.comments.first { it.id == 11L }.authorRole)
        assertEquals("Diego Fuentes", state.history.single().authorName)
    }

    @Test
    fun resolver_canTakeAndMoveTicketButNotEditIt() = runTest {
        val viewModel = createViewModel(TestData.diego, TestData.ticket(1, TicketStatus.IN_PROGRESS))

        val state = viewModel.uiState.value
        assertTrue(state.canManage)
        assertTrue(state.canAssign)
        assertEquals(listOf(TicketStatus.ON_HOLD, TicketStatus.RESOLVED), state.nextStatuses)
        assertFalse(state.canEdit)
        assertFalse(state.canDelete)
    }

    @Test
    fun resolver_alreadyAssigned_cannotTakeAgain() = runTest {
        val viewModel = createViewModel(
            TestData.diego,
            TestData.ticket(1, TicketStatus.IN_PROGRESS, assigneeId = TestData.diego.id)
        )

        assertFalse(viewModel.uiState.value.canAssign)
        assertEquals("Diego Fuentes", viewModel.uiState.value.assigneeName)
    }

    @Test
    fun supervisor_canEditButNotDeleteTicketInProgress() = runTest {
        val viewModel = createViewModel(TestData.matias, TestData.ticket(1, TicketStatus.IN_PROGRESS))

        assertTrue(viewModel.uiState.value.canEdit)
        assertFalse(viewModel.uiState.value.canDelete)
    }

    @Test
    fun closedTicket_cannotBeEditedDeletedOrCommentedDeleted() = runTest {
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1, TicketStatus.CLOSED))

        val state = viewModel.uiState.value
        assertFalse(state.canEdit)
        assertFalse(state.canDelete)
        assertTrue(state.comments.none { it.canDelete })
    }

    @Test
    fun refreshFailure_withoutCachedTicket_showsErrorAndStopsLoading() = runTest {
        val viewModel = createViewModel(
            TestData.camila,
            ticket = null,
            refresh = Result.failure(RemoteException("No se pudo conectar"))
        )

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.ticket)
        assertEquals("No se pudo conectar", state.errorMessage)

        viewModel.onErrorDismissed()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun sendComment_blank_showsValidationErrorWithoutCallingServer() = runTest {
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onCommentChange("   ")
        viewModel.onSendComment()

        assertEquals(R.string.error_comment_required, viewModel.form.value.error)
        coVerify(exactly = 0) { repository.addComment(any(), any(), any()) }
    }

    @Test
    fun sendComment_success_clearsTheForm() = runTest {
        coEvery { repository.addComment(1, TestData.camila, "Gracias") } returns Result.success(Unit)
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onCommentChange("Gracias")
        viewModel.onSendComment()

        assertEquals("", viewModel.form.value.text)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun sendComment_failure_keepsTextAndShowsError() = runTest {
        coEvery { repository.addComment(any(), any(), any()) } returns
                Result.failure(RemoteException("No se puede comentar un ticket cerrado"))
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onCommentChange("Hola")
        viewModel.onSendComment()

        assertEquals("Hola", viewModel.form.value.text)
        assertEquals("No se puede comentar un ticket cerrado", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun statusChangeAndAssign_callTheRepository() = runTest {
        coEvery { repository.changeStatus(any(), any(), any()) } returns Result.success(Unit)
        coEvery { repository.assignToMe(any(), any()) } returns Result.success(Unit)
        val viewModel = createViewModel(TestData.diego, TestData.ticket(1, TicketStatus.OPEN))

        viewModel.onStatusChange(TicketStatus.IN_PROGRESS)
        viewModel.onAssignToMe()

        coVerify { repository.changeStatus(1, TicketStatus.IN_PROGRESS, TestData.diego) }
        coVerify { repository.assignToMe(1, TestData.diego) }
    }

    @Test
    fun deleteTicket_success_marksAsDeleted() = runTest {
        coEvery { repository.deleteTicket(1) } returns Result.success(Unit)
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onDeleteTicket()

        assertTrue(viewModel.uiState.value.isDeleted)
    }

    @Test
    fun deleteTicket_rejected_showsServerMessage() = runTest {
        coEvery { repository.deleteTicket(1) } returns
                Result.failure(RemoteException("Solo se pueden eliminar tickets en estado Abierto"))
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onDeleteTicket()

        assertFalse(viewModel.uiState.value.isDeleted)
        assertEquals("Solo se pueden eliminar tickets en estado Abierto", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun deleteComment_callsRepository() = runTest {
        coEvery { repository.deleteComment(1, 10) } returns Result.success(Unit)
        val viewModel = createViewModel(TestData.camila, TestData.ticket(1))

        viewModel.onDeleteComment(10)

        coVerify { repository.deleteComment(1, 10) }
    }

    @Test
    fun factory_createsViewModel() {
        every { repository.observeTicket(any()) } returns ticketFlow
        every { repository.observeUsers() } returns flowOf(emptyList())
        every { repository.observeComments(any()) } returns flowOf(emptyList())
        every { repository.observeHistory(any()) } returns flowOf(emptyList())
        coEvery { repository.refreshTicketDetail(any()) } returns Result.success(Unit)

        val viewModel = TicketDetailViewModel.factory(repository, TestData.camila, 1)
            .create(TicketDetailViewModel::class.java, MutableCreationExtras())

        assertTrue(viewModel is TicketDetailViewModel)
    }
}
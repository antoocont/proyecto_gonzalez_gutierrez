package com.panalsuite.mobile.ui.screens.create

import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.panalsuite.mobile.R
import com.panalsuite.mobile.data.remote.RemoteException
import com.panalsuite.mobile.data.repository.NewTicket
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test


class CreateTicketViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<TicketRepository>()

    private fun CreateTicketViewModel.fillValidForm() {
        onTitleChange("Caja sin red")
        onDescriptionChange("La caja 2 no conecta a la red")
        onBranchChange("Tienda Centro")
        onCategorySelect(TicketCategory.STORE)
        onPrioritySelect(Priority.HIGH)
    }

    @Test
    fun submitEmptyForm_showsAllFieldErrors() {
        val viewModel = CreateTicketViewModel(repository, TestData.camila)

        viewModel.onSubmit()

        val state = viewModel.uiState.value
        assertEquals(R.string.error_title_required, state.titleError)
        assertEquals(R.string.error_description_required, state.descriptionError)
        assertEquals(R.string.error_branch_required, state.branchError)
        assertEquals(R.string.error_category_required, state.categoryError)
        assertFalse(state.isSaving)
        coVerify(exactly = 0) { repository.createTicket(any(), any()) }
    }

    @Test
    fun editingAField_clearsItsError() {
        val viewModel = CreateTicketViewModel(repository, TestData.camila)
        viewModel.onSubmit()

        viewModel.onTitleChange("Caja sin red")
        viewModel.onDescriptionChange("La caja 2 no conecta a la red")
        viewModel.onBranchChange("Tienda Centro")
        viewModel.onCategorySelect(TicketCategory.PHARMACY)

        val state = viewModel.uiState.value
        assertNull(state.titleError)
        assertNull(state.descriptionError)
        assertNull(state.branchError)
        assertNull(state.categoryError)
    }

    @Test
    fun submitValidForm_createsTicketAndReturnsItsId() = runTest {
        val expected = NewTicket("Caja sin red", "La caja 2 no conecta a la red", "Tienda Centro",
            TicketCategory.STORE, Priority.HIGH)
        coEvery { repository.createTicket(TestData.camila, expected) } returns Result.success(8)
        val viewModel = CreateTicketViewModel(repository, TestData.camila)
        viewModel.fillValidForm()

        viewModel.onSubmit()

        assertEquals(8L, viewModel.uiState.value.createdTicketId)
        viewModel.onCreatedHandled()
        assertNull(viewModel.uiState.value.createdTicketId)
    }

    @Test
    fun submitFailure_keepsDataAndShowsServerError() = runTest {
        coEvery { repository.createTicket(any(), any()) } returns
                Result.failure(RemoteException("No se pudo conectar con el servidor."))
        val viewModel = CreateTicketViewModel(repository, TestData.camila)
        viewModel.fillValidForm()

        viewModel.onSubmit()

        val state = viewModel.uiState.value
        assertEquals("No se pudo conectar con el servidor.", state.saveErrorMessage)
        assertEquals("Caja sin red", state.title)
        assertFalse(state.isSaving)
    }

    @Test
    fun submitWhileSaving_isIgnored() = runTest {
        val pending = CompletableDeferred<Result<Long>>()
        coEvery { repository.createTicket(any(), any()) } coAnswers { pending.await() }
        val viewModel = CreateTicketViewModel(repository, TestData.camila)
        viewModel.fillValidForm()

        viewModel.onSubmit()
        assertTrue(viewModel.uiState.value.isSaving)
        viewModel.onSubmit()
        pending.complete(Result.success(9))

        coVerify(exactly = 1) { repository.createTicket(any(), any()) }
    }

    @Test
    fun editMode_loadsTicketAndSavesWithPut() = runTest {
        coEvery { repository.findTicket(6) } returns TestData.ticket(6)
        coEvery { repository.updateTicket(6, TestData.camila, any()) } returns Result.success(Unit)
        val viewModel = CreateTicketViewModel(repository, TestData.camila, editingTicketId = 6)

        val loaded = viewModel.uiState.value
        assertTrue(loaded.isEditing)
        assertEquals("Ticket 6", loaded.title)
        assertEquals("Tienda Maipú", loaded.branch)

        viewModel.onSubmit()

        assertEquals(6L, viewModel.uiState.value.createdTicketId)
        coVerify(exactly = 0) { repository.createTicket(any(), any()) }
    }

    @Test
    fun editMode_unknownTicket_keepsEmptyForm() = runTest {
        coEvery { repository.findTicket(99) } returns null

        val viewModel = CreateTicketViewModel(repository, TestData.camila, editingTicketId = 99)

        assertEquals("", viewModel.uiState.value.title)
    }

    @Test
    fun factory_createsViewModel() {
        val viewModel = CreateTicketViewModel.factory(repository, TestData.camila)
            .create(CreateTicketViewModel::class.java, MutableCreationExtras())

        assertFalse(viewModel.uiState.value.isEditing)
    }
}
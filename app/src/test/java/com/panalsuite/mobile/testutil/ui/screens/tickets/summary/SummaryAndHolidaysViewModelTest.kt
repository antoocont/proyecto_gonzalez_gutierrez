package com.panalsuite.mobile.ui.screens.summary

import androidx.lifecycle.viewmodel.MutableCreationExtras
import com.panalsuite.mobile.data.remote.RemoteException
import com.panalsuite.mobile.data.repository.HolidayRepository
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.domain.model.Holiday
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.testutil.MainDispatcherRule
import com.panalsuite.mobile.testutil.TestData
import com.panalsuite.mobile.ui.screens.holidays.HolidaysViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate


class SummaryAndHolidaysViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val ticketRepository = mockk<TicketRepository>()
    private val holidayRepository = mockk<HolidayRepository>()
    private val today = LocalDate.of(2026, 11, 30)

    @Test
    fun summary_calculatesTotalsWorkloadAndRefreshes() = runTest {
        every { ticketRepository.observeTicketsFor(TestData.matias) } returns flowOf(
            listOf(
                TestData.ticket(1, TicketStatus.OPEN, Priority.CRITICAL),
                TestData.ticket(2, TicketStatus.IN_PROGRESS, Priority.HIGH, assigneeId = TestData.diego.id),
                TestData.ticket(3, TicketStatus.IN_PROGRESS, Priority.CRITICAL, assigneeId = TestData.valentina.id),
                TestData.ticket(4, TicketStatus.CLOSED, Priority.CRITICAL, assigneeId = TestData.diego.id)
            )
        )
        every { ticketRepository.observeUsers() } returns flowOf(TestData.users)
        coEvery { ticketRepository.refreshTicketsFor(TestData.matias) } returns Result.success(Unit)

        val viewModel = SummaryViewModel(ticketRepository, TestData.matias)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(4, state.total)
        assertEquals(1, state.unassigned)
        assertEquals(2, state.criticalActive)
        assertEquals(2, state.statusCounts[TicketStatus.IN_PROGRESS])
        assertEquals(0, state.statusCounts[TicketStatus.RESOLVED])
        assertEquals(3, state.priorityCounts[Priority.CRITICAL])
        assertEquals(
            listOf(WorkloadItem("Diego Fuentes", "Soporte TI", 1), WorkloadItem("Valentina Soto", "Infraestructura", 1)),
            state.workload
        )
        coVerify { ticketRepository.refreshTicketsFor(TestData.matias) }
    }

    @Test
    fun summaryFactory_createsViewModel() {
        every { ticketRepository.observeTicketsFor(any()) } returns flowOf(emptyList())
        every { ticketRepository.observeUsers() } returns flowOf(emptyList())
        coEvery { ticketRepository.refreshTicketsFor(any()) } returns Result.success(Unit)

        val viewModel = SummaryViewModel.factory(ticketRepository, TestData.matias)
            .create(SummaryViewModel::class.java, MutableCreationExtras())

        assertTrue(viewModel is SummaryViewModel)
    }

    @Test
    fun holidays_success_buildsReadableItems() = runTest {
        coEvery { holidayRepository.upcomingHolidays() } returns Result.success(
            listOf(
                Holiday(LocalDate.of(2026, 12, 8), "Inmaculada Concepción"),
                Holiday(LocalDate.of(2026, 12, 26), "Feriado en sábado")
            )
        )

        val viewModel = HolidaysViewModel(holidayRepository) { today }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals("Inmaculada Concepción", state.holidays[0].name)
        assertEquals("Martes 8 de diciembre 2026", state.holidays[0].dateLabel)
        assertEquals("En 8 días", state.holidays[0].countdownLabel)
        assertFalse(state.holidays[0].isWeekend)
        assertTrue(state.holidays[1].isWeekend)
    }

    @Test
    fun holidays_failure_showsMessageAndCanRetry() = runTest {
        coEvery { holidayRepository.upcomingHolidays() } returnsMany listOf(
            Result.failure(RemoteException("No se pudieron consultar los feriados.")),
            Result.success(emptyList())
        )

        val viewModel = HolidaysViewModel(holidayRepository) { today }
        assertEquals("No se pudieron consultar los feriados.", viewModel.uiState.value.errorMessage)

        viewModel.onErrorDismissed()
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.load()
        assertTrue(viewModel.uiState.value.holidays.isEmpty())
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun holidays_countdownLabels() {
        assertEquals("Hoy", HolidaysViewModel.countdownLabel(0))
        assertEquals("Mañana", HolidaysViewModel.countdownLabel(1))
        assertEquals("En 25 días", HolidaysViewModel.countdownLabel(25))
    }

    @Test
    fun holidaysFactory_createsViewModel() {
        coEvery { holidayRepository.upcomingHolidays() } returns Result.success(emptyList())

        val viewModel = HolidaysViewModel.factory(holidayRepository)
            .create(HolidaysViewModel::class.java, MutableCreationExtras())

        assertTrue(viewModel is HolidaysViewModel)
    }
}
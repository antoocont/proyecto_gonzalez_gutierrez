package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.remote.holiday.HolidayApi
import com.panalsuite.mobile.data.remote.holiday.HolidayDto
import com.panalsuite.mobile.domain.model.Holiday
import com.panalsuite.mobile.testutil.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

/**
 * Prueba la lógica de la API externa (Nager.Date) simulando HolidayApi con MockK:
 * descarta feriados pasados, completa con el año siguiente, ordena y limita.
 */
class HolidayRepositoryTest {

    private val api = mockk<HolidayApi>()
    private val today = LocalDate.of(2026, 11, 30)
    private val repository = HolidayRepository(api) { today }

    private fun dto(date: String, name: String) = HolidayDto(date, name, name)

    @Test
    fun upcomingHolidays_skipsPastDatesAndAddsNextYear() = runTest {
        coEvery { api.getPublicHolidays(2026, HolidayApi.CHILE) } returns listOf(
            dto("2026-09-18", "Independencia Nacional"),
            dto("2026-12-25", "Navidad"),
            dto("2026-12-08", "Inmaculada Concepción")
        )
        coEvery { api.getPublicHolidays(2027, HolidayApi.CHILE) } returns listOf(
            dto("2027-01-01", "Año Nuevo")
        )

        val result = repository.upcomingHolidays(limit = 8).getOrThrow()

        assertEquals(
            listOf(
                Holiday(LocalDate.of(2026, 12, 8), "Inmaculada Concepción"),
                Holiday(LocalDate.of(2026, 12, 25), "Navidad"),
                Holiday(LocalDate.of(2027, 1, 1), "Año Nuevo")
            ),
            result
        )
    }

    @Test
    fun upcomingHolidays_whenCurrentYearIsEnough_doesNotCallNextYear() = runTest {
        coEvery { api.getPublicHolidays(2026, HolidayApi.CHILE) } returns listOf(
            dto("2026-12-08", "Inmaculada Concepción"),
            dto("2026-12-25", "Navidad")
        )

        val result = repository.upcomingHolidays(limit = 2).getOrThrow()

        assertEquals(2, result.size)
        coVerify(exactly = 0) { api.getPublicHolidays(2027, any()) }
    }

    @Test
    fun upcomingHolidays_removesDuplicatesAndInvalidDates() = runTest {
        coEvery { api.getPublicHolidays(2026, HolidayApi.CHILE) } returns listOf(
            dto("2026-12-25", "Navidad"),
            dto("2026-12-25", "Navidad"),
            HolidayDto("fecha-mala", "Error", "Error")
        )
        coEvery { api.getPublicHolidays(2027, HolidayApi.CHILE) } returns emptyList()

        val result = repository.upcomingHolidays().getOrThrow()

        assertEquals(listOf(Holiday(LocalDate.of(2026, 12, 25), "Navidad")), result)
    }

    @Test
    fun upcomingHolidays_withoutInternet_returnsHolidaySpecificMessage() = runTest {
        coEvery { api.getPublicHolidays(any(), any()) } throws IOException()

        val result = repository.upcomingHolidays()

        assertEquals(
            "No se pudieron consultar los feriados. Revisa tu conexión a internet.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun upcomingHolidays_httpError_isReportedAsFailure() = runTest {
        coEvery { api.getPublicHolidays(any(), any()) } throws TestData.httpError(500, "no es json")

        val result = repository.upcomingHolidays()

        assertTrue(result.isFailure)
        assertEquals("Error del servidor (500)", result.exceptionOrNull()?.message)
    }
}

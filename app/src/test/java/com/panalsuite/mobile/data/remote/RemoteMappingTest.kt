package com.panalsuite.mobile.data.remote

import com.panalsuite.mobile.data.remote.holiday.HolidayDto
import com.panalsuite.mobile.data.remote.holiday.toHoliday
import com.panalsuite.mobile.data.remote.ticket.toEntity
import com.panalsuite.mobile.domain.model.Holiday
import com.panalsuite.mobile.testutil.TestData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.LocalDate


class RemoteMappingTest {

    @Test
    fun apiCall_success_wrapsValue() = runTest {
        assertEquals(42, apiCall { 42 }.getOrNull())
    }

    @Test
    fun apiCall_httpError_usesMessageSentBySpringBoot() = runTest {
        val result = apiCall<Unit> {
            throw TestData.httpError(404, """{"status":404,"message":"No existe el ticket con id 99"}""")
        }

        assertEquals("No existe el ticket con id 99", result.exceptionOrNull()?.message)
    }

    @Test
    fun apiCall_httpErrorWithoutJson_usesStatusCode() = runTest {
        val result = apiCall<Unit> { throw TestData.httpError(502, "<html>Bad gateway</html>") }

        assertEquals("Error del servidor (502)", result.exceptionOrNull()?.message)
    }

    @Test
    fun apiCall_httpErrorWithBlankMessage_usesStatusCode() = runTest {
        val result = apiCall<Unit> { throw TestData.httpError(500, """{"message":""}""") }

        assertEquals("Error del servidor (500)", result.exceptionOrNull()?.message)
    }

    @Test
    fun apiCall_customNoConnectionMessage() = runTest {
        val result = apiCall<Unit>(noConnectionMessage = "Sin internet") { throw IOException() }

        assertEquals("Sin internet", result.exceptionOrNull()?.message)
    }

    @Test
    fun toUserMessage_unknownError_isGeneric() {
        assertEquals(MESSAGE_UNEXPECTED, IllegalStateException("x").toUserMessage())
        assertEquals("Detalle", RemoteException("Detalle").toUserMessage())
    }

    @Test
    fun ticketDtos_mapToRoomEntities() {
        assertEquals(TestData.ticket(5, assigneeId = 3), TestData.ticketDto(5, assigneeId = 3).toEntity())
        assertEquals(TestData.comment(1, 5, 3), TestData.commentDto(1, 5, 3).toEntity())
        assertEquals(TestData.history(2, 5, 1), TestData.historyDto(2, 5, 1).toEntity())
    }

    @Test
    fun holidayDto_mapsDateAndPrefersSpanishName() {
        val holiday = HolidayDto("2026-12-08", "Inmaculada Concepción", "Immaculate Conception").toHoliday()

        assertEquals(Holiday(LocalDate.of(2026, 12, 8), "Inmaculada Concepción"), holiday)
    }

    @Test
    fun holidayDto_withoutLocalName_usesEnglishName() {
        val holiday = HolidayDto("2026-12-25", " ", "Christmas Day").toHoliday()

        assertEquals("Christmas Day", holiday?.name)
    }

    @Test
    fun holidayDto_invalidData_isDiscarded() {
        assertNull(HolidayDto("31-12-2026", "Mal formato", null).toHoliday())
        assertNull(HolidayDto(null, "Sin fecha", null).toHoliday())
        assertNull(HolidayDto("2026-12-25", null, null).toHoliday())
    }
}
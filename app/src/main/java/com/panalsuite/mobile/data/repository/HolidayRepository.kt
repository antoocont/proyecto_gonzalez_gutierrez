package com.panalsuite.mobile.data.repository

import com.panalsuite.mobile.data.remote.apiCall
import com.panalsuite.mobile.data.remote.holiday.HolidayApi
import com.panalsuite.mobile.data.remote.holiday.toHoliday
import com.panalsuite.mobile.domain.model.Holiday
import java.time.LocalDate

class HolidayRepository(
    private val holidayApi: HolidayApi,
    private val today: () -> LocalDate = { LocalDate.now() }
) {

    suspend fun upcomingHolidays(limit: Int = DEFAULT_LIMIT): Result<List<Holiday>> =
        apiCall(noConnectionMessage = MESSAGE_NO_INTERNET) {
            val now = today()
            val thisYear = fetchYear(now.year).filter { !it.date.isBefore(now) }
            val holidays =
                if (thisYear.size >= limit) thisYear else thisYear + fetchYear(now.year + 1)
            holidays
                .distinctBy { it.date to it.name }
                .sortedBy { it.date }
                .take(limit)
        }

    private suspend fun fetchYear(year: Int): List<Holiday> =
        holidayApi.getPublicHolidays(year, HolidayApi.CHILE).mapNotNull { it.toHoliday() }

    private companion object {
        const val DEFAULT_LIMIT = 8
        const val MESSAGE_NO_INTERNET =
            "No se pudieron consultar los feriados. Revisa tu conexión a internet."
    }
}
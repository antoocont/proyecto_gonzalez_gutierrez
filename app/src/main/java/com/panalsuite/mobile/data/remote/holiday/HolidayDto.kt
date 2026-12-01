package com.panalsuite.mobile.data.remote.holiday

import com.panalsuite.mobile.domain.model.Holiday
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class HolidayDto(
    val date: String?,
    val localName: String?,
    val name: String?
)

fun HolidayDto.toHoliday(): Holiday? {
    val parsedDate = try {
        date?.let { LocalDate.parse(it) }
    } catch (exception: DateTimeParseException) {
        null
    }
    val label = localName?.takeIf { it.isNotBlank() } ?: name?.takeIf { it.isNotBlank() }
    return if (parsedDate != null && label != null) Holiday(parsedDate, label) else null
}
package com.panalsuite.mobile.ui.screens.holidays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.panalsuite.mobile.data.remote.toUserMessage
import com.panalsuite.mobile.data.repository.HolidayRepository
import com.panalsuite.mobile.domain.model.Holiday
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class HolidayItem(
    val name: String,
    val dateLabel: String,
    val countdownLabel: String,
    val isWeekend: Boolean
)

data class HolidaysUiState(
    val isLoading: Boolean = true,
    val holidays: List<HolidayItem> = emptyList(),
    val errorMessage: String? = null
)

class HolidaysViewModel(
    private val repository: HolidayRepository,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(HolidaysUiState())
    val uiState: StateFlow<HolidaysUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            repository.upcomingHolidays()
                .onSuccess { holidays ->
                    val now = today()
                    _uiState.value = HolidaysUiState(
                        isLoading = false,
                        holidays = holidays.map { it.toItem(now) }
                    )
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.toUserMessage())
                    }
                }
        }
    }

    fun onErrorDismissed() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        private val DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", Locale.forLanguageTag("es-CL"))

        fun factory(repository: HolidayRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HolidaysViewModel(repository) }
        }

        internal fun Holiday.toItem(now: LocalDate): HolidayItem {
            val days = ChronoUnit.DAYS.between(now, date)
            return HolidayItem(
                name = name,
                dateLabel = date.format(DATE_FORMAT).replaceFirstChar { it.uppercase() },
                countdownLabel = countdownLabel(days),
                isWeekend = date.dayOfWeek.value >= 6
            )
        }

        internal fun countdownLabel(days: Long): String = when {
            days <= 0L -> "Hoy"
            days == 1L -> "Mañana"
            else -> "En $days días"
        }
    }
}
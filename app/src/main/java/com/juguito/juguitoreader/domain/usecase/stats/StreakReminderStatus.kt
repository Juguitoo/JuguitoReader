package com.juguito.juguitoreader.domain.usecase.stats

import com.juguito.juguitoreader.domain.model.DailyReading
import java.time.LocalDate
import java.time.format.DateTimeParseException

internal data class StreakReminderStatus(val streak: Int, val hasRowToday: Boolean, val readToday: Boolean) {
    val eligible: Boolean get() = streak > 0 && !hasRowToday
}

internal fun streakReminderStatus(readings: List<DailyReading>, today: LocalDate): StreakReminderStatus {
    val days = readings.mapNotNullTo(mutableSetOf()) { reading ->
        if (reading.timeSpentMillis <= 0) return@mapNotNullTo null
        try {
            LocalDate.parse(reading.date)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    val date = today.toString()
    return StreakReminderStatus(currentStreak(days, today), readings.any { it.date == date }, today in days)
}

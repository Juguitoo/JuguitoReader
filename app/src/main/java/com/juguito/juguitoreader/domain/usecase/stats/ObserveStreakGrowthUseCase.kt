package com.juguito.juguitoreader.domain.usecase.stats

import com.juguito.juguitoreader.domain.model.ReadingDayAdded
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject

data class StreakGrowth(val days: Int, val previousBest: Int, val end: LocalDate, val recentDays: Set<LocalDate>)

class ObserveStreakGrowthUseCase @Inject constructor(private val repository: DailyReadingRepository) {
    operator fun invoke(): Flow<StreakGrowth> =
        repository.readingDaysAdded.mapNotNull(::streakGrowth).flowOn(Dispatchers.Default)
}

internal fun streakGrowth(change: ReadingDayAdded): StreakGrowth? {
    val added = change.date.asDate() ?: return null
    val dates = change.dates.mapNotNullTo(mutableSetOf()) { it.asDate() }
    val before = dates - added
    val days = currentStreak(dates, change.today)
    if (days <= currentStreak(before, change.today)) return null
    val end = if (change.today in dates) change.today else change.today.minusDays(1)
    return StreakGrowth(days, bestCurrentStreak(before), end, dates.filterTo(mutableSetOf()) { it in end.minusDays(6)..end })
}

private fun String.asDate(): LocalDate? = try {
    LocalDate.parse(this)
} catch (_: DateTimeParseException) {
    null
}

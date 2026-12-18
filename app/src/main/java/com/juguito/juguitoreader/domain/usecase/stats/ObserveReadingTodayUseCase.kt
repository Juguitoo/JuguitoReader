package com.juguito.juguitoreader.domain.usecase.stats

import com.juguito.juguitoreader.domain.usecase.dailyReading.GetDailyReadingsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.time.Duration
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlin.math.ceil

data class ReadingToday(val streak: Int, val minutes: Int)

class ObserveReadingTodayUseCase @Inject constructor(
    private val getDailyReadings: GetDailyReadingsUseCase
) {
    operator fun invoke(): Flow<ReadingToday> = combine(getDailyReadings(), localDay) { readings, today ->
        val date = today.toString()
        val millis = readings.sumOf { if (it.date == date) it.timeSpentMillis else 0L }
        ReadingToday(
            streak = streakReminderStatus(readings, today).streak,
            minutes = ceil(millis / 60_000.0).toInt()
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private val localDay = flow {
        while (true) {
            val now = ZonedDateTime.now()
            val today = now.toLocalDate()
            emit(today)
            val midnight = today.plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1L))
        }
    }
}

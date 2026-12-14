package com.juguito.juguitoreader.utils

import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.averageReadingSpeed

private const val FALLBACK_WPM = 250
private const val MIN_HISTORY_MILLIS = 5 * 60_000L

fun resolveWpm(sessions: List<DailyReading>): Int =
    sessions.averageReadingSpeed(MIN_HISTORY_MILLIS) ?: FALLBACK_WPM

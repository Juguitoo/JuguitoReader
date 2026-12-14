package com.juguito.juguitoreader.domain.model

class DailyReading(
    val bookId: Int,
    val date: String,
    val timeSpentMillis: Long,
    val reachedPercentage: Float,
    val readingSpeed: Int,
    val measuredMillis: Long = if (readingSpeed > 0) timeSpentMillis else 0L
)

fun DailyReading.copy(
    bookId: Int = this.bookId,
    date: String = this.date,
    timeSpentMillis: Long = this.timeSpentMillis,
    reachedPercentage: Float = this.reachedPercentage,
    readingSpeed: Int = this.readingSpeed,
    measuredMillis: Long = this.measuredMillis
): DailyReading {
    return DailyReading(
        bookId = bookId,
        date = date,
        timeSpentMillis = timeSpentMillis,
        reachedPercentage = reachedPercentage,
        readingSpeed = readingSpeed,
        measuredMillis = measuredMillis
    )
}

fun Iterable<DailyReading>.averageReadingSpeed(minimumMillis: Long = 1L): Int? {
    var measured = 0L
    var weighted = 0.0
    for (reading in this) {
        if (reading.measuredMillis <= 0 || reading.readingSpeed <= 0) continue
        measured += reading.measuredMillis
        weighted += reading.readingSpeed.toDouble() * reading.measuredMillis
    }
    return if (measured >= minimumMillis && measured > 0) (weighted / measured).toInt() else null
}

fun DailyReading.withReaderSession(session: DailyReading): DailyReading = session.copy(
    timeSpentMillis = timeSpentMillis + session.timeSpentMillis,
    measuredMillis = measuredMillis + session.measuredMillis,
    readingSpeed = listOf(this, session).averageReadingSpeed() ?: 0
)

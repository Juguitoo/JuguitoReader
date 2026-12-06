package com.juguito.juguitoreader.domain.model

class DailyReading(
    val bookId: Int,
    val date: String,
    val timeSpentMillis: Long,
    val reachedPercentage: Float,
    val readingSpeed: Int
)

fun DailyReading.copy(
    bookId: Int = this.bookId,
    date: String = this.date,
    timeSpentMillis: Long = this.timeSpentMillis,
    reachedPercentage: Float = this.reachedPercentage,
    readingSpeed: Int = this.readingSpeed
): DailyReading {
    return DailyReading(
        bookId = bookId,
        date = date,
        timeSpentMillis = timeSpentMillis,
        reachedPercentage = reachedPercentage,
        readingSpeed = readingSpeed
    )
}

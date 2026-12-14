package com.juguito.juguitoreader.domain.model

import com.juguito.juguitoreader.domain.enums.ProgressUnit
import kotlin.math.roundToInt

class ReadingProgress (
    val bookId: Int,
    val progressUnit: ProgressUnit,
    val totalValue: Int?,
    val currentValue: Int?,
    val scrollPosition: Float,
    val lastReadAt: Long
) {
    val percentage: Int?
        get() {
            val current = currentValue ?: return null
            val total = totalValue?.takeIf { it > 0 } ?: return null
            if (current < 0) return null

            val offset = if (progressUnit == ProgressUnit.DIGITAL) {
                scrollPosition.coerceIn(0f, 1f)
            } else {
                0f
            }

            val roundedPercentage = (((current + offset) * 100f) / total).roundToInt()
            val maxPercentage = if (progressUnit != ProgressUnit.DIGITAL && current < total) {
                99
            } else {
                100
            }

            return roundedPercentage.coerceIn(0, maxPercentage)
        }
}

fun ReadingProgress.copy(
    bookId: Int = this.bookId,
    progressUnit: ProgressUnit = this.progressUnit,
    totalValue: Int? = this.totalValue,
    currentValue: Int? = this.currentValue,
    scrollPosition: Float = this.scrollPosition,
    lastReadAt: Long = this.lastReadAt
): ReadingProgress {
    return ReadingProgress(
        bookId = bookId,
        progressUnit = progressUnit,
        totalValue = totalValue,
        currentValue = currentValue,
        scrollPosition = scrollPosition,
        lastReadAt = lastReadAt
    )
}

fun ReadingProgress.hasSamePersistedValues(other: ReadingProgress): Boolean =
    bookId == other.bookId &&
            totalValue == other.totalValue &&
            currentValue == other.currentValue &&
            scrollPosition == other.scrollPosition &&
            progressUnit == other.progressUnit

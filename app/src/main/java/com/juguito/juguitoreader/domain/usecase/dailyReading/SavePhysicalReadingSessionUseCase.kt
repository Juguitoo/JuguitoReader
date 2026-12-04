package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import javax.inject.Inject

class SavePhysicalReadingSessionUseCase @Inject constructor(
    private val repository: DailyReadingRepository
) {
    suspend operator fun invoke(
        bookId: Int,
        date: LocalDate,
        elapsedMillis: Long,
        progress: ReadingProgress?
    ): Result<Unit> {
        if (progress != null) {
            val current = progress.currentValue
            val total = progress.totalValue
            if (progress.bookId != bookId || progress.progressUnit == ProgressUnit.DIGITAL ||
                current == null || total == null || total <= 0 || current !in 0..total
            ) {
                return Result.failure(JuguitoException(R.string.session_invalid_progress))
            }
        }

        return try {
            repository.savePhysicalReadingSession(
                DailyReading(
                    bookId = bookId,
                    date = date.toString(),
                    timeSpentMillis = elapsedMillis.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
                    reachedPercentage = 0f,
                    readingSpeed = 0
                ),
                progress
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: JuguitoException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.error_save_reading_session))
        }
    }
}

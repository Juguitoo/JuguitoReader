package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject

class AddManualDailyReadingUseCase @Inject constructor(
    private val repository: DailyReadingRepository
) {
    suspend operator fun invoke(bookId: Int, date: String, durationMillis: Long): Result<Unit> {
        if (durationMillis <= 0L) {
            return Result.failure(JuguitoException(R.string.session_invalid_duration))
        }

        val readingDate = try {
            LocalDate.parse(date)
        } catch (_: DateTimeParseException) {
            return Result.failure(JuguitoException(R.string.session_invalid_date))
        }

        if (readingDate.isAfter(LocalDate.now())) {
            return Result.failure(JuguitoException(R.string.session_invalid_date))
        }

        return try {
            repository.addManualDailyReading(
                DailyReading(
                    bookId = bookId,
                    date = date,
                    timeSpentMillis = durationMillis,
                    reachedPercentage = 0f,
                    readingSpeed = 0
                )
            )
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.error_save_reading_session))
        }
    }
}

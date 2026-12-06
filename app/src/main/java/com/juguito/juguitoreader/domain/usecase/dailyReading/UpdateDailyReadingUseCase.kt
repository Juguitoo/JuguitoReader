package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import javax.inject.Inject

class UpdateDailyReadingUseCase @Inject constructor(
    private val repository: DailyReadingRepository
) {
    suspend operator fun invoke(bookId: Int, date: String, totalMillis: Int): Result<Unit> {
        return try {
            val result = repository.updateDailyReading(bookId, date, totalMillis)
            if (result) {
                Result.success(Unit)
            } else Result.failure(JuguitoException(R.string.daily_reading_not_found))
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.error_update_daily_reading))
        }
    }
}
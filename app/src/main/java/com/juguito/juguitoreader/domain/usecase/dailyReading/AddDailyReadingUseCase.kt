package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class AddDailyReadingUseCase @Inject constructor(
    private val repository: DailyReadingRepository
) {
    suspend operator fun invoke(dailyReading: DailyReading): Result<Unit> {
        return try {
            repository.addReaderSession(dailyReading)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.error_save_reading_session))
        }
    }
}

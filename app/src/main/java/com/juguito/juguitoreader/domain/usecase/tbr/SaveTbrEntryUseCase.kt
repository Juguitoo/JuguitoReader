package com.juguito.juguitoreader.domain.usecase.tbr

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.domain.repository.TbrRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class SaveTbrEntryUseCase @Inject constructor(private val repository: TbrRepository) {
    suspend operator fun invoke(entry: TbrEntry): Result<Unit> {
        if (entry.title.isBlank()) return Result.failure(JuguitoException(R.string.error_title_empty))
        return try {
            repository.save(entry.copy(
                title = entry.title.trim(),
                author = entry.author.trim(),
                series = entry.series.trim(),
                genre = entry.genre.trim()
            ))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: JuguitoException) {
            Result.failure(e)
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.tbr_save_error))
        }
    }
}

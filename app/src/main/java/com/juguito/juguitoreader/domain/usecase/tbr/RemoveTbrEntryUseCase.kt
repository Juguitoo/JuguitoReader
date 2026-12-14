package com.juguito.juguitoreader.domain.usecase.tbr

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.repository.TbrRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class RemoveTbrEntryUseCase @Inject constructor(private val repository: TbrRepository) {
    suspend operator fun invoke(id: Long): Result<Unit> {
        return try {
            repository.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(JuguitoException(R.string.tbr_remove_error))
        }
    }
}

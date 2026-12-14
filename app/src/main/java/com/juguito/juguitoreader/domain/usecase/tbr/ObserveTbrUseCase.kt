package com.juguito.juguitoreader.domain.usecase.tbr

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.domain.repository.TbrRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveTbrUseCase @Inject constructor(private val repository: TbrRepository) {
    operator fun invoke(): Flow<Result<List<TbrEntry>>> = repository.observeEntries()
        .map { Result.success(it) }
        .catch { emit(Result.failure(JuguitoException(R.string.tbr_load_error))) }
}

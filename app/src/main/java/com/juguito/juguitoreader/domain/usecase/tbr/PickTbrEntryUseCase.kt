package com.juguito.juguitoreader.domain.usecase.tbr

import com.juguito.juguitoreader.domain.model.TbrEntry
import javax.inject.Inject

class PickTbrEntryUseCase @Inject constructor() {
    operator fun invoke(entries: List<TbrEntry>): Result<TbrEntry?> = Result.success(entries.randomOrNull())
}

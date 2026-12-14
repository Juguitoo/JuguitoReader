package com.juguito.juguitoreader.domain.repository

import com.juguito.juguitoreader.domain.model.TbrEntry
import kotlinx.coroutines.flow.Flow

interface TbrRepository {
    fun observeEntries(): Flow<List<TbrEntry>>
    suspend fun save(entry: TbrEntry)
    suspend fun remove(id: Long)
}

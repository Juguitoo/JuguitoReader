package com.juguito.juguitoreader.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.juguito.juguitoreader.data.local.entity.TbrEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TbrDAO {
    @Query("SELECT * FROM tbr_entries ORDER BY id DESC")
    fun observeEntries(): Flow<List<TbrEntryEntity>>

    @Query("SELECT cover_name FROM tbr_entries WHERE id = :id")
    suspend fun coverName(id: Long): String?

    @Query("SELECT cover_name FROM tbr_entries WHERE cover_name IS NOT NULL")
    suspend fun coverNames(): List<String>

    @Insert
    suspend fun insert(entry: TbrEntryEntity)

    @Update
    suspend fun update(entry: TbrEntryEntity): Int

    @Query("DELETE FROM tbr_entries WHERE id = :id")
    suspend fun delete(id: Long): Int
}

package com.juguito.juguitoreader.domain.repository

import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.ReadingDayAdded
import com.juguito.juguitoreader.domain.model.ReadingProgress
import kotlinx.coroutines.flow.Flow

interface DailyReadingRepository {

    val readingDaysAdded: Flow<ReadingDayAdded>
    fun getAllBookDailyReadings(bookId: Int): Flow<List<DailyReading>>
    fun getAllDailyReadings(): Flow<List<DailyReading>>
    suspend fun getDailyReadingByIdAndDate(bookId: Int, date: String): DailyReading?
    suspend fun saveDailyReading(dailyReading: DailyReading): Long
    suspend fun addReaderSession(session: DailyReading)
    suspend fun addManualDailyReading(dailyReading: DailyReading)
    suspend fun savePhysicalReadingSession(dailyReading: DailyReading, progress: ReadingProgress?)
    suspend fun updateDailyReading(bookId: Int, date: String, totalMillis: Long): Boolean
    suspend fun deleteBookDailyReadings(bookId: Int)
    suspend fun deleteBookDailyReading(bookId: Int, date: String)
}

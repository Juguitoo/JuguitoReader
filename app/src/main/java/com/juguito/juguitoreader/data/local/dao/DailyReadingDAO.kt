package com.juguito.juguitoreader.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.juguito.juguitoreader.data.local.entity.DailyReadingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyReadingDAO {

    @Insert
    suspend fun insert(dailyReading: DailyReadingEntity): Long

    @Update
    suspend fun update(dailyReading: DailyReadingEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(dailyReading: DailyReadingEntity): Long

    @Query("""
        UPDATE daily_reading
        SET time_spent_millis = :totalMillis
        WHERE book_id = :bookId AND date = :date
    """)
    suspend fun updateReadingTime(bookId: Int, date: String, totalMillis: Long): Int

    @Query("""
        UPDATE daily_reading
        SET time_spent_millis = CASE
            WHEN :elapsedMillis > 0 AND time_spent_millis > 9223372036854775807 - :elapsedMillis
            THEN 9223372036854775807
            ELSE time_spent_millis + :elapsedMillis
        END
        WHERE book_id = :bookId AND date = :date
    """)
    suspend fun addElapsedTime(bookId: Int, date: String, elapsedMillis: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM daily_reading WHERE date = :date AND time_spent_millis > 0)")
    suspend fun hasReadingOn(date: String): Boolean

    @Query("SELECT DISTINCT date FROM daily_reading WHERE time_spent_millis > 0")
    suspend fun readingDates(): List<String>

    @Query("SELECT * FROM daily_reading WHERE book_id = :bookId")
    fun getAllBookDailyReadings(bookId: Int): Flow<List<DailyReadingEntity>>

    @Query("SELECT * FROM daily_reading")
    fun getAllDailyReadings(): Flow<List<DailyReadingEntity>>

    @Query("SELECT * FROM daily_reading WHERE book_id = :bookId AND date = :date")
    suspend fun getDailyReadingByIdAndDate(bookId: Int, date: String): DailyReadingEntity?

    @Query("DELETE FROM daily_reading WHERE book_id = :bookId")
    suspend fun deleteBookDailyReadings(bookId: Int)

    @Query("DELETE FROM daily_reading WHERE book_id = :bookId AND date = :date")
    suspend fun deleteBookDailyReading(bookId: Int, date: String)
}

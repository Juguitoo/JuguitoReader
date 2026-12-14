package com.juguito.juguitoreader.data.repository

import androidx.room.withTransaction
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.dao.BookDAO
import com.juguito.juguitoreader.data.local.dao.DailyReadingDAO
import com.juguito.juguitoreader.data.local.dao.ReadingProgressDAO
import com.juguito.juguitoreader.data.mapper.toDomain
import com.juguito.juguitoreader.data.mapper.toEntity
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.model.withReaderSession
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DailyReadingRepositoryImpl @Inject constructor(
    private val dailyReadingDAO: DailyReadingDAO,
    private val database: JuguitoReaderDatabase,
    private val bookDAO: BookDAO,
    private val progressDAO: ReadingProgressDAO
) : DailyReadingRepository {
    override fun getAllBookDailyReadings(bookId: Int): Flow<List<DailyReading>> {
        return dailyReadingDAO.getAllBookDailyReadings(bookId).map { list -> list.map { it.toDomain() } }
    }

    override fun getAllDailyReadings(): Flow<List<DailyReading>> {
        return dailyReadingDAO.getAllDailyReadings().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getDailyReadingByIdAndDate(
        bookId: Int,
        date: String
    ): DailyReading? {
        return dailyReadingDAO.getDailyReadingByIdAndDate(bookId, date)?.toDomain()
    }

    override suspend fun saveDailyReading(dailyReading: DailyReading): Long {
        return dailyReadingDAO.insert(dailyReading.toEntity())
    }

    override suspend fun addReaderSession(session: DailyReading) {
        database.withTransaction {
            val previous = getDailyReadingByIdAndDate(session.bookId, session.date)
            if (previous == null) {
                dailyReadingDAO.insert(session.toEntity())
            } else {
                dailyReadingDAO.update(previous.withReaderSession(session).toEntity())
            }
        }
    }

    override suspend fun addManualDailyReading(dailyReading: DailyReading) {
        database.withTransaction {
            insertOrAddElapsedTime(dailyReading)
        }
    }

    override suspend fun savePhysicalReadingSession(dailyReading: DailyReading, progress: ReadingProgress?) {
        database.withTransaction {
            val bookId = dailyReading.bookId
            if (bookDAO.getBookById(bookId)?.book?.isPhysical != true) {
                throw JuguitoException(R.string.error_book_not_found)
            }

            if (dailyReading.timeSpentMillis > 0) {
                insertOrAddElapsedTime(dailyReading)
            }

            if (progress != null) {
                val previous = progressDAO.getReadingProgressById(bookId)?.toDomain()
                if (previous == null) {
                    progressDAO.insertReadingProgress(progress.toEntity())
                } else {
                    val existingPhysical = previous.progressUnit != ProgressUnit.DIGITAL
                    val previousTotal = previous.totalValue?.takeIf { it > 0 }
                    val hasValues = previousTotal != null || (previous.currentValue ?: 0) > 0
                    if (existingPhysical && hasValues &&
                        (previous.progressUnit != progress.progressUnit ||
                            (previousTotal != null && previousTotal != progress.totalValue))
                    ) {
                        throw JuguitoException(R.string.error_update_progress)
                    }
                    progressDAO.updateReadingProgress(progress.toEntity())
                }
            }
        }
    }

    override suspend fun updateDailyReading(bookId: Int, date: String, totalMillis: Long): Boolean {
        return dailyReadingDAO.updateReadingTime(bookId, date, totalMillis) > 0
    }

    private suspend fun insertOrAddElapsedTime(dailyReading: DailyReading) {
        val inserted = dailyReadingDAO.insertIfMissing(dailyReading.toEntity())
        if (inserted == -1L) {
            dailyReadingDAO.addElapsedTime(
                dailyReading.bookId,
                dailyReading.date,
                dailyReading.timeSpentMillis
            )
        }
    }

    override suspend fun deleteBookDailyReadings(bookId: Int) {
        dailyReadingDAO.deleteBookDailyReadings(bookId)
    }

    override suspend fun deleteBookDailyReading(bookId: Int, date: String) {
        dailyReadingDAO.deleteBookDailyReading(bookId, date)
    }
}

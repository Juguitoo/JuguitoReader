package com.juguito.juguitoreader.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.entity.BookEntity
import com.juguito.juguitoreader.data.local.entity.DailyReadingEntity
import com.juguito.juguitoreader.data.repository.DailyReadingRepositoryImpl
import com.juguito.juguitoreader.domain.model.DailyReading
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyReadingDAOTest {
    private lateinit var database: JuguitoReaderDatabase
    private lateinit var dao: DailyReadingDAO
    private lateinit var repository: DailyReadingRepositoryImpl

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JuguitoReaderDatabase::class.java
        ).build()
        dao = database.dailyReadingDAO
        repository = DailyReadingRepositoryImpl(
            dao,
            database,
            database.bookDAO,
            database.readingProgressDAO
        )
        runBlocking {
            database.bookDAO.insertBook(
                BookEntity(id = 1, title = "Book", author = "Author", isPhysical = false, createdAt = 0L)
            )
        }
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun updateReadingTimeChangesOnlyTimeForMatchingBookAndDate() = runBlocking {
        val reading = DailyReadingEntity(
            bookId = 1,
            date = "2026-12-06",
            timeSpentMillis = 300_000,
            reachedPercentage = 42f,
            readingSpeed = 235
        )
        dao.insert(reading)

        val updatedRows = dao.updateReadingTime(1, "2026-12-06", 900_000)
        val updated = dao.getDailyReadingByIdAndDate(1, "2026-12-06")

        assertThat(updatedRows).isEqualTo(1)
        assertThat(updated?.timeSpentMillis).isEqualTo(900_000)
        assertThat(updated?.reachedPercentage).isEqualTo(42f)
        assertThat(updated?.readingSpeed).isEqualTo(235)
    }

    @Test
    fun updateReadingTimeReturnsZeroWhenBookAndDateDoNotMatch() = runBlocking {
        dao.insert(
            DailyReadingEntity(
                bookId = 1,
                date = "2026-12-06",
                timeSpentMillis = 300_000,
                reachedPercentage = 42f,
                readingSpeed = 235
            )
        )

        val updatedRows = dao.updateReadingTime(1, "2026-12-07", 900_000)
        val existing = dao.getDailyReadingByIdAndDate(1, "2026-12-06")

        assertThat(updatedRows).isEqualTo(0)
        assertThat(existing?.timeSpentMillis).isEqualTo(300_000)
    }

    @Test
    fun manualEntriesAndEditsDoNotAffectTheWeightOfReaderSessions() = runBlocking {
        val date = "2026-12-06"
        repository.addManualDailyReading(DailyReading(1, date, 600_000L, 0f, 0))
        repository.addReaderSession(DailyReading(1, date, 120_000L, 20f, 200))
        repository.addManualDailyReading(DailyReading(1, date, 600_000L, 0f, 0))
        repository.updateDailyReading(1, date, 900_000L)
        repository.addReaderSession(DailyReading(1, date, 60_000L, 30f, 350))

        val result = checkNotNull(repository.getDailyReadingByIdAndDate(1, date))
        assertThat(result.timeSpentMillis).isEqualTo(960_000L)
        assertThat(result.measuredMillis).isEqualTo(180_000L)
        assertThat(result.readingSpeed).isEqualTo(250)
        assertThat(result.reachedPercentage).isEqualTo(30f)
    }

    @Test
    fun addManualDailyReadingAddsTimeToExistingDateAndPreservesDigitalMetrics() = runBlocking {
        repository.saveDailyReading(
            DailyReading(1, "2026-12-06", 300_000, 42f, 235)
        )

        repository.addManualDailyReading(
            DailyReading(1, "2026-12-06", 3_600_000, 0f, 0)
        )

        val reading = repository.getDailyReadingByIdAndDate(1, "2026-12-06")
        assertThat(reading?.timeSpentMillis).isEqualTo(3_900_000L)
        assertThat(reading?.reachedPercentage).isEqualTo(42f)
        assertThat(reading?.readingSpeed).isEqualTo(235)
    }
}

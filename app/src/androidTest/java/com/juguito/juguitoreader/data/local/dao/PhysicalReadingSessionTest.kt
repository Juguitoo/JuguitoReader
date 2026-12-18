package com.juguito.juguitoreader.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.entity.BookEntity
import com.juguito.juguitoreader.data.repository.DailyReadingRepositoryImpl
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddPhysicalReadingSessionUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PhysicalReadingSessionTest {
    private lateinit var database: JuguitoReaderDatabase
    private lateinit var repository: DailyReadingRepositoryImpl
    private lateinit var addSession: AddPhysicalReadingSessionUseCase
    private val date = LocalDate.of(2026, 12, 4)

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JuguitoReaderDatabase::class.java
        ).build()
        repository = DailyReadingRepositoryImpl(
            database.dailyReadingDAO, database, database.bookDAO, database.readingProgressDAO
        )
        addSession = AddPhysicalReadingSessionUseCase(repository)
        runBlocking {
            database.bookDAO.insertBook(
                BookEntity(id = 1, title = "Book", author = "Author", isPhysical = true, createdAt = 0L)
            )
        }
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun accumulatesConcurrentSessionsWithoutChangingExistingDailyMetrics() = runBlocking {
        repository.saveDailyReading(DailyReading(1, date.toString(), 10_000, 32f, 250))

        val results = listOf(20_000L, 30_000L).map { elapsed ->
            async { addSession(1, date, elapsed, null) }
        }.awaitAll()

        assertThat(results.all { it.isSuccess }).isTrue()
        val reading = repository.getAllBookDailyReadings(1).first().single()
        assertThat(reading.timeSpentMillis).isEqualTo(60_000)
        assertThat(reading.reachedPercentage).isEqualTo(32f)
        assertThat(reading.readingSpeed).isEqualTo(250)
        assertThat(database.readingProgressDAO.getReadingProgressById(1)).isNull()
    }

    @Test
    fun savesProgressSeparatelyFromDailyMetricsAndBookStatus() = runBlocking {
        val progress = ReadingProgress(1, ProgressUnit.PAGES, 320, 320, 0f, 100L)

        assertThat(addSession(1, date, 10_000, progress).isSuccess).isTrue()
        assertThat(database.readingProgressDAO.getReadingProgressById(1)?.currentValue).isEqualTo(320)
        assertThat(repository.getDailyReadingByIdAndDate(1, date.toString())?.reachedPercentage).isEqualTo(0f)
        assertThat(database.bookDAO.getBookById(1)?.book?.status).isEqualTo(BookStatus.PENDING)
    }

    @Test
    fun rollsBackTimeIfProgressConfigurationChangedBeforeSaving() = runBlocking {
        val pages = ReadingProgress(1, ProgressUnit.PAGES, 100, 40, 0f, 100L)
        val chapters = ReadingProgress(1, ProgressUnit.CHAPTERS, 10, 4, 0f, 200L)
        assertThat(addSession(1, date, 10_000, pages).isSuccess).isTrue()

        assertThat(addSession(1, date, 15_000, chapters).isFailure).isTrue()
        assertThat(repository.getDailyReadingByIdAndDate(1, date.toString())?.timeSpentMillis).isEqualTo(10_000)
        assertThat(addSession(1, date, 15_000, null).isSuccess).isTrue()
        assertThat(repository.getDailyReadingByIdAndDate(1, date.toString())?.timeSpentMillis).isEqualTo(25_000)
    }

    @Test
    fun concurrentPhysicalManualAndDigitalSessionsOnlyCountTheDayOnce() = runBlocking {
        database.bookDAO.insertBook(
            BookEntity(id = 2, title = "EPUB", author = "Author", isPhysical = false, createdAt = 0L)
        )
        val session = DailyReading(2, date.toString(), 10_000, 20f, 100)
        listOf(
            async { repository.addManualDailyReading(session) },
            async { repository.addReaderSession(session) },
            async { addSession(1, date, 10_000, null).getOrThrow() }
        ).awaitAll()
        val added = withTimeout(2000L) { repository.readingDaysAdded.first() }
        assertThat(added.dates).containsExactly(date.toString())
        assertThat(withTimeoutOrNull(150L) { repository.readingDaysAdded.first() }).isNull()
    }

    @Test
    fun progressOnlyAndRolledBackWritesDoNotPublishReadingDays() = runBlocking {
        val pages = ReadingProgress(1, ProgressUnit.PAGES, 100, 40, 0f, 100L)
        val chapters = ReadingProgress(1, ProgressUnit.CHAPTERS, 10, 4, 0f, 200L)
        addSession(1, date, 0, pages).getOrThrow()
        assertThat(addSession(1, date, 10_000, chapters).isFailure).isTrue()
        assertThat(withTimeoutOrNull(150L) { repository.readingDaysAdded.first() }).isNull()
        addSession(1, date, 10_000, null).getOrThrow()
        assertThat(withTimeout(2000L) { repository.readingDaysAdded.first() }.date).isEqualTo(date.toString())
    }
}

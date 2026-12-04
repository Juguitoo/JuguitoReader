package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SavePhysicalReadingSessionUseCaseTest {
    private val repository = mockk<DailyReadingRepository>()
    private val saveSession = SavePhysicalReadingSessionUseCase(repository)
    private val date = LocalDate.of(2026, 12, 4)

    @Test
    fun `saves exact elapsed milliseconds without digital metrics or optional progress`() = runTest {
        coEvery { repository.savePhysicalReadingSession(any(), null) } returns Unit

        assertTrue(saveSession(5, date, 90_750, null).isSuccess)
        coVerify(exactly = 1) {
            repository.savePhysicalReadingSession(
                match {
                    it.bookId == 5 && it.date == "2026-12-04" && it.timeSpentMillis == 90_750 &&
                        it.reachedPercentage == 0f && it.readingSpeed == 0
                },
                null
            )
        }
    }

    @Test
    fun `forwards valid chapter progress and time in one operation`() = runTest {
        val progress = ReadingProgress(5, ProgressUnit.CHAPTERS, 20, 7, 0f, 100)
        coEvery { repository.savePhysicalReadingSession(any(), progress) } returns Unit

        assertTrue(saveSession(5, date, 1_000, progress).isSuccess)
        coVerify(exactly = 1) { repository.savePhysicalReadingSession(any(), progress) }
    }

    @Test
    fun `rejects missing total and out of range values before writing`() = runTest {
        val invalidProgress = listOf(
            ReadingProgress(5, ProgressUnit.PAGES, null, 2, 0f, 100),
            ReadingProgress(5, ProgressUnit.PAGES, 10, 11, 0f, 100),
            ReadingProgress(5, ProgressUnit.DIGITAL, 10, 2, 0f, 100)
        )
        invalidProgress.forEach { progress ->
            val error = saveSession(5, date, 1_000, progress).exceptionOrNull() as JuguitoException
            assertEquals(R.string.session_invalid_progress, error.resId)
        }
        coVerify(exactly = 0) { repository.savePhysicalReadingSession(any(), any()) }
    }

    @Test
    fun `reports a storage failure so the session can be retried`() = runTest {
        coEvery { repository.savePhysicalReadingSession(any(), null) } throws IllegalStateException()

        val error = saveSession(5, date, 1_000, null).exceptionOrNull() as JuguitoException
        assertEquals(R.string.error_save_reading_session, error.resId)
    }
}

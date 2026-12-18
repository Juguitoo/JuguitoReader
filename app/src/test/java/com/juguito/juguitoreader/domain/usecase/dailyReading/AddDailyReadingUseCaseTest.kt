package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.withReaderSession
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.coVerify
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AddDailyReadingUseCaseTest {
    private lateinit var useCase: AddDailyReadingUseCase
    private val repository = mockk<DailyReadingRepository>()

    @Before
    fun setup() {
        useCase = AddDailyReadingUseCase(repository)
    }

    @Test
    fun `invoke records one reader session`() = runTest {
        val session = DailyReading(1, "2026-01-01", 120_000L, 10f, 230)
        coEvery { repository.addReaderSession(any()) } returns Unit
        assertThat(useCase(session).isSuccess).isTrue()
        coVerify(exactly = 1) { repository.addReaderSession(session) }
    }

    @Test
    fun `invoke reports a repository failure`() = runTest {
        coEvery { repository.addReaderSession(any()) } throws IllegalStateException()
        assertThat(useCase(DailyReading(1, "2026-01-01", 300_000, 20f, 200)).isFailure).isTrue()
    }

    @Test
    fun `merging reader sessions ignores manual time in the speed calculation`() {
        val existingSession = DailyReading(
            bookId = 1,
            date = "2026-08-27",
            timeSpentMillis = 1_800_000,
            measuredMillis = 600_000,
            reachedPercentage = 20f,
            readingSpeed = 200
        )
        val newSession = DailyReading(
            bookId = 1,
            date = "2026-08-27",
            timeSpentMillis = 600_000,
            reachedPercentage = 30f,
            readingSpeed = 400
        )

        val combined = existingSession.withReaderSession(newSession)
        assertThat(combined.timeSpentMillis).isEqualTo(2_400_000L)
        assertThat(combined.measuredMillis).isEqualTo(1_200_000L)
        assertThat(combined.readingSpeed).isEqualTo(300)
    }
}

package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class AddManualDailyReadingUseCaseTest {
    private lateinit var useCase: AddManualDailyReadingUseCase
    private val repository = mockk<DailyReadingRepository>()

    @Before
    fun setup() {
        useCase = AddManualDailyReadingUseCase(repository)
    }

    @Test
    fun `invoke saves manual time without estimated metrics`() = runTest {
        val saved = slot<DailyReading>()
        coEvery { repository.addManualDailyReading(capture(saved)) } returns Unit

        val result = useCase(4, "2026-12-06", 90 * 60_000L)

        assertThat(result.isSuccess).isTrue()
        assertThat(saved.captured.bookId).isEqualTo(4)
        assertThat(saved.captured.date).isEqualTo("2026-12-06")
        assertThat(saved.captured.timeSpentMillis).isEqualTo(90 * 60_000L)
        assertThat(saved.captured.readingSpeed).isEqualTo(0)
        assertThat(saved.captured.reachedPercentage).isEqualTo(0f)
    }

    @Test
    fun `invoke rejects zero or negative duration`() = runTest {
        val result = useCase(4, "2026-12-06", 0L)

        assertThat(result.isFailure).isTrue()
        assertThat((result.exceptionOrNull() as JuguitoException).resId)
            .isEqualTo(R.string.session_invalid_duration)
        coVerify(exactly = 0) { repository.addManualDailyReading(any()) }
    }

    @Test
    fun `invoke returns failure when repository throws`() = runTest {
        coEvery { repository.addManualDailyReading(any()) } throws IllegalStateException("database error")

        val result = useCase(4, "2026-12-06", 60_000L)

        assertThat(result.isFailure).isTrue()
        assertThat((result.exceptionOrNull() as JuguitoException).resId)
            .isEqualTo(R.string.error_save_reading_session)
    }
}

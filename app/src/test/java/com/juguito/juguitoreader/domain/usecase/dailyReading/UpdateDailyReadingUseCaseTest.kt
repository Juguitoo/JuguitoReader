package com.juguito.juguitoreader.domain.usecase.dailyReading

import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class UpdateDailyReadingUseCaseTest {
    private lateinit var useCase: UpdateDailyReadingUseCase
    private val repository = mockk<DailyReadingRepository>()

    @Before
    fun setup() {
        useCase = UpdateDailyReadingUseCase(repository)
    }

    @Test
    fun `invoke updates the total time for the requested book and date`() = runTest {
        coEvery { repository.updateDailyReading(7, "2026-12-06", 900_000) } returns true

        val result = useCase(7, "2026-12-06", 900_000)

        assertThat(result.isSuccess).isTrue()
        coVerify(exactly = 1) { repository.updateDailyReading(7, "2026-12-06", 900_000) }
    }

    @Test
    fun `invoke returns not found when no row was updated`() = runTest {
        coEvery { repository.updateDailyReading(7, "2026-12-06", 900_000) } returns false

        val result = useCase(7, "2026-12-06", 900_000)

        assertThat(result.isFailure).isTrue()
        assertThat((result.exceptionOrNull() as JuguitoException).resId)
            .isEqualTo(R.string.daily_reading_not_found)
    }

    @Test
    fun `invoke returns update error when repository throws`() = runTest {
        coEvery { repository.updateDailyReading(7, "2026-12-06", 900_000) } throws
            IllegalStateException("database error")

        val result = useCase(7, "2026-12-06", 900_000)

        assertThat(result.isFailure).isTrue()
        assertThat((result.exceptionOrNull() as JuguitoException).resId)
            .isEqualTo(R.string.error_update_daily_reading)
    }
}

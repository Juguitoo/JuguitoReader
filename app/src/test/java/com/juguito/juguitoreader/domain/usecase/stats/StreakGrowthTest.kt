package com.juguito.juguitoreader.domain.usecase.stats

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.domain.model.ReadingDayAdded
import com.juguito.juguitoreader.domain.repository.DailyReadingRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.LocalDate

class StreakGrowthTest {
    private val today = LocalDate.of(2026, 1, 1)

    private fun change(added: Long, vararg days: Long) = ReadingDayAdded(
        today.plusDays(added).toString(),
        (days.toList() + added).map { today.plusDays(it).toString() },
        today
    )

    @Test
    fun `first reading starts a streak without a previous record`() {
        assertThat(streakGrowth(change(0))).isEqualTo(StreakGrowth(1, 0, today, setOf(today)))
    }

    @Test
    fun `manual session bridges the gap even across years`() {
        val growth = streakGrowth(change(-1, -3, -2, 0))!!
        assertThat(growth.days).isEqualTo(4)
        assertThat(growth.previousBest).isEqualTo(2)
    }

    @Test
    fun `yesterday can extend a live streak and tie a previous record`() {
        val growth = streakGrowth(change(-1, -2, -8, -9))!!
        assertThat(growth.days).isEqualTo(2)
        assertThat(growth.previousBest).isEqualTo(2)
        assertThat(growth.end).isEqualTo(today.minusDays(1))
    }

    @Test
    fun `disconnected past sessions are ignored and a growing streak keeps its previous record`() = runTest {
        val repository = mockk<DailyReadingRepository>()
        every { repository.readingDaysAdded } returns flowOf(change(-4, 0), change(0, -1, -6, -7, -8))
        ObserveStreakGrowthUseCase(repository)().test {
            val result = awaitItem()
            assertThat(result.days).isEqualTo(2)
            assertThat(result.previousBest).isEqualTo(3)
            awaitComplete()
        }
    }
}

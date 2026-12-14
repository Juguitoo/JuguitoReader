package com.juguito.juguitoreader.ui.physicalsession

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddPhysicalReadingSessionUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhysicalReadingSessionViewModelTest {
    private val notifications = mockk<ReadingTimerNotifications>(relaxed = true)
    private val getBook = mockk<GetBookByIdUseCase>()
    private val save = mockk<AddPhysicalReadingSessionUseCase>()
    private var now = 10_000L

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        coEvery { getBook(1) } returns Book(1, "Book", "Author", isPhysical = true)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun session(restored: PhysicalReadingClock? = null): PhysicalReadingSessionViewModel {
        every { notifications.restore(1) } returns restored
        return PhysicalReadingSessionViewModel(
            SavedStateHandle(mapOf("bookId" to 1)), getBook, notifications, save
        ).apply {
            elapsedRealtime = { now }
            onEvent(PhysicalReadingSessionEvent.Foreground)
        }
    }

    @Test
    fun `returning after process death includes background time and saves once`() = runTest {
        val clock = PhysicalReadingClock(accumulatedMillis = 2_000L, startedAtMillis = 1_000L)
        val vm = session(clock)
        advanceUntilIdle()
        vm.onEvent(PhysicalReadingSessionEvent.Background)
        verify { notifications.background(1, "Book", clock) }
        now += 60_000L
        vm.onEvent(PhysicalReadingSessionEvent.Foreground)
        vm.onEvent(PhysicalReadingSessionEvent.Finish)
        coEvery { save(1, any(), 71_000L, null) } returns Result.success(Unit)
        vm.onEvent(PhysicalReadingSessionEvent.SaveTime)
        advanceUntilIdle()
        vm.onEvent(PhysicalReadingSessionEvent.Background)
        vm.onEvent(PhysicalReadingSessionEvent.SaveTime)
        advanceUntilIdle()
        coVerify(exactly = 1) { save(1, any(), 71_000L, null) }
        verify(exactly = 1) { notifications.background(any(), any(), any()) }
    }

    @Test
    fun `restored paused session stays paused and discard prevents another notification`() = runTest {
        val vm = session(PhysicalReadingClock(accumulatedMillis = 5_000L))
        advanceUntilIdle()
        now += 30_000L
        assertThat(vm.uiState.value.clock.isRunning).isFalse()
        assertThat(vm.uiState.value.clock.elapsedAt(now)).isEqualTo(5_000L)
        vm.onEvent(PhysicalReadingSessionEvent.TogglePause)
        vm.onEvent(PhysicalReadingSessionEvent.Back)
        vm.onEvent(PhysicalReadingSessionEvent.Discard)
        vm.onEvent(PhysicalReadingSessionEvent.Background)
        verify(exactly = 0) { notifications.background(any(), any(), any()) }
        coVerify(exactly = 0) { save(any(), any(), any(), any()) }
    }
}

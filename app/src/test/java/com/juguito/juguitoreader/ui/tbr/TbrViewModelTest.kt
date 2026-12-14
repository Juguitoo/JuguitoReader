package com.juguito.juguitoreader.ui.tbr

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.domain.usecase.tbr.*
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TbrViewModelTest {
    private val observe = mockk<ObserveTbrUseCase>()
    private val save = mockk<SaveTbrEntryUseCase>()
    private val remove = mockk<RemoveTbrEntryUseCase>()
    private val entry = TbrEntry(5, "Dune")

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { observe() } returns flowOf(Result.success(listOf(entry)))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `save failure preserves draft and retry closes editor`() = runTest {
        coEvery { save(entry) } returns Result.failure<Unit>(JuguitoException(R.string.tbr_save_error)) andThen Result.success(Unit)
        val vm = TbrViewModel(observe, save, remove)
        vm.uiState.test {
            assertThat(awaitItem().loading).isTrue()
            assertThat(awaitItem().entries).containsExactly(entry)
            vm.onEvent(TbrEvent.Edit(entry))
            vm.onEvent(TbrEvent.Save)
            vm.onEvent(TbrEvent.Save)
            advanceUntilIdle()
            val failed = expectMostRecentItem()
            assertThat(failed.saveError).isNotNull()
            assertThat(failed.draft).isEqualTo(entry)
            vm.onEvent(TbrEvent.Save)
            advanceUntilIdle()
            assertThat(expectMostRecentItem().draft).isNull()
        }
        coVerify(exactly = 2) { save(entry) }
    }

    @Test
    fun `removal requires confirmation and only runs once`() = runTest {
        coEvery { remove(entry.id) } returns Result.success(Unit)
        val vm = TbrViewModel(observe, save, remove)
        vm.effect.test {
            vm.onEvent(TbrEvent.Remove(entry))
            vm.onEvent(TbrEvent.Dismiss)
            vm.onEvent(TbrEvent.ConfirmRemoval)
            advanceUntilIdle()
            expectNoEvents()
            vm.onEvent(TbrEvent.Remove(entry))
            vm.onEvent(TbrEvent.ConfirmRemoval)
            vm.onEvent(TbrEvent.ConfirmRemoval)
            assertThat(awaitItem()).isInstanceOf(UiEffect.ShowSnackbar::class.java)
            assertThat(vm.uiState.value.pendingRemoval).isNull()
        }
        coVerify(exactly = 1) { remove(entry.id) }
    }
}

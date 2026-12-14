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
    private val pick = mockk<PickTbrEntryUseCase>()
    private val entry = TbrEntry(5, "Dune")

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { observe() } returns flowOf(Result.success(listOf(entry)))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `draw and redraw filter the entire list independently of search`() = runTest {
        val winner = entry.copy(genre = "Ciencia ficción", series = "Dune")
        val candidates = listOf(winner, winner.copy(id = 6, title = "Dune II"))
        val entries = candidates + listOf(winner.copy(id = 7, series = "Other"),
            winner.copy(id = 8, genre = "Other"), winner.copy(id = 9, title = "Other", series = "X"))
        every { observe() } returns flowOf(Result.success(entries))
        every { pick(candidates) } returns Result.success(winner)
        val vm = TbrViewModel(observe, save, remove, pick)
        advanceUntilIdle()
        vm.onEvent(TbrEvent.Search("Other"))
        vm.uiState.test {
            val before = awaitItem()
            vm.onEvent(TbrEvent.OpenDraw)
            assertThat(awaitItem().candidates).isEqualTo(entries)
            val filters = TbrFilters(" FICCION ", "du")
            vm.onEvent(TbrEvent.Filter(filters))
            val filtered = awaitItem()
            assertThat(filtered.candidates).isEqualTo(candidates)
            assertThat(filtered.matches).isEqualTo(before.matches)
            vm.onEvent(TbrEvent.Draw)
            assertThat(awaitItem().draw).isEqualTo(TbrDraw(winner, 1))
            vm.onEvent(TbrEvent.Draw)
            assertThat(awaitItem().draw).isEqualTo(TbrDraw(winner, 2))
            vm.onEvent(TbrEvent.OpenDraw)
            assertThat(awaitItem()).isEqualTo(filtered)
            vm.onEvent(TbrEvent.Dismiss)
            assertThat(awaitItem()).isEqualTo(before)
        }
        verify(exactly = 2) { pick(candidates) }
        verify { listOf(save, remove) wasNot Called }
    }

    @Test
    fun `no matches prevents drawing and clearing filters restores the list`() = runTest {
        val vm = TbrViewModel(observe, save, remove, pick)
        advanceUntilIdle()
        vm.onEvent(TbrEvent.OpenDraw)
        vm.onEvent(TbrEvent.Filter(TbrFilters(genre = "Dune")))
        vm.onEvent(TbrEvent.Draw)
        assertThat(vm.uiState.value.candidates).isEmpty()
        verify { pick wasNot Called }
        vm.onEvent(TbrEvent.Filter(TbrFilters()))
        assertThat(vm.uiState.value.candidates).containsExactly(entry)
    }

    @Test
    fun `save failure preserves draft and retry closes editor`() = runTest {
        coEvery { save(entry) } returns Result.failure<Unit>(JuguitoException(R.string.tbr_save_error)) andThen Result.success(Unit)
        val vm = TbrViewModel(observe, save, remove, pick)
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
        val vm = TbrViewModel(observe, save, remove, pick)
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

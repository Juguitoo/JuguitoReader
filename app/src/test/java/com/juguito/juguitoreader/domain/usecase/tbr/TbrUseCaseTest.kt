package com.juguito.juguitoreader.domain.usecase.tbr

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.domain.repository.TbrRepository
import io.mockk.*
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TbrUseCaseTest {
    @Test
    fun `draw returns no book for empty list and the only entry for singleton`() {
        val pick = PickTbrEntryUseCase()
        val entry = TbrEntry(1, "Dune")
        assertThat(pick(emptyList()).getOrThrow()).isNull()
        assertThat(pick(listOf(entry)).getOrThrow()).isEqualTo(entry)
    }

    private val repository = mockk<TbrRepository>(relaxUnitFun = true)
    private val save = SaveTbrEntryUseCase(repository)

    @Test
    fun `blank title fails without writing`() = runTest {
        val error = save(TbrEntry(title = "   ")).exceptionOrNull() as JuguitoException
        assertThat(error.resId).isEqualTo(R.string.error_title_empty)
        coVerify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `title alone is enough and edits trim every field preserving id`() = runTest {
        assertThat(save(TbrEntry(title = " Dune ")).isSuccess).isTrue()
        assertThat(save(TbrEntry(4, " Dune ", " Frank Herbert ", " Dune ", " SF ")).isSuccess).isTrue()
        coVerify {
            repository.save(TbrEntry(title = "Dune"))
            repository.save(TbrEntry(4, "Dune", "Frank Herbert", "Dune", "SF"))
        }
    }

    @Test
    fun `write failures use operation specific messages`() = runTest {
        coEvery { repository.save(any()) } throws IllegalStateException()
        coEvery { repository.remove(2) } throws IllegalStateException()
        val failure = save(TbrEntry(title = "Dune")).exceptionOrNull() as JuguitoException
        assertThat(failure.resId).isEqualTo(R.string.tbr_save_error)
        val removal = RemoveTbrEntryUseCase(repository)(2).exceptionOrNull() as JuguitoException
        assertThat(removal.resId).isEqualTo(R.string.tbr_remove_error)
    }

    @Test
    fun `observation reports entries then a localized failure`() = runTest {
        val entries = listOf(TbrEntry(3, "Dune"))
        every { repository.observeEntries() } returns flow { emit(entries); error("read failed") }
        ObserveTbrUseCase(repository)().test {
            assertThat(awaitItem().getOrThrow()).isEqualTo(entries)
            assertThat((awaitItem().exceptionOrNull() as JuguitoException).resId).isEqualTo(R.string.tbr_load_error)
            awaitComplete()
        }
    }
}

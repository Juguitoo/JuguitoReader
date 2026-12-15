package com.juguito.juguitoreader.ui.reader

import com.juguito.juguitoreader.domain.model.ReaderLayout
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.enums.BookmarkColor
import com.juguito.juguitoreader.domain.enums.BookmarkKind
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.Bookmark
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.domain.model.EpubContent
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.repository.SettingsRepository
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.book.UpdateBookUseCase
import com.juguito.juguitoreader.domain.usecase.bookmark.AddBookmarkUseCase
import com.juguito.juguitoreader.domain.usecase.bookmark.DeleteBookmarkUseCase
import com.juguito.juguitoreader.domain.usecase.bookmark.GetBookBookmarksUseCase
import com.juguito.juguitoreader.domain.usecase.bookmark.NewBookmark
import com.juguito.juguitoreader.domain.usecase.bookmark.UpdateBookmarkUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddManualDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.DeleteBookDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.GetBookDailyReadingsUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.UpdateDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.reader.ParseEpubUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.AddReadingProgressUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.GetReadingProgressByIdUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.UpdateReadingProgressUseCase
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    
    private lateinit var viewModel: ReaderViewModel
    private val getBookByIdUseCase = mockk<GetBookByIdUseCase>()
    private val getReadingProgressByIdUseCase = mockk<GetReadingProgressByIdUseCase>()
    private val getBookDailyReadingsUseCase = mockk<GetBookDailyReadingsUseCase>()
    private val getBookBookmarksUseCase = mockk<GetBookBookmarksUseCase>()
    private val updateReadingProgressUseCase = mockk<UpdateReadingProgressUseCase>()
    private val addReadingProgressUseCase = mockk<AddReadingProgressUseCase>()
    private val addDailyReadingUseCase = mockk<AddDailyReadingUseCase>()
    private val addManualDailyReadingUseCase = mockk<AddManualDailyReadingUseCase>()
    private val updateDailyReadingUseCase = mockk<UpdateDailyReadingUseCase>()
    private val addBookmarkUseCase = mockk<AddBookmarkUseCase>()
    private val updateBookmarkUseCase = mockk<UpdateBookmarkUseCase>()
    private val deleteBookDailyReadingUseCase = mockk<DeleteBookDailyReadingUseCase>()
    private val deleteBookmarkUseCase = mockk<DeleteBookmarkUseCase>()
    private val updateBookUseCase = mockk<UpdateBookUseCase>()
    private val parseEpubUseCase = mockk<ParseEpubUseCase>()
    private val settingsRepository = mockk<SettingsRepository>()
    private val savedStateHandle = SavedStateHandle(mapOf("bookId" to 1))

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        
        every { settingsRepository.textZoomFlow } returns flowOf(100)
        every { settingsRepository.readerFontFlow } returns flowOf("DEFAULT")
        every { settingsRepository.readerLayoutFlow } returns flowOf(ReaderLayout())
        every { settingsRepository.readerThemeFlow } returns flowOf("SEPIA")
        every { settingsRepository.readerBrightnessFlow } returns flowOf(0.5f)
        every { settingsRepository.promptStatusChangeFlow } returns flowOf(true)
        every { settingsRepository.autoStartReadingFlow } returns flowOf(false)
        every { settingsRepository.autoFinishReadingFlow } returns flowOf(false)
        
        coEvery { getBookByIdUseCase(1) } returns Book(id = 1, title = "T", author = "A", isPhysical = false, status = BookStatus.PENDING, localFilePath = "path")
        coEvery { getReadingProgressByIdUseCase(1) } returns ReadingProgress(bookId = 1, progressUnit = ProgressUnit.DIGITAL, totalValue = 10, currentValue = 0, scrollPosition = 0f, lastReadAt = 0L)

        coEvery { updateReadingProgressUseCase(any()) } returns Result.success(Unit)
        coEvery { addReadingProgressUseCase(any()) } returns Result.success(Unit)
        coEvery { addDailyReadingUseCase(any()) } returns Result.success(Unit)
        coEvery { addManualDailyReadingUseCase(any(), any(), any()) } returns Result.success(Unit)
        coEvery { updateDailyReadingUseCase(any(), any(), any()) } returns Result.success(Unit)
        coEvery { deleteBookDailyReadingUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { updateBookUseCase(any()) } returns Result.success(Unit)
        coEvery { getBookDailyReadingsUseCase(any()) } returns flowOf(listOf(DailyReading(1, "0000-00-00", 300, 10f, readingSpeed = 0)))
        every { getBookBookmarksUseCase(any()) } returns flowOf(emptyList())
        coEvery { addBookmarkUseCase(any()) } returns Result.success(1)
        coEvery { updateBookmarkUseCase(any()) } returns Result.success(sampleBookmark())
        coEvery { deleteBookmarkUseCase(any()) } returns Result.success(Unit)

        viewModel = newReaderViewModel()
    }

    private fun newReaderViewModel() = ReaderViewModel(
        getBookByIdUseCase,
        getReadingProgressByIdUseCase,
        getBookDailyReadingsUseCase,
        getBookBookmarksUseCase,
        addReadingProgressUseCase,
        addDailyReadingUseCase,
        addManualDailyReadingUseCase,
        updateDailyReadingUseCase,
        addBookmarkUseCase,
        updateReadingProgressUseCase,
        updateBookmarkUseCase,
        updateBookUseCase,
        deleteBookDailyReadingUseCase,
        deleteBookmarkUseCase,
        parseEpubUseCase,
        settingsRepository,
        savedStateHandle
    )

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.loadReaderViewModel(
        epubContent: EpubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList()),
        progress: ReadingProgress? = null,
        debounceMs: Long = 10L,
        useStandardDispatcher: Boolean = false
    ): ReaderViewModel {
        if (useStandardDispatcher) {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        }

        val resolvedProgress = progress ?: ReadingProgress(
            bookId = 1, progressUnit = ProgressUnit.DIGITAL,
            totalValue = epubContent.spine.size,
            currentValue = 0,
            scrollPosition = 0f,
            lastReadAt = 0L
        )

        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { getReadingProgressByIdUseCase(1) } returns resolvedProgress

        val vm = newReaderViewModel()
        val job = backgroundScope.launch { vm.uiState.collect { } }
        advanceUntilIdle()
        clearMocks(updateReadingProgressUseCase, answers = false, recordedCalls = true)
        vm.progressPersistDebounceMs = debounceMs
        job.cancel()
        return vm
    }

    /** VM con el parseo del EPUB aún pendiente: el estado sigue en Loading hasta `advanceUntilIdle()`. */
    private fun TestScope.createLoadingViewModel(
        epubContent: EpubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
    ): ReaderViewModel {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { getReadingProgressByIdUseCase(1) } returns ReadingProgress(
            bookId = 1, progressUnit = ProgressUnit.DIGITAL,
            totalValue = epubContent.spine.size,
            currentValue = 0,
            scrollPosition = 0f,
            lastReadAt = 0L
        )

        return newReaderViewModel()
    }

    /** Reloj fake inyectado antes de que el load arranque el timer (Main no es Unconfined). */
    private fun TestScope.sessionReadyViewModel(now: () -> Long): ReaderViewModel {
        val vm = createLoadingViewModel()
        vm.currentTimeProvider = now
        backgroundScope.launch { vm.uiState.collect { } }
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `initial state is Loading then Error if parse fails`() = runTest {
        coEvery { parseEpubUseCase(any(), any()) } returns Result.failure(Exception("Parse error"))
        
        viewModel = newReaderViewModel()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state).isInstanceOf(ReaderUiState.Error::class.java)
        }
    }

    @Test
    fun `loadData reconciles stale progress with current EPUB spine`() = runTest {
        val epubContent = EpubContent(
            baseDir = "",
            spine = listOf("ch1", "ch2", "ch3"),
            chaptersTree = emptyList()
        )
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { getReadingProgressByIdUseCase(1) } returns ReadingProgress(
            bookId = 1, progressUnit = ProgressUnit.DIGITAL,
            totalValue = 10,
            currentValue = 9,
            scrollPosition = 0.8f,
            lastReadAt = 0L
        )
        val progressSlot = slot<ReadingProgress>()
        coEvery { updateReadingProgressUseCase(capture(progressSlot)) } returns Result.success(Unit)

        viewModel = newReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(2)
        assertThat(state.readingProgress.totalValue).isEqualTo(3)
        assertThat(state.readingProgress.currentValue).isEqualTo(2)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0f)
        assertThat(state.currentChapterUrl).isEqualTo(
            "https://appassets.androidplatform.net/epub/ch3"
        )
        assertThat(progressSlot.captured.currentValue).isEqualTo(2)
        coVerify(exactly = 1) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    @Test
    fun `loadData does not persist progress when it already matches EPUB spine`() = runTest {
        val epubContent = EpubContent(
            baseDir = "",
            spine = listOf("ch1", "ch2"),
            chaptersTree = emptyList()
        )
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { getReadingProgressByIdUseCase(1) } returns ReadingProgress(
            bookId = 1, progressUnit = ProgressUnit.DIGITAL,
            totalValue = 2,
            currentValue = 1,
            scrollPosition = 0.4f,
            lastReadAt = 0L
        )

        viewModel = newReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(1)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.4f)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    @Test
    fun `onEvent updates settings correctly`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { settingsRepository.saveTextZoom(any()) } returns Unit
        coEvery { settingsRepository.saveReaderTheme(any()) } returns Unit
        coEvery { settingsRepository.saveReaderBrightness(any()) } returns Unit
        
        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnTextZoomChanged(120))
        viewModel.onEvent(ReaderEvent.OnThemeChanged(ReaderTheme.NIGHT))
        viewModel.onEvent(ReaderEvent.OnBrightnessChanged(0.8f))

        val layout = ReaderLayout(footer = emptyList())
        coEvery { settingsRepository.saveReaderLayout(layout) } returns Unit
        viewModel.onEvent(ReaderEvent.OnLayoutChanged(layout))
        coVerify { settingsRepository.saveReaderLayout(layout) }
        coVerify { settingsRepository.saveTextZoom(120) }
        coVerify { settingsRepository.saveReaderTheme("NIGHT") }
        coVerify { settingsRepository.saveReaderBrightness(0.8f) }
    }

    @Test
    fun `onEvent chapter navigation updates progress`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { updateReadingProgressUseCase(any()) } returns Result.success(Unit)
        
        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnNextChapter)
        coVerify { updateReadingProgressUseCase(match { it.currentValue == 1 }) }

        viewModel.onEvent(ReaderEvent.OnPreviousChapter)
        coVerify { updateReadingProgressUseCase(match { it.currentValue == 0 }) }
        
        viewModel.onEvent(ReaderEvent.OnChapterSelected(1))
        coVerify { updateReadingProgressUseCase(match { it.currentValue == 1 }) }
    }

    @Test
    fun `onEvent chapter navigation clears stale time remaining`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { updateReadingProgressUseCase(any()) } returns Result.success(Unit)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnTimeRemainingChanged(0))
        viewModel.onEvent(ReaderEvent.OnNextChapter)

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.timeRemaining).isNull()
        assertThat(state.currentChapterIndex).isEqualTo(1)

        job.cancel()
    }

    @Test
    fun `READER-017 stale JS scroll from previous chapter is ignored`() = runTest {
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnNextChapter)
        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(1f, chapterIndex = 0))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(9_000, chapterIndex = 0))
        viewModel.onEvent(ReaderEvent.OnChapterWordsBaseline(9_000, chapterIndex = 0))
        viewModel.onEvent(ReaderEvent.OnTimeRemainingChanged(3, chapterIndex = 0))

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(1)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0f)
        assertThat(state.accumulatedReadWords).isEqualTo(0)
        assertThat(state.lastReportedChapterWords).isEqualTo(0)
        assertThat(state.timeRemaining).isNull()

        job.cancel()
    }

    @Test
    fun `onEvent OnScrollPositionChanged updates progress after debounce`() = runTest {
        val viewModel = loadReaderViewModel(useStandardDispatcher = true)

        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.7f, -1))
        runCurrent()
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        advanceTimeBy(10)
        runCurrent()

        coVerify(exactly = 1) { updateReadingProgressUseCase(match { it.scrollPosition == 0.7f }) }
    }

    @Test
    fun `multiple scroll events debounce to single persist with latest position`() = runTest {
        val viewModel = loadReaderViewModel(useStandardDispatcher = true)

        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.3f, -1))
        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.5f, -1))
        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.7f, -1))
        runCurrent()

        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        advanceTimeBy(10)
        runCurrent()

        coVerify(exactly = 1) { updateReadingProgressUseCase(match { it.scrollPosition == 0.7f }) }
    }

    @Test
    fun `onEvent OnScrollPositionChanged updates ui state before persist`() = runTest {
        val viewModel = loadReaderViewModel(useStandardDispatcher = true)

        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.7f, -1))
        runCurrent()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.7f)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }
    }

    @Test
    fun `onEvent OnFinishReading flushes pending scroll progress`() = runTest {
        val viewModel = loadReaderViewModel(useStandardDispatcher = true)

        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.7f, -1))
        runCurrent()
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateReadingProgressUseCase(match { it.scrollPosition == 0.7f }) }
    }

    @Test
    fun `onEvent OnBackRequested flushes pending scroll progress`() = runTest {
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = List(10) { "ch$it" }, chaptersTree = emptyList()),
            useStandardDispatcher = true
        )

        viewModel.onEvent(ReaderEvent.OnScrollPositionChanged(0.7f, -1))
        runCurrent()
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        viewModel.onEvent(ReaderEvent.OnBackRequested)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateReadingProgressUseCase(match { it.scrollPosition == 0.7f }) }
    }

    @Test
    fun `onEvent OnToggleControls toggles visibility`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        
        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnToggleControls)

        viewModel.uiState.test {
            val state = awaitItem() as ReaderUiState.Success
            assertThat(state.isControlsVisible).isFalse()
        }
    }

    @Test
    fun `onEvent OnTimeRemainingChanged updates state`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        
        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnTimeRemainingChanged(15))

        viewModel.uiState.test {
            val state = awaitItem() as ReaderUiState.Success
            assertThat(state.timeRemaining).isEqualTo(15)
        }
    }

    @Test
    fun `onEvent OnBackRequested with 20 percent increment`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = List(10) {"ch$it"}, chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnChapterSelected(2))

        viewModel.onEvent(ReaderEvent.OnBackRequested)

        viewModel.uiState.test {
            val state = awaitItem() as ReaderUiState.Success
            assertThat(state.showStatusPrompt).isEqualTo(true)
        }
    }

    @Test
    fun `onEvent OnBackRequested with 15 percent increment`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = List(10) {"ch$it"}, chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnChapterSelected(1))

        viewModel.onEvent(ReaderEvent.OnBackRequested)

        viewModel.uiState.test {
            val state = awaitItem() as ReaderUiState.Success
            assertThat(state.showStatusPrompt).isEqualTo(false)
        }
    }

    @Test
    fun `onEvent OnStatusPromptResult accept`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = List(10) { "ch$it" }, chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { updateBookUseCase(any()) } returns Result.success(Unit)

        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnChapterSelected(2))
        viewModel.onEvent(ReaderEvent.OnBackRequested)

        viewModel.effect.test {
            viewModel.onEvent(ReaderEvent.OnStatusPromptResult(changeToReading = true))

            coVerify(exactly = 1) { updateBookUseCase(match { it.status == BookStatus.READING }) }
            assertThat(awaitItem()).isEqualTo(UiEffect.NavigateBack)
        }
    }

    @Test
    fun `onEvent OnStatusPromptResult reject`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = List(10) { "ch$it" }, chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)
        coEvery { updateBookUseCase(any()) } returns Result.success(Unit)

        viewModel = newReaderViewModel()

        viewModel.onEvent(ReaderEvent.OnChapterSelected(2))
        viewModel.onEvent(ReaderEvent.OnBackRequested)

        viewModel.effect.test {
            viewModel.onEvent(ReaderEvent.OnStatusPromptResult(changeToReading = false))

            coVerify(exactly = 0) { updateBookUseCase(any()) }
            assertThat(awaitItem()).isEqualTo(UiEffect.NavigateBack)
        }
    }

    @Test
    fun `OnReportWordsRead calculates delta correctly and accumulates`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(100, -1))
        var state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.lastReportedChapterWords).isEqualTo(100)
        assertThat(state.accumulatedReadWords).isEqualTo(100)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(150, -1))
        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.lastReportedChapterWords).isEqualTo(150)
        assertThat(state.accumulatedReadWords).isEqualTo(150)

        job.cancel()
    }

    @Test
    fun `READER-011 scrolling backwards adds no words but rereading forward does`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(500, -1))
        var state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(500)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(200, -1))
        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(500)
        assertThat(state.lastReportedChapterWords).isEqualTo(200)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(500, -1))
        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(800)

        job.cancel()
    }

    @Test
    fun `READER-015 restored scroll position is a baseline and credits no words`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnChapterWordsBaseline(600))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(600, -1))

        var state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.lastReportedChapterWords).isEqualTo(600)
        assertThat(state.accumulatedReadWords).isEqualTo(0)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(750, -1))

        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(150)

        job.cancel()
    }

    @Test
    fun `rereading a chapter credits its words again`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(300, -1))
        viewModel.onEvent(ReaderEvent.OnNextChapter)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))
        viewModel.onEvent(ReaderEvent.OnPreviousChapter)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(300, -1))

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(1_000)
        assertThat(state.lastReportedChapterWords).isEqualTo(300)

        job.cancel()
    }

    @Test
    fun `changing chapter keeps accumulated words of the session`() = runTest {
        val epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList())
        coEvery { parseEpubUseCase(any(), any()) } returns Result.success(epubContent)

        viewModel = newReaderViewModel()

        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(200, -1))
        viewModel.onEvent(ReaderEvent.OnNextChapter)

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(200)
        assertThat(state.lastReportedChapterWords).isEqualTo(0)

        job.cancel()
    }

    @Test
    fun `TAR-60 page-sized word delta is credited`() = runTest {
        viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))
        var state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(400)
        assertThat(state.lastReportedChapterWords).isEqualTo(400)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(1_400, -1))
        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(1_400)
        assertThat(state.lastReportedChapterWords).isEqualTo(1_400)

        job.cancel()
    }

    @Test
    fun `TAR-60 oversized scroll delta is discarded but watermark advances`() = runTest {
        viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(4_000, -1))
        var state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(0)
        assertThat(state.lastReportedChapterWords).isEqualTo(4_000)

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(4_300, -1))
        state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(300)
        assertThat(state.lastReportedChapterWords).isEqualTo(4_300)

        job.cancel()
    }

    @Test
    fun `TAR-60 page-by-page reading past the base cap still accumulates`() = runTest {
        viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(800, -1))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(1_200, -1))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(1_600, -1))

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(1_600)
        assertThat(state.lastReportedChapterWords).isEqualTo(1_600)

        job.cancel()
    }

    @Test
    fun `TAR-60 max credited delta scales with text zoom`() = runTest {
        coEvery { settingsRepository.saveTextZoom(any()) } returns Unit
        viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnTextZoomChanged(50))
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(1_500, -1))

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.accumulatedReadWords).isEqualTo(1_500)
        assertThat(state.lastReportedChapterWords).isEqualTo(1_500)

        job.cancel()
    }

    @Test
    fun `resuming with history or images open excludes time until the sheet closes`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }
        val saved = slot<DailyReading>()
        coEvery { addDailyReadingUseCase(capture(saved)) } returns Result.success(Unit)

        viewModel.onEvent(ReaderEvent.OnToggleSessionsDialog)
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        viewModel.onEvent(ReaderEvent.OnStartReading)
        now += 60_000L
        viewModel.onEvent(ReaderEvent.OnToggleSessionsDialog)
        viewModel.onEvent(ReaderEvent.OnToggleImageList)
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        viewModel.onEvent(ReaderEvent.OnStartReading)
        now += 60_000L
        viewModel.onEvent(ReaderEvent.OnCloseLibrarySheet)
        now += 20_000L
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { addDailyReadingUseCase(any()) }
        assertThat(saved.captured.timeSpentMillis).isEqualTo(20_000L)
    }

    @Test
    fun `READER-011 saving a session resets accumulated words`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))

        now = 121_000L
        viewModel.onEvent(ReaderEvent.OnToggleSessionsDialog)
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.showSessionsDialog).isTrue()
        assertThat(state.accumulatedReadWords).isEqualTo(0)
    }

    @Test
    fun `saveCurrentReadingSession calculates reading speed correctly`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))

        now = 121_000L

        val slot = slot<DailyReading>()
        coEvery { addDailyReadingUseCase.invoke(capture(slot)) } returns Result.success(Unit)

        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        assertThat(slot.captured.timeSpentMillis).isEqualTo(120_000)
        assertThat(slot.captured.readingSpeed).isEqualTo(200)
    }

    @Test
    fun `READER-016 short pause is excluded from session duration`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }

        val slot = slot<DailyReading>()
        coEvery { addDailyReadingUseCase.invoke(capture(slot)) } returns Result.success(Unit)

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))

        now = 11_000L
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()
        coVerify(exactly = 0) { addDailyReadingUseCase(any()) }
        assertThat((viewModel.uiState.value as ReaderUiState.Success).accumulatedReadWords).isEqualTo(400)

        now = 121_000L
        viewModel.onEvent(ReaderEvent.OnStartReading)
        now = 141_000L
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { addDailyReadingUseCase(any()) }
        assertThat(slot.captured.timeSpentMillis).isEqualTo(30_000)
        assertThat(slot.captured.readingSpeed).isEqualTo(800)
        assertThat((viewModel.uiState.value as ReaderUiState.Success).accumulatedReadWords).isEqualTo(0)
    }

    @Test
    fun `READER-016 pause over threshold persists without resume`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }

        val slot = slot<DailyReading>()
        coEvery { addDailyReadingUseCase.invoke(capture(slot)) } returns Result.success(Unit)

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))

        now = 21_000L
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { addDailyReadingUseCase(any()) }
        assertThat(slot.captured.timeSpentMillis).isEqualTo(20_000)
        assertThat(slot.captured.readingSpeed).isEqualTo(1_200)
    }

    @Test
    fun `READER-016 back then pause does not persist the session twice`() = runTest {
        var now = 1_000L
        viewModel = sessionReadyViewModel { now }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnReportWordsRead(400, -1))

        now = 121_000L
        viewModel.onEvent(ReaderEvent.OnBackRequested)
        advanceUntilIdle()
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { addDailyReadingUseCase(any()) }
    }

    @Test
    fun `READER-014 session timer starts when loading finishes if reader is already resumed`() = runTest {
        val viewModel = createLoadingViewModel()
        viewModel.currentTimeProvider = { 1_000L }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        assertThat(viewModel.uiState.value).isInstanceOf(ReaderUiState.Loading::class.java)

        advanceUntilIdle()

        val slot = slot<DailyReading>()
        coEvery { addDailyReadingUseCase(capture(slot)) } returns Result.success(Unit)
        viewModel.currentTimeProvider = { 121_000L }

        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 1) { addDailyReadingUseCase(any()) }
        assertThat(slot.captured.timeSpentMillis).isEqualTo(120_000)
    }

    @Test
    fun `READER-014 session timer does not start if reader was paused while loading`() = runTest {
        val viewModel = createLoadingViewModel()
        viewModel.currentTimeProvider = { 1_000L }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        viewModel.currentTimeProvider = { 121_000L }
        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        coVerify(exactly = 0) { addDailyReadingUseCase(any()) }
    }

    @Test
    fun `READER-014 repeated OnStartReading keeps the original session start`() = runTest {
        val viewModel = createLoadingViewModel()
        viewModel.currentTimeProvider = { 1_000L }

        viewModel.onEvent(ReaderEvent.OnStartReading)
        advanceUntilIdle()

        viewModel.currentTimeProvider = { 61_000L }
        viewModel.onEvent(ReaderEvent.OnStartReading)

        val slot = slot<DailyReading>()
        coEvery { addDailyReadingUseCase(capture(slot)) } returns Result.success(Unit)
        viewModel.currentTimeProvider = { 121_000L }

        viewModel.onEvent(ReaderEvent.OnFinishReading)
        advanceUntilIdle()

        assertThat(slot.captured.timeSpentMillis).isEqualTo(120_000)
    }

    @Test
    fun `READER-012 render process gone recreates the WebView and then fails with Error`() = runTest {
        val viewModel = createLoadingViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnRenderProcessGone)
        advanceUntilIdle()
        assertThat((viewModel.uiState.value as ReaderUiState.Success).webViewInstanceKey).isEqualTo(1)

        viewModel.onEvent(ReaderEvent.OnRenderProcessGone)
        advanceUntilIdle()
        assertThat((viewModel.uiState.value as ReaderUiState.Success).webViewInstanceKey).isEqualTo(2)

        viewModel.onEvent(ReaderEvent.OnRenderProcessGone)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isInstanceOf(ReaderUiState.Error::class.java)

        job.cancel()
    }

    @Test
    fun `OnDeleteDailyReading deletes the open book day and keeps progress and the sheet`() = runTest {
        viewModel = loadReaderViewModel()
        viewModel.onEvent(ReaderEvent.OnToggleSessionsDialog)
        advanceUntilIdle()
        clearMocks(addDailyReadingUseCase, answers = false, recordedCalls = true)
        coEvery { addDailyReadingUseCase(any()) } returns Result.success(Unit)

        val before = viewModel.uiState.value as ReaderUiState.Success
        viewModel.onEvent(ReaderEvent.OnDeleteDailyReading(bookId = 99, date = "2026-09-23"))
        advanceUntilIdle()

        val after = viewModel.uiState.value as ReaderUiState.Success
        coVerify(exactly = 1) { deleteBookDailyReadingUseCase(1, "2026-09-23") }
        coVerify(exactly = 0) { addDailyReadingUseCase(any()) }
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }
        assertThat(after.showSessionsDialog).isTrue()
        assertThat(after.readingProgress.currentValue).isEqualTo(before.readingProgress.currentValue)
        assertThat(after.readingProgress.scrollPosition).isEqualTo(before.readingProgress.scrollPosition)
    }

    @Test
    fun `OnDeleteDailyReading shows a snackbar when delete fails`() = runTest {
        coEvery { deleteBookDailyReadingUseCase(any(), any()) } returns Result.failure(
            JuguitoException(R.string.error_delete_reading_session)
        )
        viewModel = loadReaderViewModel()

        viewModel.effect.test {
            viewModel.onEvent(ReaderEvent.OnDeleteDailyReading(bookId = 1, date = "2026-09-23"))

            val effect = awaitItem() as UiEffect.ShowSnackbar
            val message = effect.message as UiText.StringResource
            assertThat(message.resId).isEqualTo(R.string.error_delete_reading_session)
        }
    }

    @Test
    fun `TAR-51 saving a bookmark does not update reading progress`() = runTest {
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList()),
            progress = ReadingProgress(
                bookId = 1, progressUnit = ProgressUnit.DIGITAL,
                totalValue = 2,
                currentValue = 0,
                scrollPosition = 0.3f,
                lastReadAt = 5L
            )
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val slot = slot<NewBookmark>()
        coEvery { addBookmarkUseCase(capture(slot)) } returns Result.success(7)

        viewModel.onEvent(
            ReaderEvent.OnAddBookmark(
                NewBookmark.Highlight(
                    bookId = 99,
                    chapterHref = "otro.xhtml",
                    quote = "frase",
                    prefix = "antes",
                    suffix = "despues",
                    scrollPosition = 0.8f,
                    color = BookmarkColor.GREEN
                )
            )
        )
        advanceUntilIdle()

        val saved = slot.captured as NewBookmark.Highlight
        assertThat(saved.bookId).isEqualTo(1)
        assertThat(saved.chapterHref).isEqualTo("ch1")
        assertThat(saved.color).isEqualTo(BookmarkColor.GREEN)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.readingProgress.currentValue).isEqualTo(0)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.3f)
        assertThat(state.clearSelectionRequest).isEqualTo(1)

        job.cancel()
    }

    @Test
    fun `TAR-51 a rejected bookmark shows a snackbar and keeps the reading point`() = runTest {
        coEvery { addBookmarkUseCase(any()) } returns Result.failure(
            JuguitoException(R.string.error_bookmark_duplicate)
        )
        val viewModel = loadReaderViewModel(
            progress = ReadingProgress(
                bookId = 1, progressUnit = ProgressUnit.DIGITAL,
                totalValue = 1,
                currentValue = 0,
                scrollPosition = 0.3f,
                lastReadAt = 5L
            )
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.effect.test {
            viewModel.onEvent(
                ReaderEvent.OnAddBookmark(
                    NewBookmark.Note(
                        bookId = 1,
                        chapterHref = "ch1",
                        quote = "frase",
                        prefix = "",
                        suffix = "",
                        scrollPosition = 0.2f,
                        color = BookmarkColor.AMBER,
                        noteText = "margen"
                    )
                )
            )

            val effect = awaitItem() as UiEffect.ShowSnackbar
            val message = effect.message as UiText.StringResource
            assertThat(message.resId).isEqualTo(R.string.error_bookmark_duplicate)
        }

        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }
        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.3f)
        assertThat(state.clearSelectionRequest).isEqualTo(0)
        assertThat(state.pendingSelection).isNull()

        job.cancel()
    }

    @Test
    fun `TAR-51 choosing a bookmark in another chapter opens that chapter`() = runTest {
        val bookmark = sampleBookmark(chapterHref = "ch2", scrollPosition = 0.6f)
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList()),
            progress = ReadingProgress(
                bookId = 1, progressUnit = ProgressUnit.DIGITAL,
                totalValue = 2,
                currentValue = 0,
                scrollPosition = 0.3f,
                lastReadAt = 5L
            )
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnToggleBookmarksList)
        viewModel.onEvent(ReaderEvent.OnMoveToBookmark(bookmark))
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(1)
        assertThat(state.showBookmarkList).isFalse()
        assertThat(state.pendingJump).isSameInstanceAs(bookmark)
        assertThat(state.readingProgress.currentValue).isEqualTo(1)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0f)
        coVerify(exactly = 1) {
            updateReadingProgressUseCase(match { it.currentValue == 1 && it.scrollPosition == 0f })
        }

        job.cancel()
    }

    @Test
    fun `TAR-51 choosing a bookmark in the current chapter keeps the reading point`() = runTest {
        val bookmark = sampleBookmark(chapterHref = "ch1", scrollPosition = 0.6f)
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList()),
            progress = ReadingProgress(
                bookId = 1, progressUnit = ProgressUnit.DIGITAL,
                totalValue = 2,
                currentValue = 0,
                scrollPosition = 0.3f,
                lastReadAt = 5L
            )
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnToggleBookmarksList)
        viewModel.onEvent(ReaderEvent.OnMoveToBookmark(bookmark))
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(0)
        assertThat(state.pendingJump).isSameInstanceAs(bookmark)
        assertThat(state.showBookmarkList).isFalse()
        assertThat(state.readingProgress.currentValue).isEqualTo(0)
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.3f)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    @Test
    fun `TAR-51 choosing a bookmark outside the spine does nothing`() = runTest {
        val viewModel = loadReaderViewModel(
            epubContent = EpubContent(baseDir = "", spine = listOf("ch1", "ch2"), chaptersTree = emptyList()),
            progress = ReadingProgress(
                bookId = 1, progressUnit = ProgressUnit.DIGITAL,
                totalValue = 2,
                currentValue = 0,
                scrollPosition = 0.3f,
                lastReadAt = 5L
            )
        )
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnToggleBookmarksList)
        viewModel.onEvent(ReaderEvent.OnMoveToBookmark(sampleBookmark(chapterHref = "gone.xhtml")))
        advanceUntilIdle()

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.currentChapterIndex).isEqualTo(0)
        assertThat(state.pendingJump).isNull()
        assertThat(state.showBookmarkList).isTrue()
        assertThat(state.readingProgress.scrollPosition).isEqualTo(0.3f)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    @Test
    fun `TAR-51 editing a bookmark color calls update`() = runTest {
        val stored = sampleBookmark(
            id = 4,
            kind = BookmarkKind.NOTE,
            color = BookmarkColor.AMBER,
            noteText = "margen"
        )
        every { getBookBookmarksUseCase(any()) } returns flowOf(listOf(stored))
        val viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        val slot = slot<Bookmark>()
        coEvery { updateBookmarkUseCase(capture(slot)) } returns Result.success(stored)

        viewModel.onEvent(ReaderEvent.OnOpenNote(stored.id))
        viewModel.onEvent(ReaderEvent.OnEditBookmark(stored.id, BookmarkColor.PINK, "margen"))
        advanceUntilIdle()

        assertThat(slot.captured.id).isEqualTo(4)
        assertThat(slot.captured.color).isEqualTo(BookmarkColor.PINK)
        assertThat(slot.captured.noteText).isEqualTo("margen")
        assertThat(slot.captured.kind).isEqualTo(BookmarkKind.NOTE)
        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.selectedBookmark).isNull()
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    @Test
    fun `TAR-51 a rejected bookmark edit shows a snackbar and keeps the note open`() = runTest {
        val stored = sampleBookmark(id = 4, kind = BookmarkKind.HIGHLIGHT, noteText = null)
        every { getBookBookmarksUseCase(any()) } returns flowOf(listOf(stored))
        coEvery { updateBookmarkUseCase(any()) } returns Result.failure(
            JuguitoException(R.string.error_bookmark_too_long)
        )
        val viewModel = loadReaderViewModel()
        val job = backgroundScope.launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        viewModel.onEvent(ReaderEvent.OnOpenNote(stored.id))
        viewModel.effect.test {
            viewModel.onEvent(ReaderEvent.OnEditBookmark(stored.id, BookmarkColor.AMBER, "margen"))

            val effect = awaitItem() as UiEffect.ShowSnackbar
            val message = effect.message as UiText.StringResource
            assertThat(message.resId).isEqualTo(R.string.error_bookmark_too_long)
        }

        val state = viewModel.uiState.value as ReaderUiState.Success
        assertThat(state.selectedBookmark).isSameInstanceAs(stored)
        coVerify(exactly = 0) { updateReadingProgressUseCase(any()) }

        job.cancel()
    }

    private fun sampleBookmark(
        id: Int = 8,
        kind: BookmarkKind = BookmarkKind.HIGHLIGHT,
        chapterHref: String = "ch1",
        color: BookmarkColor? = BookmarkColor.BLUE,
        noteText: String? = null,
        scrollPosition: Float = 0.4f
    ) = Bookmark(
        id = id,
        bookId = 1,
        kind = kind,
        chapterHref = chapterHref,
        quote = "frase",
        prefix = "antes",
        suffix = "despues",
        imageSrc = null,
        color = color,
        noteText = noteText,
        scrollPosition = scrollPosition,
        createdAt = 1L
    )
}

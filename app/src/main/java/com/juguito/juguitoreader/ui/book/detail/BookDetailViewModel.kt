package com.juguito.juguitoreader.ui.book.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.Folder
import com.juguito.juguitoreader.domain.model.Genre
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.model.copy
import com.juguito.juguitoreader.domain.usecase.book.DeleteBookUseCase
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.book.GetBooksUseCase
import com.juguito.juguitoreader.domain.usecase.book.UpdateBookUseCase
import com.juguito.juguitoreader.domain.usecase.book.UpdateFavouriteUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddManualDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.DeleteBookDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.GetBookDailyReadingsUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.UpdateDailyReadingUseCase
import com.juguito.juguitoreader.domain.usecase.folder.GetFoldersUseCase
import com.juguito.juguitoreader.domain.usecase.genre.GetGenresUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.AddReadingProgressUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.UpdateReadingProgressUseCase
import com.juguito.juguitoreader.ui.book.state.BookDraftState
import com.juguito.juguitoreader.ui.common.UiText.StringResource
import com.juguito.juguitoreader.ui.common.asUiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect.ShowSnackbar
import com.juguito.juguitoreader.utils.FileUtils
import com.juguito.juguitoreader.utils.FileUtils.deleteFileFromInternalStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class BookDetailViewModel @Inject constructor(
    private val application: Application,
    private val getBookByIdUseCase: GetBookByIdUseCase,
    private val getBookDailyReadingsUseCase: GetBookDailyReadingsUseCase,
    private val addManualDailyReadingUseCase: AddManualDailyReadingUseCase,
    private val updateDailyReadingUseCase: UpdateDailyReadingUseCase,
    private val deleteBookDailyReadingUseCase: DeleteBookDailyReadingUseCase,
    private val updateBookUseCase: UpdateBookUseCase,
    private val updateFavouriteUseCase: UpdateFavouriteUseCase,
    private val updateReadingProgressUseCase: UpdateReadingProgressUseCase,
    private val addReadingProgressUseCase: AddReadingProgressUseCase,
    private val getFoldersUseCase: GetFoldersUseCase,
    private val getGenresUseCase: GetGenresUseCase,
    private val getBooksUseCase: GetBooksUseCase,
    private val deleteBookUseCase: DeleteBookUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow<BookDetailUiState>(BookDetailUiState.Loading)
    val uiState: StateFlow<BookDetailUiState> = _uiState.asStateFlow()

    private val _effect = Channel<UiEffect>()
    val effect = _effect.receiveAsFlow()

    private val bookId: Int = checkNotNull(savedStateHandle["bookId"])
    private var availableFolders: List<Folder> = emptyList()
    private var availableGenres: List<Genre> = emptyList()

    private val persistMutex = Mutex()
    private var commentDebounceJob: Job? = null
    private var dailyReadingsJob: Job? = null
    private var persistedReadingProgress: ReadingProgress? = null
    private var readingProgressRevision = 0L

    init {
        loadBook()
        loadAvailableData()
    }

    private fun loadAvailableData() {
        viewModelScope.launch {
            getFoldersUseCase()
                .catch { error -> _effect.send(ShowSnackbar(error.asUiText())) }
                .collect { folders ->
                    availableFolders = folders
                    updateSuccessState { it.copy(availableFolders = folders) }
                }
        }
        viewModelScope.launch {
            getGenresUseCase()
                .catch { error -> _effect.send(ShowSnackbar(error.asUiText())) }
                .collect { genres ->
                    availableGenres = genres
                    updateSuccessState { it.copy(availableGenres = genres) }
                }
        }
        viewModelScope.launch {
            getBooksUseCase()
                .catch { error -> _effect.send(ShowSnackbar(error.asUiText())) }
                .collect { books ->
                    updateSuccessState { state ->
                        state.copy(
                            availableSeries = books
                                .asSequence()
                                .filterNot { it.id == bookId }
                                .mapNotNull { it.series?.trim()?.takeIf(String::isNotEmpty) }
                                .distinct()
                                .sorted()
                                .toList()
                        )
                    }
                }
        }
    }

    fun loadBook() {
        dailyReadingsJob?.cancel()
        viewModelScope.launch {
            _uiState.value = BookDetailUiState.Loading
            runCatching {
                getBookByIdUseCase(bookId)
            }.onSuccess { book ->

                if (book != null) {
                    persistedReadingProgress = book.readingProgress
                    _uiState.value = BookDetailUiState.Success(
                        book = book,
                        bookDraft = book.toDraft(),
                        status = book.status,
                        rating = book.rating,
                        comment = book.comment,
                        startDate = book.startDate,
                        endDate = book.endDate,
                        readingProgress = book.readingProgress,
                        availableFolders = availableFolders,
                        availableGenres = availableGenres
                    )
                    observeDailyReadings(book.id)
                } else {
                    _uiState.value = BookDetailUiState.Error(StringResource(R.string.error_book_not_found).asString(application))
                }
            }.onFailure { exception ->
                exception.printStackTrace()
                _uiState.value = BookDetailUiState.Error(StringResource(R.string.error_loading_data).asString(application))
            }
        }
    }

    private fun observeDailyReadings(id: Int) {
        dailyReadingsJob?.cancel()
        dailyReadingsJob = viewModelScope.launch {
            getBookDailyReadingsUseCase(id)
                .catch { error -> _effect.send(ShowSnackbar(error.asUiText())) }
                .collect { sessions ->
                    updateSuccessState { it.copy(dailySessions = sessions) }
                }
        }
    }

    fun onEvent(event: BookDetailEvent) {
        when (event) {
            is BookDetailEvent.OnTitleChanged,
            is BookDetailEvent.OnAuthorChanged,
            is BookDetailEvent.OnPublisherChanged,
            is BookDetailEvent.OnSeriesChanged,
            is BookDetailEvent.OnSeriesOrderChanged,
            is BookDetailEvent.OnIsPhysicalChanged,
            is BookDetailEvent.OnIsFavouriteChanged,
            is BookDetailEvent.OnCoverChanged,
            is BookDetailEvent.OnEpubFilePicked,
            is BookDetailEvent.OnLocalFilePathChanged,
            is BookDetailEvent.OnFoldersChanged,
            is BookDetailEvent.OnGenresChanged,
            is BookDetailEvent.OnEditModeChanged,
            BookDetailEvent.OnSaveClick,
            BookDetailEvent.OnDeleteClick,
            BookDetailEvent.OnDiscard -> handleCatalogEvent(event)

            is BookDetailEvent.OnStartDateChanged,
            is BookDetailEvent.OnEndDateChanged,
            is BookDetailEvent.OnRatingChanged,
            is BookDetailEvent.OnCommentChanged,
            is BookDetailEvent.OnStatusChanged,
            BookDetailEvent.OnFlushJournal -> handleJournalEvent(event)

            BookDetailEvent.OnStartReadingProgress,
            is BookDetailEvent.OnProgressUnitChangeRequested,
            BookDetailEvent.OnConfirmProgressUnitChange,
            BookDetailEvent.OnCancelProgressUnitChange,
            is BookDetailEvent.OnCurrentValueChanged,
            BookDetailEvent.OnCurrentValueIncremented,
            BookDetailEvent.OnCurrentValueDecremented,
            is BookDetailEvent.OnTotalValueChanged -> handleProgressEvent(event)

            is BookDetailEvent.OnDeleteDailySession,
            is BookDetailEvent.OnAddDailySession,
            is BookDetailEvent.OnEditDailySession,
            BookDetailEvent.OnToggleSessionsDialog -> handleSessionsEvent(event)
        }
    }

    private fun handleCatalogEvent(event: BookDetailEvent) {
        when (event) {
            is BookDetailEvent.OnTitleChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(title = event.title)) }
            }
            is BookDetailEvent.OnAuthorChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(author = event.author)) }
            }
            is BookDetailEvent.OnPublisherChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(publisher = event.publisher)) }
            }
            is BookDetailEvent.OnSeriesChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(series = event.series)) }
            }
            is BookDetailEvent.OnSeriesOrderChanged -> {
                val sanitizedInput = event.seriesOrder.replace(',', '.')
                val decimalRegex = Regex("""^\d{0,2}(\.\d{0,2})?$""")

                if (decimalRegex.matches(sanitizedInput)) {
                    updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(seriesOrder = sanitizedInput)) }
                }
            }
            is BookDetailEvent.OnIsPhysicalChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(isPhysical = event.isPhysical)) }
            }
            is BookDetailEvent.OnIsFavouriteChanged -> {
                updateSuccessState { it.copy(
                    book = it.book.copy(isFavourite = event.isFavourite),
                    bookDraft = it.bookDraft.copy(isFavourite = event.isFavourite)
                ) }
                viewModelScope.launch {
                    updateFavouriteUseCase.invoke(bookId, event.isFavourite)
                }
            }
            is BookDetailEvent.OnCoverChanged -> {
                val previousCover = (_uiState.value as? BookDetailUiState.Success)?.bookDraft?.coverUrl
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(coverUrl = event.coverPath)) }
                viewModelScope.launch(Dispatchers.IO) {
                    FileUtils.deleteStagingAsset(application, previousCover)
                }
            }
            is BookDetailEvent.OnEpubFilePicked -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(localFilePath = event.uri.toString())) }
            }
            is BookDetailEvent.OnLocalFilePathChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(localFilePath = event.localFilePath)) }
            }
            is BookDetailEvent.OnFoldersChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(folders = event.folders)) }
            }
            is BookDetailEvent.OnGenresChanged -> {
                updateSuccessState { it.copy(bookDraft = it.bookDraft.copy(genres = event.genres)) }
            }
            is BookDetailEvent.OnEditModeChanged -> {
                if (!event.mode) {
                    cancelCatalogEdit()
                } else {
                    updateSuccessState { it.copy(isEditMode = true) }
                }
            }
            BookDetailEvent.OnSaveClick -> saveCatalog()
            BookDetailEvent.OnDeleteClick -> deleteBook()
            BookDetailEvent.OnDiscard -> {
                val current = _uiState.value as? BookDetailUiState.Success
                if (current?.isEditMode == true) {
                    cancelCatalogEdit()
                } else {
                    leaveScreen()
                }
            }
            else -> Unit
        }
    }

    private fun handleJournalEvent(event: BookDetailEvent) {
        when (event) {
            is BookDetailEvent.OnStartDateChanged -> {
                updateSuccessState { it.copy(startDate = event.startDate) }
                persistJournal()
            }
            is BookDetailEvent.OnEndDateChanged -> {
                updateSuccessState {
                    it.copy(
                        endDate = event.endDate,
                        status = if (event.endDate != null) BookStatus.FINISHED else it.status
                    )
                }
                persistJournal()
            }
            is BookDetailEvent.OnRatingChanged -> {
                updateSuccessState { it.copy(rating = event.rating) }
                persistJournal()
            }
            is BookDetailEvent.OnCommentChanged -> {
                updateSuccessState { it.copy(comment = event.comment) }
                persistJournal(debounce = true)
            }
            is BookDetailEvent.OnStatusChanged -> {
                updateSuccessState { it.copy(status = event.status) }
                persistJournal()
            }
            BookDetailEvent.OnFlushJournal -> persistJournal()
            else -> Unit
        }
    }

    private fun handleProgressEvent(event: BookDetailEvent) {
        when (event) {
            BookDetailEvent.OnStartReadingProgress -> {
                val progress = ReadingProgress(bookId, ProgressUnit.CHAPTERS, 0, 0, 0f,
                    System.currentTimeMillis())
                viewModelScope.launch {
                    val result = addReadingProgressUseCase(progress)
                    result.fold(
                        onSuccess = {
                            persistedReadingProgress = progress
                            updateSuccessState { it.copy(readingProgress = progress) }
                        },
                        onFailure = {
                            _effect.send(ShowSnackbar(StringResource(R.string.error_save_progress)))
                        }
                    )
                }
            }
            is BookDetailEvent.OnProgressUnitChangeRequested -> {
                val current = _uiState.value as? BookDetailUiState.Success ?: return
                val progressUnit = (current.readingProgress ?: return).progressUnit
                if (progressUnit != event.unit) {
                    updateSuccessState { it.copy(pendingUnitProgress = event.unit) }
                }
            }
            BookDetailEvent.OnConfirmProgressUnitChange -> {
                val current = _uiState.value as? BookDetailUiState.Success ?: return
                val newUnit = current.pendingUnitProgress ?: return
                updateReadingProgress {
                    it.copy(
                        progressUnit = newUnit,
                        totalValue = 0,
                        currentValue = 0,
                        lastReadAt = System.currentTimeMillis()
                    )
                }
                updateSuccessState { it.copy(pendingUnitProgress = null) }
            }
            BookDetailEvent.OnCancelProgressUnitChange -> {
                updateSuccessState { it.copy(pendingUnitProgress = null) }
            }
            is BookDetailEvent.OnCurrentValueChanged -> {
                updateCurrentProgressValue(event.currentValue)
            }
            BookDetailEvent.OnCurrentValueIncremented -> {
                adjustCurrentProgressValue(1)
            }
            BookDetailEvent.OnCurrentValueDecremented -> {
                adjustCurrentProgressValue(-1)
            }
            is BookDetailEvent.OnTotalValueChanged -> {
                updateTotalProgressValue(event.totalValue)
            }
            else -> Unit
        }
    }

    private fun handleSessionsEvent(event: BookDetailEvent) {
        when (event) {
            is BookDetailEvent.OnDeleteDailySession -> {
                viewModelScope.launch {
                    deleteBookDailyReadingUseCase(bookId, event.date)
                        .onFailure { _effect.send(ShowSnackbar(it.asUiText())) }
                }
            }
            is BookDetailEvent.OnAddDailySession -> {
                viewModelScope.launch {
                    addManualDailyReadingUseCase(bookId, event.date, event.durationMillis)
                        .onFailure { _effect.send(ShowSnackbar(it.asUiText())) }
                        .onSuccess { _effect.send(ShowSnackbar(StringResource(R.string.session_saved))) }
                }
            }
            is BookDetailEvent.OnEditDailySession -> {
                viewModelScope.launch {
                    updateDailyReadingUseCase(bookId, event.date, event.totalMillis)
                        .onFailure { _effect.send(ShowSnackbar(it.asUiText())) }
                        .onSuccess { _effect.send(ShowSnackbar(StringResource(R.string.session_updated))) }
                }
            }
            BookDetailEvent.OnToggleSessionsDialog -> {
                updateSuccessState { it.copy(showSessionsDialog = !it.showSessionsDialog) }
            }
            else -> Unit
        }
    }

    private fun cancelCatalogEdit() {
        updateSuccessState { current ->
            FileUtils.deleteStagingAsset(application, current.bookDraft.coverUrl)
            current.copy(
                isEditMode = false,
                bookDraft = current.book.toDraft()
            )
        }
    }

    private fun leaveScreen() {
        val coverUrl = (_uiState.value as? BookDetailUiState.Success)?.bookDraft?.coverUrl
        commentDebounceJob?.cancel()
        viewModelScope.launch {
            persistJournalNow()
            withContext(Dispatchers.IO) {
                FileUtils.deleteStagingAsset(application, coverUrl)
            }
            _effect.send(UiEffect.NavigateBack)
        }
    }

    private fun persistJournal(debounce: Boolean = false) {
        commentDebounceJob?.cancel()
        if (debounce) {
            commentDebounceJob = viewModelScope.launch {
                delay(COMMENT_DEBOUNCE_MS.milliseconds)
                persistJournalNow()
            }
        } else {
            viewModelScope.launch { persistJournalNow() }
        }
    }

    private suspend fun persistJournalNow() {
        persistMutex.withLock {
            val current = _uiState.value as? BookDetailUiState.Success ?: return
            if (!current.isJournalDirty()) return

            val updatedBook = current.withJournalOnPersistedCatalog()
            val result = updateBookUseCase(updatedBook)
            result.fold(
                onSuccess = {
                    updateSuccessState { it.copy(book = updatedBook) }
                },
                onFailure = { exception ->
                    updateSuccessState { latest ->
                        latest.copy(
                            status = latest.book.status,
                            rating = latest.book.rating,
                            comment = latest.book.comment,
                            startDate = latest.book.startDate,
                            endDate = latest.book.endDate
                        )
                    }
                    _effect.send(ShowSnackbar(exception.asUiText()))
                }
            )
        }
    }

    private fun deleteBook() {
        val current = _uiState.value as? BookDetailUiState.Success ?: return
        if (current.isActionLoading) return

        updateSuccessState { it.copy(isActionLoading = true) }

        viewModelScope.launch {
            val result = deleteBookUseCase(current.book.id)
            result.fold(
                onSuccess = {
                    updateSuccessState { it.copy(isActionLoading = false) }
                    withContext(Dispatchers.IO) {
                        if (current.book.localFilePath != null) deleteFileFromInternalStorage(
                            application,
                            current.book.localFilePath
                        )
                        if (current.book.coverUrl != null) deleteFileFromInternalStorage(
                            application,
                            current.book.coverUrl
                        )
                        FileUtils.deleteReaderCache(application, current.book.id)
                    }
                    _effect.send(UiEffect.NavigateBack)
                },
                onFailure = {
                    updateSuccessState { it.copy(isActionLoading = false) }
                    _effect.send(ShowSnackbar(StringResource(R.string.error_delete_book)))
                }
            )
        }
    }

    private fun saveCatalog() {
        val current = _uiState.value as? BookDetailUiState.Success ?: return
        if (current.isActionLoading) return

        val draft = current.bookDraft
        if (draft.title.isBlank()) {
            viewModelScope.launch { _effect.send(ShowSnackbar(StringResource(R.string.error_title_empty))) }
            return
        }
        if (draft.author.isBlank()) {
            viewModelScope.launch { _effect.send(ShowSnackbar(StringResource(R.string.error_author_empty))) }
            return
        }

        updateSuccessState { it.copy(isActionLoading = true) }

        viewModelScope.launch {
            try {
                val dropEpub = draft.isPhysical || draft.localFilePath == null
                val filesResult = withContext(Dispatchers.IO) {
                    FileUtils.promotePendingFiles(
                        application,
                        epubCandidate = if (!dropEpub && draft.localFilePath != current.book.localFilePath) {
                            draft.localFilePath
                        } else {
                            null
                        },
                        coverCandidate = if (draft.coverUrl != current.book.coverUrl) draft.coverUrl else null
                    )
                }

                val epubPath = if (dropEpub) null else (filesResult.epubPath ?: current.book.localFilePath)
                val coverPath = filesResult.coverPath ?: current.book.coverUrl

                persistMutex.withLock {
                    val latest = _uiState.value as? BookDetailUiState.Success ?: return@withLock
                    val updatedBook = Book(
                        id = latest.book.id,
                        title = draft.title,
                        author = draft.author,
                        publisher = draft.publisher,
                        series = draft.series,
                        seriesOrder = draft.seriesOrder.toDoubleOrNull(),
                        isPhysical = draft.isPhysical,
                        isFavourite = latest.book.isFavourite,
                        status = latest.status,
                        rating = latest.rating ?: 0f,
                        comment = latest.comment,
                        startDate = latest.startDate,
                        endDate = latest.endDate,
                        coverUrl = coverPath,
                        localFilePath = epubPath,
                        folders = draft.folders,
                        genres = draft.genres,
                        readingProgress = latest.book.readingProgress,
                        createdAt = latest.book.createdAt
                    )

                    val result = updateBookUseCase(updatedBook)

                    result.fold(
                        onSuccess = {
                            withContext(Dispatchers.IO) {
                                if (filesResult.coverPath != null && filesResult.coverPath != current.book.coverUrl) {
                                    deleteFileFromInternalStorage(application, current.book.coverUrl)
                                }
                                if (current.book.localFilePath != null && current.book.localFilePath != epubPath) {
                                    deleteFileFromInternalStorage(application, current.book.localFilePath)
                                    FileUtils.deleteReaderCache(application, updatedBook.id)
                                }
                                FileUtils.deleteStagingAsset(application, draft.coverUrl)
                            }
                            updateSuccessState {
                                it.copy(
                                    isEditMode = false,
                                    book = updatedBook,
                                    bookDraft = draft.copy(coverUrl = coverPath, localFilePath = epubPath)
                                )
                            }
                            _effect.send(ShowSnackbar(StringResource(R.string.save_success)))
                        },
                        onFailure = { exception ->
                            withContext(Dispatchers.IO) {
                                if (filesResult.epubPath != null && filesResult.epubPath != current.book.localFilePath) {
                                    deleteFileFromInternalStorage(application, filesResult.epubPath)
                                }
                                if (filesResult.coverPath != null && filesResult.coverPath != current.book.coverUrl) {
                                    deleteFileFromInternalStorage(application, filesResult.coverPath)
                                }
                            }
                            _effect.send(ShowSnackbar(exception.asUiText()))
                        }
                    )
                }
            } catch (e: JuguitoException) {
                _effect.send(ShowSnackbar(StringResource(e.resId)))
            } finally {
                updateSuccessState { it.copy(isActionLoading = false) }
            }
        }
    }

    private inline fun updateSuccessState(crossinline block: (BookDetailUiState.Success) -> BookDetailUiState.Success) {
        val current = _uiState.value as? BookDetailUiState.Success ?: return
        _uiState.value = block(current)
    }

    private inline fun updateReadingProgress(crossinline block: (ReadingProgress) -> ReadingProgress) {
        val current = _uiState.value as? BookDetailUiState.Success ?: return
        val previousProgress = current.readingProgress ?: return
        val updatedProgress = block(previousProgress)
        val revision = ++readingProgressRevision

        updateSuccessState { it.copy(readingProgress = updatedProgress) }

        viewModelScope.launch {
            persistMutex.withLock {
                val result = updateReadingProgressUseCase(updatedProgress)
                result.fold(
                    onSuccess = {
                        persistedReadingProgress = updatedProgress
                        val refreshedStatus = runCatching {
                            getBookByIdUseCase(bookId)?.status
                        }.getOrNull()
                        if (refreshedStatus != null) {
                            updateSuccessState {
                                it.copy(
                                    book = it.book.copy(status = refreshedStatus),
                                    status = refreshedStatus
                                )
                            }
                        }
                    },
                    onFailure = {
                        if (revision == readingProgressRevision) {
                            updateSuccessState { it.copy(readingProgress = persistedReadingProgress ?: previousProgress) }
                            _effect.send(ShowSnackbar(StringResource(R.string.error_update_progress)))
                        }
                    }
                )
            }
        }
    }

    private fun updateCurrentProgressValue(currentValue: Int) {
        val progress = (_uiState.value as? BookDetailUiState.Success)?.readingProgress ?: return
        val totalValue = progress.totalValue ?: 0
        if (currentValue !in 0..totalValue || currentValue == progress.currentValue) return

        updateReadingProgress {
            it.copy(currentValue = currentValue, lastReadAt = System.currentTimeMillis())
        }
    }

    private fun adjustCurrentProgressValue(amount: Int) {
        val progress = (_uiState.value as? BookDetailUiState.Success)?.readingProgress ?: return
        val currentValue = progress.currentValue ?: 0
        val newValue = currentValue.toLong() + amount
        if (newValue !in 0..Int.MAX_VALUE.toLong()) return

        updateCurrentProgressValue(newValue.toInt())
    }

    private fun updateTotalProgressValue(totalValue: Int) {
        val progress = (_uiState.value as? BookDetailUiState.Success)?.readingProgress ?: return
        if (totalValue < 0) return

        val currentValue = progress.currentValue?.coerceAtMost(totalValue)
        if (totalValue == progress.totalValue && currentValue == progress.currentValue) return

        updateReadingProgress {
            it.copy(
                totalValue = totalValue,
                currentValue = currentValue,
                lastReadAt = System.currentTimeMillis()
            )
        }
    }

    companion object {
        const val COMMENT_DEBOUNCE_MS = 1_000L
    }
}

private fun Book.toDraft(): BookDraftState = BookDraftState(
    title = title,
    author = author,
    publisher = publisher ?: "",
    series = series ?: "",
    seriesOrder = seriesOrder?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "",
    isPhysical = isPhysical,
    isFavourite = isFavourite,
    coverUrl = coverUrl,
    localFilePath = localFilePath,
    folders = folders,
    genres = genres
)

private fun BookDetailUiState.Success.isJournalDirty(): Boolean {
    return status != book.status ||
        (rating ?: 0f) != book.rating ||
        comment.orEmpty() != book.comment.orEmpty() ||
        startDate != book.startDate ||
        endDate != book.endDate
}

private fun BookDetailUiState.Success.withJournalOnPersistedCatalog(): Book =
    book.copy(
        status = status,
        rating = rating ?: 0f,
        comment = comment,
        startDate = startDate,
        endDate = endDate
    )

package com.juguito.juguitoreader.ui.book.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.Folder
import com.juguito.juguitoreader.domain.model.Genre
import com.juguito.juguitoreader.domain.model.copy
import com.juguito.juguitoreader.domain.usecase.book.DeleteBookUseCase
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.book.UpdateBookUseCase
import com.juguito.juguitoreader.domain.usecase.book.UpdateFavouriteUseCase
import com.juguito.juguitoreader.domain.usecase.folder.GetFoldersUseCase
import com.juguito.juguitoreader.domain.usecase.genre.GetGenresUseCase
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
    private val updateBookUseCase: UpdateBookUseCase,
    private val updateFavouriteUseCase: UpdateFavouriteUseCase,
    private val getFoldersUseCase: GetFoldersUseCase,
    private val getGenresUseCase: GetGenresUseCase,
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
    }

    fun loadBook() {
        viewModelScope.launch {
            _uiState.value = BookDetailUiState.Loading
            runCatching {
                getBookByIdUseCase(bookId)
            }.onSuccess { book ->
                if (book != null) {
                    _uiState.value = BookDetailUiState.Success(
                        book = book,
                        bookDraft = book.toDraft(),
                        status = book.status,
                        rating = book.rating,
                        comment = book.comment,
                        startDate = book.startDate,
                        endDate = book.endDate,
                        availableFolders = availableFolders,
                        availableGenres = availableGenres
                    )
                } else {
                    _uiState.value = BookDetailUiState.Error(StringResource(R.string.error_book_not_found).asString(application))
                }
            }.onFailure { exception ->
                exception.printStackTrace()
                _uiState.value = BookDetailUiState.Error(StringResource(R.string.error_loading_data).asString(application))
            }
        }
    }

    fun onEvent(event: BookDetailEvent) {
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
            is BookDetailEvent.OnEditModeChanged -> {
                if (!event.mode) {
                    cancelCatalogEdit()
                } else {
                    updateSuccessState { it.copy(isEditMode = true) }
                }
            }
            is BookDetailEvent.OnSaveClick -> {
                saveCatalog()
            }
            is BookDetailEvent.OnDeleteClick -> {
                deleteBook()
            }
            is BookDetailEvent.OnFlushJournal -> {
                persistJournal()
            }
            is BookDetailEvent.OnDiscard -> {
                val current = _uiState.value as? BookDetailUiState.Success
                if (current?.isEditMode == true) {
                    cancelCatalogEdit()
                } else {
                    leaveScreen()
                }
            }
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
        val current = _uiState.value
        if (current is BookDetailUiState.Success) {
            _uiState.value = block(current)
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

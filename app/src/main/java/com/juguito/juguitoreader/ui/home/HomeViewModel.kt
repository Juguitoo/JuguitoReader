package com.juguito.juguitoreader.ui.home

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.common.ActionUndoManager
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.DeletedBookSnapshot
import com.juguito.juguitoreader.domain.usecase.bookmark.GetBookBookmarksUseCase
import com.juguito.juguitoreader.domain.usecase.book.DeleteBookUseCase
import com.juguito.juguitoreader.domain.usecase.book.GetBooksUseCase
import com.juguito.juguitoreader.domain.usecase.book.ImportBookFromUriUseCase
import com.juguito.juguitoreader.domain.usecase.book.RestoreDeletedBookUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.GetBookDailyReadingsUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.GetReadingProgressByIdUseCase
import com.juguito.juguitoreader.domain.usecase.readingProgress.GetReadingProgressesUseCase
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.common.asUiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.utils.FileUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getBooksUseCase: GetBooksUseCase,
    private val getReadingProgressesUseCase: GetReadingProgressesUseCase,
    private val getBookDailyReadingsUseCase: GetBookDailyReadingsUseCase,
    private val getReadingProgressByIdUseCase: GetReadingProgressByIdUseCase,
    private val getBookBookmarksUseCase: GetBookBookmarksUseCase,
    private val importBookFromUriUseCase: ImportBookFromUriUseCase,
    private val deleteBookUseCase: DeleteBookUseCase,
    private val restoreDeletedBookUseCase: RestoreDeletedBookUseCase
) : ViewModel() {

    private val _internalState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _internalState.asStateFlow()

    private val _effect = Channel<UiEffect>()
    val effect = _effect.receiveAsFlow()

    private val bookUndoManager = ActionUndoManager<DeletedBookSnapshot>()
    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _pendingUndoBookId = MutableStateFlow<Int?>(null)
    val pendingUndoBookId: StateFlow<Int?> = _pendingUndoBookId.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        _internalState.value = HomeUiState.Loading

        viewModelScope.launch {
            combine(
                getBooksUseCase(),
                getReadingProgressesUseCase()
            ) { books, progresses ->

                if (books.isEmpty()) return@combine HomeUiState.Empty as HomeUiState

                val newStats = StatsUiState(
                    totalBooksCount = books.size,
                    readingBooksCount = books.count { it.status == BookStatus.READING },
                    finishedBooksCount = books.count { it.status == BookStatus.FINISHED },
                )

                val availableBooks = books.filter { !it.isPhysical && !it.localFilePath.isNullOrBlank() }

                val progressMap = progresses.associateBy { it.bookId }
                val pendingBooks = availableBooks
                    .filter { it.status == BookStatus.PENDING }
                    .sortedByDescending { it.createdAt }
                    .take(10)
                val recentBooks = books
                    .filter { it.status == BookStatus.READING && (it.isPhysical || !it.localFilePath.isNullOrBlank()) }
                    .sortedByDescending { progressMap[it.id]?.lastReadAt ?: it.createdAt }
                    .take(10)
                val favouriteBooks = books
                    .filter { it.isFavourite }
                    .sortedBy { it.title.lowercase() }

                HomeUiState.Success(
                    readingBooks = recentBooks,
                    pendingBooks = pendingBooks,
                    stats = newStats,
                    favouriteBooks = favouriteBooks
                ) as HomeUiState
            }.catch { exception ->
                exception.printStackTrace()
                emit(
                    HomeUiState.Error(
                        message = UiText.StringResource(R.string.something_went_wrong)
                    )
                )
            }.collect { newState ->
                _internalState.value = newState
            }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.OnDeleteBookClick -> deleteBook(event.book)
            is HomeEvent.OnDeleteConfirmed -> {
                viewModelScope.launch {
                    if (_pendingUndoBookId.value != event.bookId) return@launch
                    _pendingUndoBookId.value = null
                    bookUndoManager.confirmPendingIf { it.book.id == event.bookId }
                }
            }
            is HomeEvent.OnUndoDeleteClick -> {
                viewModelScope.launch {
                    if (_pendingUndoBookId.value != event.bookId) return@launch
                    _pendingUndoBookId.value = null
                    bookUndoManager.undoPendingIf { it.book.id == event.bookId }
                }
            }
            is HomeEvent.OnDismissError -> {
                viewModelScope.launch { dismissError() }
            }
            is HomeEvent.OnImportBook -> {
                importBook(event.uri)
            }
        }
    }

    fun importBook(uri: Uri) {
        if (_isImporting.value) return
        _isImporting.value = true
        viewModelScope.launch {
            try {
                importBookFromUriUseCase(context, uri)
                    .onFailure { exception ->
                        exception.printStackTrace()
                        _effect.send(UiEffect.ShowSnackbar(UiText.StringResource(R.string.something_went_wrong)))
                    }
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun dismissError() {
        loadData()
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch {
            val snapshot = DeletedBookSnapshot(
                book,
                getBookDailyReadingsUseCase(book.id).first(),
                getReadingProgressByIdUseCase(book.id),
                getBookBookmarksUseCase(book.id).first()
            )
            bookUndoManager.executeAction(
                item = snapshot,
                immediateAction = { deleted ->
                    val result = deleteBookUseCase(deleted.book.id)
                    result.fold(
                        onSuccess = {
                            _pendingUndoBookId.value = deleted.book.id
                            true
                        },
                        onFailure = { error ->
                            _pendingUndoBookId.value = null
                            _effect.send(
                                UiEffect.ShowSnackbar(
                                    message = error.asUiText()
                                )
                            )
                            false
                        }
                    )
                },
                onConfirm = {
                    it.book.coverUrl?.let { path ->
                        FileUtils.deleteFileFromInternalStorage(context, path)
                    }
                    it.book.localFilePath?.let { path ->
                        FileUtils.deleteFileFromInternalStorage(context, path)
                    }
                    FileUtils.deleteReaderCache(context, it.book.id)
                },
                onUndo = {
                    restoreDeletedBookUseCase(it)
                        .onSuccess {
                            _effect.send(UiEffect.ShowSnackbar(UiText.StringResource(R.string.book_restored)))
                        }
                        .onFailure {
                            _effect.send(UiEffect.ShowSnackbar(UiText.StringResource(R.string.error_restore_book)))
                        }
                }
            )
        }
    }
}

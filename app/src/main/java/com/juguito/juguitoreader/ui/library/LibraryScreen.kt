package com.juguito.juguitoreader.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.BookCriteria
import com.juguito.juguitoreader.domain.model.hasFilters
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.components.BookFilterSheet
import com.juguito.juguitoreader.ui.common.components.EmptyLibraryView
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.common.components.juguitoTopBarTextFieldColors
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.common.components.ErrorView
import com.juguito.juguitoreader.ui.library.LibraryEvent.OnSearchTextChanged
import com.juguito.juguitoreader.ui.library.LibraryEvent.OnSelectedFolderChanged
import com.juguito.juguitoreader.ui.library.LibraryEvent.OnStatusChanged
import com.juguito.juguitoreader.ui.library.components.AllFoldersSheet
import com.juguito.juguitoreader.ui.library.components.BookLibraryGridItem
import com.juguito.juguitoreader.ui.library.components.BookLibraryRow
import com.juguito.juguitoreader.ui.library.components.EmptySearchPlaceholder
import com.juguito.juguitoreader.ui.library.components.FolderSelectorRow
import com.juguito.juguitoreader.ui.library.components.LibraryMenu
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun LibraryScreen(
    onNavigateToContentManager: () -> Unit,
    onNavigateToAddBook: () -> Unit,
    onNavigateToReadBook: (Int) -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val isImporting by viewModel.isImporting.collectAsState()
    val pendingUndoBookId by viewModel.pendingUndoBookId.collectAsState()
    var isSearchVisible by remember { mutableStateOf(false) }
    var showAllFoldersSheet by remember { mutableStateOf(false) }

    LibraryContent(
        state = state,
        isImporting = isImporting,
        isSearchVisible = isSearchVisible,
        showAllFoldersSheet = showAllFoldersSheet,
        onToggleSearch = { isSearchVisible = it },
        onShowAllFoldersSheet = { showAllFoldersSheet = it },
        onNavigateToContentManager = onNavigateToContentManager,
        onNavigateToAddBook = onNavigateToAddBook,
        onNavigateToReadBook = onNavigateToReadBook,
        onNavigateToBookDetail = onNavigateToBookDetail,
        onEvent = viewModel::onEvent,
        onImportBook = viewModel::importBook,
        onDismissError = viewModel::dismissError,
        effect = viewModel.effect,
        pendingUndoBookId = pendingUndoBookId
    )
}

@Composable
fun LibraryContent(
    state: LibraryUiState,
    isImporting: Boolean,
    isSearchVisible: Boolean,
    showAllFoldersSheet: Boolean,
    onToggleSearch: (Boolean) -> Unit,
    onShowAllFoldersSheet: (Boolean) -> Unit,
    onNavigateToContentManager: () -> Unit,
    onNavigateToAddBook: () -> Unit,
    onNavigateToReadBook: (Int) -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    onEvent: (LibraryEvent) -> Unit,
    onImportBook: (Uri) -> Unit,
    onDismissError: () -> Unit,
    effect: Flow<UiEffect>,
    pendingUndoBookId: Int? = null,
) {
    val context = LocalContext.current
    val currentSelectedFolder = when (state) {
        is LibraryUiState.Success -> state.selectedFolder
        is LibraryUiState.Empty -> state.selectedFolder
        else -> null
    }
    val currentSearchText = when (state) {
        is LibraryUiState.Success -> state.criteria.searchText
        is LibraryUiState.Empty -> state.criteria.searchText
        else -> ""
    }
    val currentFolders = when (state) {
        is LibraryUiState.Success -> state.folders
        is LibraryUiState.Empty -> state.folders
        else -> emptyList()
    }
    val currentCriteria = when (state) {
        is LibraryUiState.Success -> state.criteria
        is LibraryUiState.Empty -> state.criteria
        else -> BookCriteria()
    }

    val currentAvailableAuthors = when(state) {
        is LibraryUiState.Success -> state.availableAuthors
        else -> emptyList()
    }

    val currentAvailableSeries = when(state) {
        is LibraryUiState.Success -> state.availableSeries
        else -> emptyList()
    }

    var showMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    if (showFilterSheet) {
        BookFilterSheet(
            currentCriteria = currentCriteria,
            availableSeries = currentAvailableSeries,
            availableAuthors = currentAvailableAuthors,
            onCriteriaChanged = { onEvent(LibraryEvent.OnCriteriaChanged(it)) },
            onDismiss = { showFilterSheet = false },
            onClearFilters = { onEvent(LibraryEvent.OnClearFilters) }
        )
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                onImportBook(it)
            }
        }
    )

    if (showAllFoldersSheet && state is LibraryUiState.Success) {
        AllFoldersSheet(
            folders = currentFolders,
            selectedFolder = currentSelectedFolder,
            onFolderSelected = { folder ->
                onEvent(OnSelectedFolderChanged(folder))
                onShowAllFoldersSheet(false)
            },
            onDismiss = { onShowAllFoldersSheet(false) }
        )
    }

    LaunchedEffect(isSearchVisible) {
        if (isSearchVisible) {
            focusRequester.requestFocus()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val bookDeletedMessage = stringResource(R.string.book_deleted)
    val undoLabel = stringResource(R.string.undo)

    LaunchedEffect(pendingUndoBookId) {
        val bookId = pendingUndoBookId ?: return@LaunchedEffect

        val result = snackbarHostState.showSnackbar(
            message = bookDeletedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )

        when (result) {
            SnackbarResult.ActionPerformed -> onEvent(LibraryEvent.OnUndoDeleteClick(bookId))
            SnackbarResult.Dismissed -> onEvent(LibraryEvent.OnDeleteConfirmed(bookId))
        }
    }

    ObserveAsEvents(effect) { uiEffect ->
        when (uiEffect) {
            is UiEffect.ShowSnackbar -> {
                snackbarHostState.showSnackbar(uiEffect.message.asString(context))
            }
            else -> Unit
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = Modifier.imePadding(),
        topBar = {
            JuguitoTopBar(
                title = {
                    if (isSearchVisible) {
                        TextField(
                            value = currentSearchText,
                            onValueChange = { onEvent(OnSearchTextChanged(it)) },
                            placeholder = { Text(stringResource(R.string.search_library_hint), fontSize = 14.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            colors = juguitoTopBarTextFieldColors(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        val folderName = (state as? LibraryUiState.Success)?.selectedFolder?.name ?: stringResource(R.string.all_books)
                        Text(
                            text = folderName,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    if (isSearchVisible) {
                        IconButton(onClick = { onToggleSearch(false) } ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close_search))
                        }
                    }
                },
                actions = {
                    if (!isSearchVisible) {
                        IconButton(onClick = { onToggleSearch(true) }) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search_hint))
                        }
                    } else {
                        if (currentSearchText.isNotEmpty()) {
                            IconButton(onClick = { onEvent(OnSearchTextChanged("")) }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search))
                            }
                        }
                    }
                    IconButton(
                        onClick = { showFilterSheet = true }
                    ) {
                        val isFiltered = currentCriteria.hasFilters()
                        BadgedBox(badge = { if (isFiltered) Badge() }) {
                            Icon(imageVector = Icons.Default.FilterList, contentDescription = stringResource(R.string.filters))
                        }
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.options))
                    }

                    LibraryMenu(
                        expanded = showMenu,
                        isImporting = isImporting,
                        layoutMode = if (state is LibraryUiState.Success) state.layoutMode else 0,
                        onDismiss = { showMenu = false },
                        onNavigateToContentManager = onNavigateToContentManager,
                        onImport = { documentPickerLauncher.launch(arrayOf("application/epub+zip")) },
                        onEvent = onEvent
                    )
                }
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (state) {
                is LibraryUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is LibraryUiState.Error -> {
                    ErrorView(
                        message = state.message,
                        onRetry = { onDismissError() }
                    )
                }

                is LibraryUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FolderSelectorRow(
                            folders = state.folders,
                            selectedFolder = state.selectedFolder,
                            onFolderSelected = { folder ->
                                onEvent(OnSelectedFolderChanged(folder))
                            }
                        )

                        Box(modifier = Modifier.fillMaxSize()) {
                            FolderSideMarks(
                                colorHex = state.selectedFolder?.colorHex,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (state.filteredBooks.isEmpty()) {
                                EmptySearchPlaceholder(
                                    isSearching = state.criteria.searchText.isNotBlank(),
                                    isFiltering = state.criteria != BookCriteria(),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                val isRowLayout = state.layoutMode == 1
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        top = if (isRowLayout) 0.dp else 16.dp,
                                        end = 16.dp,
                                        bottom = 16.dp
                                    ),
                                    verticalArrangement = if (isRowLayout) {
                                        Arrangement.Top
                                    } else {
                                        Arrangement.spacedBy(24.dp)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = if (isRowLayout) 0.dp else 8.dp)
                                ) {
                                    when (state.layoutMode) {
                                        0 -> {
                                            val rows = state.filteredBooks.chunked(3)
                                            rows.forEachIndexed { index, rowBooks ->
                                                item(
                                                    key = rowBooks.first().id,
                                                    contentType = "row"
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            16.dp
                                                        )
                                                    ) {
                                                        rowBooks.forEach { book ->
                                                            Box(Modifier.weight(1f)) {
                                                                BookLibraryGridItem(
                                                                    book = book,
                                                                    onClick = {
                                                                        val canOpenReader =
                                                                            !book.isPhysical && !book.localFilePath.isNullOrBlank()
                                                                        if (canOpenReader) onNavigateToReadBook(
                                                                            book.id
                                                                        )
                                                                        else onNavigateToBookDetail(
                                                                            book.id
                                                                        )
                                                                    },
                                                                    onDetails = {
                                                                        onNavigateToBookDetail(
                                                                            book.id
                                                                        )
                                                                    },
                                                                    onStatusChange = { newStatus ->
                                                                        onEvent(
                                                                            OnStatusChanged(
                                                                                book.id,
                                                                                newStatus
                                                                            )
                                                                        )
                                                                    },
                                                                    onDelete = {
                                                                        onEvent(LibraryEvent.OnDeleteBookClick(book))
                                                                    }
                                                                )
                                                            }
                                                        }
                                                        repeat(3 - rowBooks.size) {
                                                            Spacer(Modifier.weight(1f))
                                                        }
                                                    }

                                                }
                                                if (index < rows.lastIndex) {
                                                    item(
                                                        key = "divider-${rowBooks.last().id}",
                                                        contentType = "divider"
                                                    ) {
                                                        HorizontalDivider()
                                                    }
                                                }
                                            }
                                        }

                                        1 -> {
                                            state.filteredBooks.forEach { book ->
                                                val openBook: (Book) -> Unit = { book ->
                                                    val canRead = !book.isPhysical && !book.localFilePath.isNullOrBlank()
                                                    if (canRead) onNavigateToReadBook(book.id) else onNavigateToBookDetail(book.id)
                                                }
                                                item(key = book.id, contentType = "book") {
                                                    BookLibraryRow(
                                                        book = book,
                                                        onOpen = { openBook(book) },
                                                        onDetails = { onNavigateToBookDetail(book.id) },
                                                        onStatusChange = { newStatus ->
                                                            onEvent(
                                                                OnStatusChanged(
                                                                    book.id,
                                                                    newStatus
                                                                )
                                                            )
                                                        },
                                                        onDelete = {
                                                            onEvent(LibraryEvent.OnDeleteBookClick(book))
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is LibraryUiState.Empty -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            EmptyLibraryView(
                                onNavigateToAddBook = onNavigateToAddBook,
                                onImportClick = {
                                    if (!isImporting) {
                                        documentPickerLauncher.launch(
                                            arrayOf(
                                                "application/epub+zip"
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
            if (isImporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun FolderSideMarks(
    colorHex: String?,
    modifier: Modifier = Modifier
) {
    val selected = colorHex?.let { hex ->
        runCatching { Color(hex.toColorInt()) }.getOrNull()
    }
    var accent by remember { mutableStateOf(Color.Transparent) }
    LaunchedEffect(selected) {
        if (selected != null) accent = selected
    }
    val reveal by animateFloatAsState(
        targetValue = if (selected != null) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "folderSideMark"
    )
    val color by animateColorAsState(
        targetValue = accent,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "folderSideMarkColor"
    )
    if (reveal == 0f) return

    val mark = color.copy(alpha = reveal)
    Box(modifier) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(6.dp)
                .background(mark)
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(6.dp)
                .background(mark)
        )
    }
}


package com.juguito.juguitoreader.ui.registry

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.SortOption
import com.juguito.juguitoreader.domain.model.hasFilters
import com.juguito.juguitoreader.ui.common.components.BookFilterSheet
import com.juguito.juguitoreader.ui.common.components.ErrorView
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.common.components.juguitoTopBarTextFieldColors
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.registry.components.RegistryMenu
import com.juguito.juguitoreader.ui.common.components.editingInLandscape
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun RegistryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddBook: () -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    onNavigateToContentManager: () -> Unit,
    viewModel: RegistryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val isImporting by viewModel.isImporting.collectAsState()

    RegistryContent(
        state = state,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack,
        onNavigateToAddBook = onNavigateToAddBook,
        onNavigateToBookDetail = onNavigateToBookDetail,
        onNavigateToContentManager = onNavigateToContentManager,
        onImportBook = viewModel::importBook,
        effect = viewModel.effect,
        isImporting = isImporting
    )
}

@Composable
fun RegistryContent(
    state: RegistryUiState,
    onEvent: (RegistryEvent) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToAddBook: () -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    onNavigateToContentManager: () -> Unit,
    onImportBook: (Uri) -> Unit,
    effect: Flow<UiEffect>,
    isImporting: Boolean
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var flushFocusedComment by remember { mutableStateOf<(() -> Unit)?>(null) }
    val flushFocusedCommentState = rememberUpdatedState(flushFocusedComment)
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                onImportBook(it)
            }
        }
    )

    if (state.showFilterSheet) {
        BookFilterSheet(
            currentCriteria = state.criteria,
            availableSeries = state.availableSeries,
            availableAuthors = state.availableAuthors,
            onCriteriaChanged = { onEvent(RegistryEvent.OnCriteriaChanged(it)) },
            onDismiss = { onEvent(RegistryEvent.OnShowFilterSheet(false)) },
            onClearFilters = { onEvent(RegistryEvent.OnClearFilters) }
        )
    }

    LaunchedEffect(state.isSearchExpanded) {
        if (state.isSearchExpanded) {
            focusRequester.requestFocus()
        }
    }

    BackHandler {
        flushFocusedCommentState.value?.invoke()
        onNavigateBack()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                flushFocusedCommentState.value?.invoke()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    ObserveAsEvents(effect) { uiEffect ->
        when (uiEffect) {
            is UiEffect.ShowSnackbar -> {
                snackbarHostState.showSnackbar(uiEffect.message.asString(context))
            }
            else -> Unit
        }
    }

    val enlarged = LocalDensity.current.fontScale >= 1.75f
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = bar@{
            if (!state.isSearchExpanded && (editingInLandscape() || (enlarged && typing))) return@bar
            JuguitoTopBar(
                title = {
                    if (state.isSearchExpanded) {
                        TextField(
                            value = state.criteria.searchText,
                            onValueChange = { onEvent(RegistryEvent.OnSearchTextChanged(it)) },
                            placeholder = { Text(stringResource(R.string.search_registry_hint), fontSize = 14.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            colors = juguitoTopBarTextFieldColors(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        Text(
                            stringResource(R.string.registry_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    if (state.isSearchExpanded) {
                        IconButton(onClick = { onEvent(RegistryEvent.OnToggleSearch(false)) } ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close_search))
                        }
                    }
                },
                actions = {
                    if (!state.isSearchExpanded) {
                        IconButton(onClick = { onEvent(RegistryEvent.OnToggleSearch(true)) }) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = stringResource(R.string.search_hint))
                        }
                    } else {
                        val currentSearch = state.criteria.searchText
                        if (currentSearch.isNotEmpty()) {
                            IconButton(onClick = { onEvent(RegistryEvent.OnSearchTextChanged("")) }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search))
                            }
                        }
                    }
                    IconButton(onClick = { onEvent(RegistryEvent.OnShowFilterSheet(true)) }) {
                        val isFiltered = state.criteria.hasFilters()
                        BadgedBox(badge = { if (isFiltered) Badge() }) {
                            Icon(imageVector = Icons.Default.FilterList, contentDescription = stringResource(R.string.filters))
                        }
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.options))
                    }
                    RegistryMenu(
                        expanded = showMenu,
                        isImporting = isImporting,
                        onDismiss = { showMenu = false },
                        onNavigateToContentManager = onNavigateToContentManager,
                        onImport = { documentPickerLauncher.launch(arrayOf("application/epub+zip")) }
                    )
                }
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    ) { paddingValues ->
        Box(modifier = Modifier
            .padding(paddingValues)
            .fillMaxSize()
            .pointerInput(focusManager) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Final
                    )
                    val up = waitForUpOrCancellation(pass = PointerEventPass.Final)
                    if (up != null && !down.isConsumed && !up.isConsumed) {
                        focusManager.clearFocus()
                    }
                }
            }) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (state.errorMessage != null) {
                ErrorView(
                    message = state.errorMessage,
                    onRetry = { onEvent(RegistryEvent.OnDismissError) }
                )
            } else {
                val horizontalScrollState = rememberScrollState()

                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columns = RegistryColumns(maxWidth, LocalDensity.current.fontScale > 1.25f)
                    if (enlarged && maxWidth < 600.dp) {
                        val compactHeader = typing || maxHeight < 220.dp
                        LazyColumn(Modifier.fillMaxSize()) {
                            item(key = "sorting") {
                                Row(Modifier.horizontalScroll(horizontalScrollState)) {
                                    for ((label, sort) in listOf(
                                        R.string.book_col to SortOption.TITLE_ASC,
                                        R.string.rating_col to SortOption.RATING_DESC,
                                        R.string.start_col to SortOption.STARTED_AT_DESC
                                    )) {
                                        TableHeaderItem(stringResource(label), 136.dp, sort, state.criteria.sortBy) {
                                            onEvent(RegistryEvent.OnCriteriaChanged(state.criteria.copy(sortBy = it)))
                                        }
                                    }
                                }
                            }
                            if (state.filteredBooks.isEmpty()) {
                                item { EmptyRegistryState(columns.width) }
                            }
                            state.filteredBooks.forEach { book ->
                                stickyHeader(key = "title-${book.id}") {
                                    Text(
                                        book.title,
                                        modifier = Modifier.fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .clickable { onNavigateToBookDetail(book.id) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = if (compactHeader) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                item(key = book.id) {
                                    RegistryRow(
                                        columns, horizontalScrollState, book, onEvent,
                                        onEditClick = { onNavigateToBookDetail(book.id) },
                                        onFlushFocusedCommentChange = { flushFocusedComment = it },
                                        independent = true
                                    )
                                }
                            }
                            if (state.filteredBooks.isNotEmpty() && !state.isSearchExpanded &&
                                state.criteria.statuses.isEmpty() && state.criteria.series == null
                            ) {
                                item { GhostRow(onClick = onNavigateToAddBook) }
                            }
                        }
                        return@BoxWithConstraints
                    }
                    Column {
                        if (!editingInLandscape()) Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
                            RegistryLine(columns, horizontalScrollState, header = true, identity = {
                                TableHeaderItem(
                                    text = stringResource(R.string.book_col),
                                    width = columns.book,
                                    sortOption = SortOption.TITLE_ASC,
                                    currentSort = state.criteria.sortBy,
                                    onSortClick = { onEvent(RegistryEvent.OnCriteriaChanged(state.criteria.copy(sortBy = it))) }
                                )
                            }) {
                                TableHeaderItem(text = stringResource(R.string.status_col), width = columns.status)
                                VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 0.5.dp)
                                TableHeaderItem(
                                    text = stringResource(R.string.rating_col),
                                    width = columns.rating,
                                    sortOption = SortOption.RATING_DESC,
                                    currentSort = state.criteria.sortBy,
                                    onSortClick = { onEvent(RegistryEvent.OnCriteriaChanged(state.criteria.copy(sortBy = it))) }
                                )
                                VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 0.5.dp)
                                TableHeaderItem(
                                    text = stringResource(R.string.start_col),
                                    width = columns.date,
                                    sortOption = SortOption.STARTED_AT_DESC,
                                    currentSort = state.criteria.sortBy,
                                    onSortClick = { onEvent(RegistryEvent.OnCriteriaChanged(state.criteria.copy(sortBy = it))) }
                                )
                                VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 0.5.dp)
                                TableHeaderItem(text = stringResource(R.string.end_col), width = columns.date)
                                VerticalDivider(modifier = Modifier.fillMaxHeight(), thickness = 0.5.dp)
                                TableHeaderItem(text = stringResource(R.string.comment_col), width = columns.comment)
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        if (state.filteredBooks.isEmpty()) {
                            EmptyRegistryState(columns.width)
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(
                                    items = state.filteredBooks,
                                    key = { it.id }
                                ) { book ->
                                    RegistryRow(
                                        columns = columns,
                                        scroll = horizontalScrollState,
                                        book = book,
                                        onEvent = onEvent,
                                        onEditClick = { onNavigateToBookDetail(book.id) },
                                        onFlushFocusedCommentChange = { flushFocusedComment = it }
                                    )
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                if (!state.isSearchExpanded && state.criteria.statuses.isEmpty() && state.criteria.series == null) {
                                    item {
                                        GhostRow(onClick = onNavigateToAddBook)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.juguito.juguitoreader.ui.registry

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.SortOption
import com.juguito.juguitoreader.domain.model.hasFilters
import com.juguito.juguitoreader.ui.common.components.BookFilterSheet
import com.juguito.juguitoreader.ui.common.components.ErrorView
import com.juguito.juguitoreader.ui.common.components.JuguitoDatePickerDialog
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.common.components.juguitoTopBarTextFieldColors
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.common.toUiText
import com.juguito.juguitoreader.ui.library.components.LibraryCover
import com.juguito.juguitoreader.ui.registry.components.RegistryMenu
import com.juguito.juguitoreader.ui.library.components.statusAccent
import com.juguito.juguitoreader.ui.common.components.editingInLandscape
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow

private data class RegistryColumns(val width: Dp, val largeText: Boolean) {
    val stacked = width < 360.dp || (largeText && width < 600.dp)
    val book = if (stacked) width else (width * 0.45f).coerceAtMost(300.dp)
    private val viewport = if (stacked) width else width - book
    val status = if (largeText) 182.dp else 122.dp
    val rating = if (largeText) 124.dp else 88.dp
    val date = if (largeText) 208.dp else 138.dp
    val comment = viewport.coerceAtMost(360.dp)
}

// The header and every visible row use the same scroll position and column widths.
@Composable
private fun RegistryLine(
    columns: RegistryColumns,
    scroll: ScrollState,
    header: Boolean = false,
    identity: @Composable () -> Unit,
    fields: @Composable RowScope.() -> Unit
) {
    val values: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier.horizontalScroll(scroll)
                .heightIn(min = if (header || columns.stacked) 48.dp else 96.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            content = fields
        )
    }
    if (columns.stacked) {
        Column {
            identity()
            values(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            identity()
            values(Modifier.weight(1f))
        }
    }
}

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

@Composable
fun EmptyRegistryState(width: Dp) {
    Column(
        modifier = Modifier
            .width(width)
            .padding(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.no_books_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TableHeaderItem(
    text: String,
    width: Dp,
    sortOption: SortOption? = null,
    currentSort: SortOption? = null,
    onSortClick: (SortOption) -> Unit = {}
) {
    val isSorting = when (sortOption) {
        SortOption.TITLE_ASC -> currentSort == SortOption.TITLE_ASC || currentSort == SortOption.TITLE_DESC
        SortOption.RATING_DESC -> currentSort == SortOption.RATING_DESC || currentSort == SortOption.RATING_ASC
        SortOption.STARTED_AT_DESC -> currentSort == SortOption.STARTED_AT_DESC || currentSort == SortOption.STARTED_AT_ASC
        else -> false
    }

    Box(
        modifier = Modifier
            .width(width)
            .heightIn(min = 48.dp)
            .then(if (sortOption != null) Modifier.clickable {
                val nextSort = when (sortOption) {
                    SortOption.TITLE_ASC -> when (currentSort) {
                        SortOption.TITLE_ASC -> SortOption.TITLE_DESC
                        SortOption.TITLE_DESC -> SortOption.STARTED_AT_DESC
                        else -> SortOption.TITLE_ASC
                    }

                    SortOption.RATING_DESC -> when (currentSort) {
                        SortOption.RATING_DESC -> SortOption.RATING_ASC
                        SortOption.RATING_ASC -> SortOption.STARTED_AT_DESC
                        else -> SortOption.RATING_DESC
                    }

                    SortOption.STARTED_AT_DESC -> when (currentSort) {
                        SortOption.STARTED_AT_DESC -> SortOption.STARTED_AT_ASC
                        else -> SortOption.STARTED_AT_DESC
                    }

                    else -> sortOption
                }
                onSortClick(nextSort)
            } else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isSorting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (sortOption != null) {
                val icon = when (currentSort) {
                    SortOption.TITLE_ASC if sortOption == SortOption.TITLE_ASC -> Icons.Default.ArrowUpward
                    SortOption.TITLE_DESC if sortOption == SortOption.TITLE_ASC -> Icons.Default.ArrowDownward
                    SortOption.RATING_DESC if sortOption == SortOption.RATING_DESC -> Icons.Default.ArrowDownward
                    SortOption.RATING_ASC if sortOption == SortOption.RATING_DESC -> Icons.Default.ArrowUpward
                    SortOption.STARTED_AT_DESC if sortOption == SortOption.STARTED_AT_DESC -> Icons.Default.ArrowDownward
                    SortOption.STARTED_AT_ASC if sortOption == SortOption.STARTED_AT_DESC -> Icons.Default.ArrowUpward
                    else -> null
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistryRow(
    columns: RegistryColumns,
    scroll: ScrollState,
    book: Book,
    onEvent: (RegistryEvent) -> Unit,
    onEditClick: () -> Unit,
    onFlushFocusedCommentChange: ((() -> Unit)?) -> Unit,
    independent: Boolean = false
) {
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var localComment by remember { mutableStateOf(book.comment ?: "") }
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    fun flushComment() {
        if (localComment != (book.comment ?: "")) {
            onEvent(RegistryEvent.OnCommentChanged(book.id, localComment))
        }
    }

    val flushCommentState = rememberUpdatedState { flushComment() }

    LaunchedEffect(book.comment) {
        if (!isFocused) {
            localComment = book.comment ?: ""
        }
    }

    DisposableEffect(book.id) {
        onDispose {
            flushCommentState.value()
        }
    }

    if (showStartDatePicker) {
        JuguitoDatePickerDialog(
            initialDate = book.startDate,
            onDateSelected = { onEvent(RegistryEvent.OnStartDateChanged(book.id, it)) },
            onDismiss = { showStartDatePicker = false },
            onClear = { onEvent(RegistryEvent.OnStartDateChanged(book.id, null)) }
        )
    }

    if (showEndDatePicker) {
        JuguitoDatePickerDialog(
            initialDate = book.endDate,
            onDateSelected = { onEvent(RegistryEvent.OnEndDateChanged(book.id, it)) },
            onDismiss = { showEndDatePicker = false },
            onClear = { onEvent(RegistryEvent.OnEndDateChanged(book.id, null)) }
        )
    }

    val comment: @Composable () -> Unit = {
        Box(modifier = Modifier
            .then(if (independent) {
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            } else Modifier.width(columns.comment).fillMaxHeight())
            .clickable { focusRequester.requestFocus() }
            .padding(12.dp), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = localComment,
                onValueChange = { localComment = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        val wasFocused = isFocused
                        isFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            onFlushFocusedCommentChange { flushCommentState.value() }
                        } else if (wasFocused) {
                            flushCommentState.value()
                            onFlushFocusedCommentChange(null)
                        }
                    }
                    .semantics { contentDescription = book.title },
                maxLines = 3,
                decorationBox = { innerTextField ->
                    if (localComment.isEmpty()) {
                        Text(
                            stringResource(R.string.write_comment_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
    if (independent) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onEditClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LibraryCover(book, Modifier.width(48.dp), showFavourite = false)
                Column(Modifier.weight(1f)) {
                    if (book.author.isNotBlank()) Text(book.author, style = MaterialTheme.typography.bodyMedium)
                    if (!book.series.isNullOrBlank()) {
                        Text(
                            book.series + (book.seriesOrder?.let { " #" + it.toString().removeSuffix(".0") } ?: ""),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            RegistryStatusPicker(book.status) { onEvent(RegistryEvent.OnStatusChanged(book.id, it)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.rating_col), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Box(Modifier.width(columns.rating)) {
                    RegistryRatingInput(book.rating) { onEvent(RegistryEvent.OnRatingChanged(book.id, it)) }
                }
            }
            RegistryDate(R.string.start_col, book.startDate) { showStartDatePicker = true }
            RegistryDate(R.string.end_col, book.endDate) { showEndDatePicker = true }
            Text(stringResource(R.string.comment_col), style = MaterialTheme.typography.labelLarge)
            comment()
        }
        return
    }
    RegistryLine(columns, scroll, identity = {
        Row(
            modifier = Modifier
                .width(columns.book)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClickLabel = stringResource(R.string.edit), onClick = onEditClick)
                .heightIn(min = if (columns.stacked) 64.dp else 96.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (columns.book >= 230.dp) {
                LibraryCover(book, Modifier.width(if (columns.largeText) 72.dp else 56.dp), showFavourite = false)
            }
            Column(Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (book.author.isNotBlank()) {
                    Text(book.author, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!book.series.isNullOrBlank()) {
                    Text(
                        text = book.series + (book.seriesOrder?.let { " #" + it.toString().removeSuffix(".0") } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }) {
        Box(modifier = Modifier
            .width(columns.status)
            .fillMaxHeight(), contentAlignment = Alignment.Center) {
            RegistryStatusPicker(book.status) { onEvent(RegistryEvent.OnStatusChanged(book.id, it)) }
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier
            .width(columns.rating)
            .fillMaxHeight(), contentAlignment = Alignment.Center) {
            RegistryRatingInput(book.rating) { onEvent(RegistryEvent.OnRatingChanged(book.id, it)) }
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .width(columns.date)
                .fillMaxHeight()
                .clickable { showStartDatePicker = true }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(formatDate(book.startDate), style = MaterialTheme.typography.bodyMedium)
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .width(columns.date)
                .fillMaxHeight()
                .clickable { showEndDatePicker = true }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatDate(book.endDate),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        comment()
    }
}

@Composable
private fun RegistryDate(label: Int, date: Long?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Text(formatDate(date), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun GhostRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = stringResource(R.string.add_new_book_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RegistryStatusPicker(status: BookStatus, onStatusSelected: (BookStatus) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.padding(horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.DropdownList) { expanded = true }
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusDot(status)
            Text(
                status.toUiText().asString(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface
            )
            Icon(Icons.Default.ArrowDropDown, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = colors.surfaceContainer
        ) {
            BookStatus.entries.forEach { statusOption ->
                val current = statusOption == status
                DropdownMenuItem(
                    modifier = Modifier.semantics { selected = current }
                        .then(if (current) Modifier.background(colors.primaryContainer) else Modifier),
                    leadingIcon = { StatusDot(statusOption) },
                    text = {
                        Text(
                            statusOption.toUiText().asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (current) colors.onPrimaryContainer else colors.onSurface,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (current) Icon(Icons.Default.Check, null, tint = colors.onPrimaryContainer)
                    },
                    onClick = {
                        expanded = false
                        if (!current) onStatusSelected(statusOption)
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusDot(status: BookStatus) {
    Spacer(Modifier.size(8.dp).background(statusAccent(status), CircleShape))
}

@Composable
fun RegistryRatingInput(rating: Float, onRatingChanged: (Float) -> Unit) {
    var textValue by remember { mutableStateOf(if (rating == 0f) "" else rating.toString()) }
    var focused by remember { mutableStateOf(false) }
    // Keep an unfinished decimal intact while the repository echoes each valid change.
    LaunchedEffect(rating, focused) {
        if (!focused) textValue = if (rating == 0f) "" else rating.toString()
    }

    val color = MaterialTheme.colorScheme.onSurface

    BasicTextField(
        value = textValue,
        onValueChange = { newValue ->
            val clean = newValue.replace(',', '.')
            val number = clean.toFloatOrNull()
            val valid = number != null && number in 0f..10f && clean.all { it.isDigit() || it == '.' }
            if (clean.isEmpty() || clean == "." || valid || clean.length < textValue.length) {
                textValue = clean
                if (clean.isEmpty()) onRatingChanged(0f)
                else if (valid && number != null) onRatingChanged(number)
            }
        },
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused },
        singleLine = true,
        decorationBox = { innerTextField ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp, horizontal = 8.dp)
            ) {
                if (textValue.isEmpty()) {
                    Text("-", style = MaterialTheme.typography.bodyMedium, color = color)
                }
                innerTextField()
            }
        }
    )
}

private fun formatDate(millis: Long?): String {
    if (millis == null) return "-"
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}

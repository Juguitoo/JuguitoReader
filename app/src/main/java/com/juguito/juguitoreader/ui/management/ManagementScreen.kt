package com.juguito.juguitoreader.ui.management

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Folder
import com.juguito.juguitoreader.domain.model.Genre
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.common.components.juguitoTopBarTextFieldColors
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.common.components.JuguitoDialog
import com.juguito.juguitoreader.ui.genre.AddGenreDialog
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun ManagementScreen(
    onNavigateBack: () -> Unit,
    managementMessage: Int? = null,
    onClearManagementMessage: () -> Unit,
    onNavigateToEditFolder: (Int) -> Unit,
    onNavigateToAddFolder: () -> Unit,
    viewModel: ManagementViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    ManagementContent(
        onNavigateBack = onNavigateBack,
        state = state,
        onEvent = viewModel::onEvent,
        managementMessage = managementMessage,
        onClearManagementMessage = onClearManagementMessage,
        onNavigateToEditFolder = onNavigateToEditFolder,
        onNavigateToAddFolder = onNavigateToAddFolder,
        effect = viewModel.effect
    )
}

@Composable
fun ManagementContent(
    onNavigateBack: () -> Unit,
    state: ManagementUiState,
    onEvent: (ManagementEvent) -> Unit,
    managementMessage: Int?,
    onClearManagementMessage: () -> Unit,
    onNavigateToEditFolder: (Int) -> Unit,
    onNavigateToAddFolder: () -> Unit,
    effect: Flow<UiEffect>
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(managementMessage) {
        managementMessage?.let {
            snackbarHostState.showSnackbar(UiText.StringResource(it).asString(context))
            onClearManagementMessage()
        }
    }

    var folderToDelete by remember { mutableStateOf<Folder?>(null) }
    var genreToDelete by remember { mutableStateOf<Genre?>(null) }
    var showAddGenreDialog by remember { mutableStateOf(false) }

    ObserveAsEvents(effect) { uiEffect ->
        when (uiEffect) {
            is UiEffect.ShowSnackbar -> {
                snackbarHostState.showSnackbar(uiEffect.message.asString(context))
            }
            else -> Unit
        }
    }

    LaunchedEffect(state.isSearchActive) {
        if (state.isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    if (folderToDelete != null) {
        JuguitoDialog(
            onDismissRequest = { folderToDelete = null },
            title = stringResource(R.string.delete_folder_title),
            message = stringResource(R.string.delete_folder_confirmation, folderToDelete?.name ?: ""),
            confirmButtonText = stringResource(R.string.delete),
            onConfirm = {
                folderToDelete?.let { onEvent(ManagementEvent.OnDeleteFolder(it.id)) }
                folderToDelete = null
            },
            dismissButtonText = stringResource(R.string.cancel),
            isDestructive = true
        )
    }

    if (genreToDelete != null) {
        JuguitoDialog(
            onDismissRequest = { genreToDelete = null },
            title = stringResource(R.string.delete_genre_title),
            message = stringResource(R.string.delete_genre_confirmation, genreToDelete?.name ?: ""),
            confirmButtonText = stringResource(R.string.delete),
            onConfirm = {
                genreToDelete?.let { onEvent(ManagementEvent.OnDeleteGenre(it.id)) }
                genreToDelete = null
            },
            dismissButtonText = stringResource(R.string.cancel),
            isDestructive = true
        )
    }

    if (showAddGenreDialog) {
        AddGenreDialog(
            onDismissRequest = { showAddGenreDialog = false }
        )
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
        topBar = {
            JuguitoTopBar(
                title = {
                    if (state.isSearchActive) {
                        TextField(
                            value = state.searchQuery,
                            onValueChange = { onEvent(ManagementEvent.OnSearchQueryChanged(it)) },
                            placeholder = { Text(stringResource(R.string.search_library_hint), fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                            colors = juguitoTopBarTextFieldColors(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        Text(
                            stringResource(R.string.content_manager),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    if (!state.isSearchActive) {
                        IconButton(onClick = { onNavigateBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    } else {
                        IconButton(onClick = { onEvent(ManagementEvent.OnToggleSearch) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    if (state.isSearchActive) {
                        val currentSearch = state.searchQuery
                        if (currentSearch.isNotEmpty()) {
                            IconButton(onClick = { onEvent(ManagementEvent.OnSearchQueryChanged("")) }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                            }
                        }
                    } else {
                        IconButton(onClick = { onEvent(ManagementEvent.OnToggleSearch) }) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search_hint))
                        }
                    }
                    IconButton(onClick = { if (state.selectedTab == 0) {onNavigateToAddFolder()} else {showAddGenreDialog = true} }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.create))
                    }
                }
            )
        }
    ) { paddingValues ->
        val filteredFolders = remember(state.folders, state.searchQuery) {
            state.folders.filter { it.name.contains(state.searchQuery, ignoreCase = true) }
        }
        val filteredGenres = remember(state.genres, state.searchQuery) {
            state.genres.filter { it.name.contains(state.searchQuery, ignoreCase = true) }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            PrimaryTabRow(selectedTabIndex = state.selectedTab) {
                Tab(
                    selected = state.selectedTab == 0,
                    onClick = { onEvent(ManagementEvent.OnTabSelected(0)) },
                    text = { Text(stringResource(R.string.folders)) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { onEvent(ManagementEvent.OnTabSelected(1)) },
                    text = { Text(stringResource(R.string.genres)) }
                )
            }

            when (state.selectedTab) {
                0 -> when {
                    state.folders.isEmpty() -> FolderManagementEmptyState(
                        onCreateFolder = onNavigateToAddFolder
                    )
                    filteredFolders.isEmpty() -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_search_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> FolderList(
                        folders = filteredFolders,
                        onEdit = { onNavigateToEditFolder(it.id) },
                        onDelete = { folderToDelete = it }
                    )
                }
                1 -> GenreList(
                    genres = filteredGenres,
                    genreToEditId = state.genreToEdit?.id,
                    editName = state.newGenreName,
                    onGenreNameChanged = { onEvent(ManagementEvent.OnGenreNameChanged(it)) },
                    onUpdateConfirm = { onEvent(ManagementEvent.OnUpdateGenreConfirm) },
                    onCancelEdit = { onEvent(ManagementEvent.OnCancelEditGenre) },
                    onEdit = { onEvent(ManagementEvent.OnEditGenreClick(it)) },
                    onDelete = { genreToDelete = it }
                )
            }
        }
    }
}

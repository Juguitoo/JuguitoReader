package com.juguito.juguitoreader.ui.tbr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.common.components.BookActionIcon
import com.juguito.juguitoreader.ui.common.components.BookActionsPopup
import com.juguito.juguitoreader.ui.common.components.ErrorView
import com.juguito.juguitoreader.ui.common.components.JuguitoDialog
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.theme.LoraFontFamily


@Composable
fun TbrScreen(viewModel: TbrViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    ObserveAsEvents(viewModel.effect) {
        if (it is UiEffect.ShowSnackbar) snackbar.showSnackbar(it.message.asString(context))
    }
    TbrContent(state, viewModel::onEvent, snackbar)
}

@Composable
internal fun TbrContent(
    state: TbrUiState,
    onEvent: (TbrEvent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() }
) {
    val focus = LocalFocusManager.current
    val add = { onEvent(TbrEvent.Edit(TbrEntry())) }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            JuguitoTopBar(
                centerAligned = true,
                navigationIcon = {
                    if (state.entries.isNotEmpty() && state.loadError == null) {
                        IconButton(onClick = {
                            focus.clearFocus()
                            onEvent(TbrEvent.OpenDraw)
                        }) {
                            Icon(Icons.Default.Casino, stringResource(R.string.tbr_draw))
                        }
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.tbr_title), fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (state.entries.isNotEmpty()) {
                            val count = state.entries.size
                            Text(when {
                                state.query.isNotBlank() ->
                                    stringResource(R.string.tbr_count, state.matches.size, count)
                                count == 1 -> stringResource(R.string.one_book)
                                else -> stringResource(R.string.multiple_books, count)
                            },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    if (state.entries.isNotEmpty() && state.loadError == null) {
                        FilledTonalIconButton(onClick = add, colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )) {
                            Icon(Icons.Default.Add, stringResource(R.string.tbr_add))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.Center) {
            when {
                state.loading -> CircularProgressIndicator()
                state.loadError != null -> ErrorView(state.loadError.asString(), { onEvent(TbrEvent.Retry) })
                state.entries.isEmpty() -> EmptyList(add)
                else -> TbrList(state, onEvent)
            }
        }
    }
    state.draft?.let { TbrEditor(it, state.busy, state.saveError, onEvent) }
    when {
        state.draw != null -> TbrDrawDialog(state.candidates, state.draw, onEvent)
        state.drawFilters != null -> TbrFilterSheet(state.drawFilters, state.candidates.size, state.entries.size, onEvent)
    }
    state.pendingRemoval?.let { entry ->
        JuguitoDialog(
            onDismissRequest = { onEvent(TbrEvent.Dismiss) },
            title = stringResource(R.string.tbr_remove),
            message = stringResource(R.string.tbr_remove_message,
                if (entry.title.length > 50) entry.title.take(49) + "…" else entry.title),
            confirmButtonText = stringResource(R.string.delete),
            onConfirm = { onEvent(TbrEvent.ConfirmRemoval) },
            isDestructive = true,
            confirmEnabled = !state.busy
        )
    }
}

@Composable
private fun EmptyList(add: () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(Icons.Outlined.AutoStories, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.tbr_empty), style = MaterialTheme.typography.titleLarge,
            fontFamily = LoraFontFamily, textAlign = TextAlign.Center)
        Text(stringResource(R.string.tbr_description), textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = add) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.tbr_add))
        }
    }
}

@Composable
private fun TbrList(state: TbrUiState, onEvent: (TbrEvent) -> Unit) {
    val matches = state.matches
    Column(Modifier.fillMaxSize()) {
        TextField(
            value = state.query,
            onValueChange = { onEvent(TbrEvent.Search(it)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) },
            placeholder = { Text(stringResource(R.string.tbr_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onEvent(TbrEvent.Search("")) }) {
                        Icon(Icons.Default.Clear, stringResource(R.string.clear_search))
                    }
                }
            },
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = MaterialTheme.shapes.large
        )
        if (matches.isEmpty()) {
            Text(stringResource(R.string.tbr_no_matches), Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(matches, key = { it.id }) { entry ->
                FilledTbrCard(entry, onEvent)
            }
        }
    }
}

@Composable
private fun FilledTbrCard(entry: TbrEntry, onEvent: (TbrEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceContainerLow),
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp)) {
            TbrCover(entry, Modifier.width(72.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).heightIn(min = 108.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row {
                    Column(Modifier.weight(1f).padding(top = 4.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold, fontFamily = LoraFontFamily)
                        if (entry.author.isNotBlank()) {
                            Text(entry.author, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                    Box {
                        IconButton(onClick = { expanded = true }) {
                            Icon(Icons.Default.MoreVert, stringResource(R.string.options))
                        }
                        if (expanded) {
                            BookActionsPopup(onDismiss = { expanded = false }) {
                                BookActionIcon(Icons.Default.Edit, stringResource(R.string.tbr_edit)) {
                                    expanded = false
                                    onEvent(TbrEvent.Edit(entry))
                                }
                                BookActionIcon(Icons.Default.Delete, stringResource(R.string.tbr_remove), colors.error) {
                                    expanded = false
                                    onEvent(TbrEvent.Remove(entry))
                                }
                            }
                        }
                    }
                }
                val details = listOf(entry.series, entry.genre).filter(String::isNotBlank)
                if (details.isNotEmpty()) {
                    Surface(Modifier.padding(end = 10.dp, top = 8.dp), shape = MaterialTheme.shapes.medium,
                        color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))) {
                        Text(details.joinToString(" · "), Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

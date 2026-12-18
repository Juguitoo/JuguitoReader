package com.juguito.juguitoreader.ui.reader.components

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.ReaderShortcut
import com.juguito.juguitoreader.ui.reader.BottomBarMode
import com.juguito.juguitoreader.ui.reader.ReaderEvent
import com.juguito.juguitoreader.ui.reader.ReaderTheme
import com.juguito.juguitoreader.ui.reader.ReaderUiState
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderControls(
    state: ReaderUiState.Success,
    onEvent: (ReaderEvent) -> Unit,
    onOpenDrawer: () -> Unit,
    sessionDuration: () -> Long
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val buttonWidth = with(LocalDensity.current) { 48.dp.roundToPx() }
    var capacity by remember { mutableIntStateOf(3) }
    val chrome = Color(state.theme.textColor.toColorInt())
    val page = Color(state.theme.bgColor.toColorInt())
    val panelColor = when (state.theme) {
        ReaderTheme.NIGHT -> Color(0xFF222222)
        ReaderTheme.SEPIA -> Color(0xFFFBF7EF)
        ReaderTheme.DAY -> Color.White
    }
    var mode by rememberSaveable { mutableStateOf(BottomBarMode.DEFAULT) }
    var panel by rememberSaveable { mutableStateOf<ReaderPanel?>(null) }
    var showFonts by rememberSaveable { mutableStateOf(false) }
    var brightness by remember(state.brightness) { mutableFloatStateOf(state.brightness) }

    LaunchedEffect(brightness) {
        activity?.window?.let { window ->
            window.attributes = window.attributes.apply { screenBrightness = brightness }
        }
    }
    LaunchedEffect(state.isControlsVisible) {
        if (!state.isControlsVisible) mode = BottomBarMode.DEFAULT
    }

    fun perform(action: ReaderShortcut) {
        panel = null
        when (action) {
            ReaderShortcut.TEXT -> mode = BottomBarMode.FONT_SIZE
            ReaderShortcut.BRIGHTNESS -> mode = BottomBarMode.BRIGHTNESS
            ReaderShortcut.FONT -> showFonts = true
            ReaderShortcut.FOOTER -> panel = ReaderPanel.FOOTER
            ReaderShortcut.RULER -> {
                val enable = !state.layout.rulerEnabled
                onEvent(ReaderEvent.OnLayoutChanged(state.layout.copy(rulerEnabled = enable)))
                if (enable) {
                    onEvent(ReaderEvent.OnToggleControls)
                    Toast.makeText(context, R.string.reader_ruler_hint, Toast.LENGTH_SHORT).show()
                }
            }
            ReaderShortcut.THEME -> {
                val themes = ReaderTheme.entries
                onEvent(ReaderEvent.OnThemeChanged(themes[(state.theme.ordinal + 1) % themes.size]))
            }
        }
    }

    if (showFonts) {
        ReaderFontSheet(state.readerFont, state.theme, onDismiss = { showFonts = false }) {
            onEvent(ReaderEvent.OnFontChanged(it))
            showFonts = false
        }
    }
    panel?.let {
        ReaderLayoutSheet(it, capacity, state, sessionDuration, onPanel = { panel = it }, onAction = ::perform) { layout ->
            onEvent(ReaderEvent.OnLayoutChanged(layout))
            panel = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(state.isControlsVisible, enter = slideInVertically { -it }, exit = slideOutVertically { -it }) {
            Column {
                TopAppBar(
                    title = {
                        Text(state.book.title, fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(ReaderEvent.OnBackRequested) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { onEvent(ReaderEvent.OnToggleSessionsDialog) }) {
                            Icon(Icons.Default.BarChart, stringResource(R.string.stats))
                        }
                        IconButton(onClick = { onEvent(ReaderEvent.OnToggleBookmarksList) }) {
                            Icon(Icons.Default.Bookmark, stringResource(R.string.bookmarks))
                        }
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.AutoMirrored.Filled.List, stringResource(R.string.index))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = page, titleContentColor = chrome,
                        navigationIconContentColor = chrome, actionIconContentColor = chrome)
                )
                HorizontalDivider(color = chrome.copy(alpha = 0.13f))
            }
        }

        AnimatedVisibility(
            visible = state.isControlsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            Surface(
                modifier = Modifier.navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 14.dp).widthIn(max = 520.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = panelColor,
                contentColor = chrome,
                shadowElevation = 10.dp
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).onSizeChanged {
                    // Reserve one full touch target for More, including in split screen.
                    capacity = (it.width / buttonWidth - 1).coerceIn(0, ReaderShortcut.entries.size)
                }) {
                    if (mode == BottomBarMode.DEFAULT) {
                        ChapterProgress(state, onEvent)
                        HorizontalDivider(Modifier.padding(horizontal = 10.dp), color = chrome.copy(alpha = 0.12f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            val actions = state.layout.shortcuts.take(capacity)
                            val size = (24 - 2 * (actions.size - 3).coerceAtLeast(0)).coerceAtLeast(18).dp
                            actions.forEach { action ->
                                IconButton(onClick = { perform(action) }) {
                                    val active = action == ReaderShortcut.RULER && state.layout.rulerEnabled
                                    Icon(action.icon, stringResource(action.actionLabel(state.layout)), Modifier.size(size),
                                        tint = if (active) MaterialTheme.colorScheme.primary else chrome)
                                }
                            }
                            IconButton(onClick = { panel = ReaderPanel.MORE }) {
                                Icon(Icons.Default.MoreHoriz, stringResource(R.string.more_options), Modifier.size(size))
                            }
                        }
                    } else {
                        val text = mode == BottomBarMode.FONT_SIZE
                        if (text) {
                            TextButton(onClick = { showFonts = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.FontDownload, stringResource(R.string.reader_font), tint = chrome)
                                Text(stringResource(state.readerFont.label), Modifier.padding(horizontal = 8.dp),
                                    color = chrome, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Default.ArrowDropDown, null, tint = chrome)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { mode = BottomBarMode.DEFAULT }) {
                                Icon(Icons.Default.Close, stringResource(R.string.close))
                            }
                            val icon = if (text) Icons.Default.FormatSize else Icons.Default.LightMode
                            Icon(icon, null, Modifier.size(16.dp))
                            val sliderValue = if (text) state.textZoom.toFloat() else brightness
                            val spokenValue = if (text) state.textZoom else (brightness * 100).toInt()
                            Slider(
                                value = sliderValue,
                                onValueChange = {
                                    if (text) onEvent(ReaderEvent.OnTextZoomChanged(it.toInt()))
                                    else {
                                        brightness = it
                                        onEvent(ReaderEvent.OnBrightnessChanged(it))
                                    }
                                },
                                valueRange = if (text) 50f..200f else 0.05f..1f,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                                    .semantics {
                                        contentDescription = context.getString(
                                            if (text) R.string.font_size else R.string.brightness
                                        )
                                        stateDescription = context.getString(
                                            R.string.reader_control_value_percent,
                                            spokenValue
                                        )
                                    },
                                thumb = { Box(Modifier.size(16.dp).background(chrome, CircleShape)) },
                                track = { positions ->
                                    SliderDefaults.Track(sliderState = positions, modifier = Modifier.height(3.dp),
                                        colors = SliderDefaults.colors(activeTrackColor = chrome,
                                            inactiveTrackColor = chrome.copy(alpha = 0.22f)))
                                }
                            )
                            Icon(icon, null, Modifier.padding(end = 12.dp).size(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterProgress(state: ReaderUiState.Success, onEvent: (ReaderEvent) -> Unit) {
    val count = state.epubContent.spine.size
    val chapter = state.currentChapterIndex
    val progress = (chapter + state.readingProgress.scrollPosition.coerceIn(0f, 1f)) / count.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onEvent(ReaderEvent.OnPreviousChapter) }, enabled = chapter > 0) {
            Icon(Icons.Default.ChevronLeft, stringResource(R.string.previous_chapter))
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(4.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.14f),
            drawStopIndicator = {}
        )
        Text("${chapter + 1} / $count", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelLarge)
        IconButton(onClick = { onEvent(ReaderEvent.OnNextChapter) }, enabled = chapter < count - 1) {
            Icon(Icons.Default.ChevronRight, stringResource(R.string.next_chapter))
        }
    }
}

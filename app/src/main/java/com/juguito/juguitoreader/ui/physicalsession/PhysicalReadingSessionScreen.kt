package com.juguito.juguitoreader.ui.physicalsession

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.home.components.BookCover
import com.juguito.juguitoreader.ui.theme.ClassicDarkColorScheme
import com.juguito.juguitoreader.ui.theme.JuguitoColorScheme
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhysicalReadingSessionScreen(
    onNavigateBack: () -> Unit,
    viewModel: PhysicalReadingSessionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHost = remember { SnackbarHostState() }
    val inheritedColors = MaterialTheme.colorScheme
    val colors = when (state.darkTheme) {
        true -> ClassicDarkColorScheme
        false -> JuguitoColorScheme
        null -> inheritedColors
    }

    if (state.clock.isRunning) {
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
    }
    SessionSystemBars(state.darkTheme)

    ObserveAsEvents(viewModel.effects) { effect ->
        when (effect) {
            UiEffect.NavigateBack -> onNavigateBack()
            is UiEffect.ShowSnackbar -> snackbarHost.showSnackbar(effect.message.asString(context))
            else -> Unit
        }
    }
    BackHandler { onEvent(PhysicalReadingSessionEvent.Back) }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = colors.background,
            snackbarHost = { SnackbarHost(snackbarHost) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.session_title),
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(PhysicalReadingSessionEvent.Back) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.session_back))
                        }
                    },
                    actions = {
                        val dark = colors.background.luminance() < 0.5f
                        IconButton(onClick = { onEvent(PhysicalReadingSessionEvent.ChangeTheme(!dark)) }) {
                            Icon(
                                imageVector = if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = stringResource(
                                    if (dark) R.string.session_light_theme else R.string.session_dark_theme
                                )
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
                )
            }
        ) { padding ->
            val book = state.book
            if (book != null) {
                SessionContent(book, state.clock, onEvent, Modifier.padding(padding))
                when (state.dialog) {
                    SessionDialog.EXIT -> ExitSessionDialog(onEvent)
                    SessionDialog.FINISH -> FinishSessionDialog(state, book, onEvent)
                    null -> Unit
                }
            } else {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    if (state.loading) {
                        CircularProgressIndicator()
                    } else {
                        Text(stringResource(R.string.error_book_not_found))
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionSystemBars(dark: Boolean?) {
    val activity = LocalActivity.current
    val view = LocalView.current
    if (activity != null && dark != null && !view.isInEditMode) {
        DisposableEffect(activity, view, dark) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            val previousStatus = controller.isAppearanceLightStatusBars
            val previousNavigation = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            onDispose {
                controller.isAppearanceLightStatusBars = previousStatus
                controller.isAppearanceLightNavigationBars = previousNavigation
            }
        }
    }
}

@Composable
private fun SessionContent(
    book: Book,
    clock: PhysicalReadingClock,
    onEvent: (PhysicalReadingSessionEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val height = maxHeight
        Column(
            modifier = Modifier.widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = height)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            SessionBookCard(book)
            SessionClock(clock, Modifier.padding(vertical = 32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onEvent(PhysicalReadingSessionEvent.TogglePause) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(if (clock.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (clock.isRunning) R.string.session_pause else R.string.session_resume))
                }
                FilledTonalButton(
                    onClick = { onEvent(PhysicalReadingSessionEvent.Finish) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.Check, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.session_finish))
                }
            }
        }
    }
}

@Composable
private fun SessionBookCard(book: Book) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCover(book.coverUrl, Modifier.size(width = 56.dp, height = 82.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val progress = book.readingProgress
                val current = progress?.currentValue
                val total = progress?.totalValue
                if (progress != null && progress.progressUnit != ProgressUnit.DIGITAL &&
                    current != null && total != null && total > 0
                ) {
                    Text(
                        text = stringResource(
                            if (progress.progressUnit == ProgressUnit.PAGES) R.string.session_page_of
                            else R.string.session_chapter_of,
                            current, total
                        ),
                        modifier = Modifier.align(Alignment.End),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = LoraFontFamily,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (book.author.isNotBlank()) {
                    Text(
                        book.author,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionClock(clock: PhysicalReadingClock, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        visible = true
        onPauseOrDispose { visible = false }
    }
    val elapsed by produceState(clock.elapsedAt(SystemClock.elapsedRealtime()), clock, visible) {
        do {
            value = clock.elapsedAt(SystemClock.elapsedRealtime())
            if (visible && clock.isRunning) delay(1000 - value % 1000)
        } while (visible && clock.isRunning)
    }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.widthIn(max = 340.dp).fillMaxWidth(0.82f), contentAlignment = Alignment.Center) {
        val timerStyle = if (maxWidth < 220.dp) MaterialTheme.typography.headlineMedium
        else MaterialTheme.typography.displaySmall
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .border(3.dp, if (clock.isRunning) colors.primary else colors.outlineVariant, CircleShape)
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(7.dp).background(if (clock.isRunning) colors.primary else colors.outline, CircleShape))
                Text(stringResource(if (clock.isRunning) R.string.session_reading else R.string.session_paused))
            }
            Text(
                formatSessionTime(elapsed),
                style = timerStyle.copy(fontFeatureSettings = "tnum"),
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun formatSessionTime(elapsedMillis: Long): String {
    val seconds = elapsedMillis / 1000
    return listOf(seconds / 3600, seconds / 60 % 60, seconds % 60)
        .joinToString(":") { it.toString().padStart(2, '0') }
}

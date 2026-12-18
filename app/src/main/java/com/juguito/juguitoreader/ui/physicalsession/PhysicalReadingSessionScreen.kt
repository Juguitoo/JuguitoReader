package com.juguito.juguitoreader.ui.physicalsession

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import com.juguito.juguitoreader.ui.common.components.wideWindow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.common.functions.ObserveAsEvents
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import com.juguito.juguitoreader.ui.physicalsession.components.SessionBookCard
import com.juguito.juguitoreader.ui.physicalsession.components.SessionClock
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import com.juguito.juguitoreader.ui.theme.accentOnSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhysicalReadingSessionScreen(
    onNavigateBack: () -> Unit,
    viewModel: PhysicalReadingSessionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme

    LifecycleStartEffect(viewModel) {
        onEvent(PhysicalReadingSessionEvent.Foreground)
        onStopOrDispose { onEvent(PhysicalReadingSessionEvent.Background) }
    }

    if (state.clock.isRunning) {
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
    }
    ObserveAsEvents(viewModel.effects) { effect ->
        when (effect) {
            UiEffect.NavigateBack -> onNavigateBack()
            else -> Unit
        }
    }
    BackHandler { onEvent(PhysicalReadingSessionEvent.Back) }

    Scaffold(
        containerColor = colors.background,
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { padding ->
        val book = state.book
        if (book != null) {
            SessionContent(book, state, onEvent, Modifier.padding(padding))
            when (state.dialog) {
                SessionDialog.EXIT -> ExitSessionSheet(onEvent)
                SessionDialog.FINISH -> FinishSessionSheet(state, book, onEvent)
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

@Composable
private fun SessionContent(
    book: Book,
    state: PhysicalReadingSessionUiState,
    onEvent: (PhysicalReadingSessionEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val clock = state.clock
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (wideWindow() && maxWidth >= 600.dp) {
            val stackActions = LocalDensity.current.fontScale > 1.15f || maxWidth < 760.dp
            val clockWidth = (maxHeight - 24.dp).coerceIn(200.dp, 244.dp)
            Row(
                Modifier.widthIn(max = 920.dp).fillMaxSize().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.weight(0.42f).verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    SessionClock(clock, Modifier.widthIn(max = clockWidth))
                }
                Column(
                    Modifier.weight(0.58f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SessionBookCard(book)
                    SessionActions(clock, onEvent, stacked = stackActions)
                    if (!state.notificationsEnabled) NotificationPermissionButton(onEvent)
                }
            }
            return@BoxWithConstraints
        }
        val height = maxHeight
        val stackActions = maxWidth < 400.dp || LocalDensity.current.fontScale > 1.15f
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
            SessionClock(clock, Modifier.padding(vertical = 20.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SessionActions(clock, onEvent, stacked = stackActions)
                if (!state.notificationsEnabled) NotificationPermissionButton(onEvent)
            }
        }
    }
}

@Composable
private fun NotificationPermissionButton(onEvent: (PhysicalReadingSessionEvent) -> Unit) {
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onEvent(PhysicalReadingSessionEvent.Foreground)
    }
    TextButton(onClick = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !requested &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requested = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            })
        }
    }) {
        Text(stringResource(R.string.session_notification_permission), color = accentOnSurface())
    }
}

@Composable
private fun SessionActions(
    clock: PhysicalReadingClock,
    onEvent: (PhysicalReadingSessionEvent) -> Unit,
    stacked: Boolean
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = if (stacked) 1 else 2,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = { onEvent(PhysicalReadingSessionEvent.TogglePause) },
            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(if (clock.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (clock.isRunning) R.string.session_pause else R.string.session_resume))
        }
        OutlinedButton(
            onClick = { onEvent(PhysicalReadingSessionEvent.Finish) },
            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Default.Check, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.session_finish))
        }
    }
}

internal fun formatSessionTime(elapsedMillis: Long): String {
    val seconds = elapsedMillis / 1000
    return listOf(seconds / 3600, seconds / 60 % 60, seconds % 60)
        .joinToString(":") { it.toString().padStart(2, '0') }
}

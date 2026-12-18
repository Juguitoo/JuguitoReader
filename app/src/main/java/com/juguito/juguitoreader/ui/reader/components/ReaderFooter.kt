package com.juguito.juguitoreader.ui.reader.components

import android.content.Context
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.FooterItem
import com.juguito.juguitoreader.ui.physicalsession.formatSessionTime
import com.juguito.juguitoreader.ui.reader.ReaderUiState
import kotlinx.coroutines.delay
import java.util.Date

@Composable
internal fun ReaderFooter(
    state: ReaderUiState.Success,
    sessionDuration: () -> Long,
    items: List<FooterItem> = state.layout.footer,
    preview: Boolean = false
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val visible = preview || !state.isControlsVisible
    val running = FooterItem.SESSION in items
    val clock = FooterItem.CLOCK in items
    val battery = FooterItem.BATTERY in items
    val duration by rememberUpdatedState(sessionDuration)
    var elapsed by remember { mutableLongStateOf(duration()) }
    var time by remember { mutableStateOf(Date()) }
    var charge by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(lifecycle, visible, clock, battery, running) {
        if (!visible || !(clock || battery || running)) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var nextMinute = 0L
            while (true) {
                val now = System.currentTimeMillis()
                if (running) elapsed = duration()
                if (now >= nextMinute || nextMinute - now > 60000) {
                    if (clock) time = Date(now)
                    if (battery) charge = batteryPercent(context)
                    nextMinute = now - now % 60000 + 60000
                }
                delay(if (running) 1000L else nextMinute - now)
            }
        }
    }

    // Reserve the same space while controls are open so toggling them never reflows the chapter.
    val visibility = if (visible) Modifier else Modifier.alpha(0f).clearAndSetSemantics {}
    val color = Color(state.theme.textColor.toColorInt()).copy(alpha = 0.72f)
    val missing = stringResource(R.string.reader_footer_unavailable)
    CompositionLocalProvider(LocalContentColor provides color) {
        FlowRow(
            Modifier.fillMaxWidth().then(visibility).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = if (items.size == 2) Arrangement.SpaceBetween else Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items.forEach { item ->
                val label = when (item) {
                    FooterItem.CHAPTER -> "${state.currentChapterIndex + 1} / ${state.epubContent.spine.size}"
                    FooterItem.REMAINING -> state.timeRemaining?.let {
                        val minutes = if (it == 0) stringResource(R.string.less_than_one_min)
                            else stringResource(R.string.minutes_remaining, it)
                        stringResource(R.string.time_remaining_label, minutes)
                    } ?: missing
                    FooterItem.PROGRESS -> state.readingProgress.percentage?.let { stringResource(R.string.reader_percentage, it) } ?: missing
                    FooterItem.CLOCK -> DateFormat.getTimeFormat(context).format(time)
                    FooterItem.BATTERY -> charge?.let { stringResource(R.string.reader_percentage, it) } ?: missing
                    FooterItem.SESSION -> formatSessionTime(elapsed)
                }
                Row(Modifier.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (item == FooterItem.BATTERY) Icon(Icons.Default.BatteryFull, stringResource(item.label), Modifier.size(14.dp))
                    if (item == FooterItem.SESSION) Icon(Icons.Default.Timer, stringResource(item.label), Modifier.size(14.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun batteryPercent(context: Context): Int? =
    context.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        ?.takeIf { it in 0..100 }

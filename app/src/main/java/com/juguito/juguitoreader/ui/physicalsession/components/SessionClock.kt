package com.juguito.juguitoreader.ui.physicalsession.components

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.physicalsession.PhysicalReadingClock
import com.juguito.juguitoreader.ui.physicalsession.formatSessionTime
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SessionClock(clock: PhysicalReadingClock, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        visible = true
        onPauseOrDispose { visible = false }
    }
    val elapsed by produceState(clock.elapsedAt(SystemClock.elapsedRealtime()), clock, visible) {
        do {
            value = clock.elapsedAt(SystemClock.elapsedRealtime())
            if (visible && clock.isRunning) delay((1000 - value % 1000).milliseconds)
        } while (visible && clock.isRunning)
    }
    val colors = MaterialTheme.colorScheme
    val enlarged = LocalDensity.current.fontScale > 1.25f
    BoxWithConstraints(
        modifier.widthIn(max = 280.dp).fillMaxWidth(if (enlarged) 1f else 0.76f),
        contentAlignment = Alignment.Center
    ) {
        val timerStyle = if (enlarged || maxWidth < 220.dp) MaterialTheme.typography.headlineMedium
        else MaterialTheme.typography.displaySmall
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .border(
                    3.dp,
                    if (clock.isRunning) colors.primary else colors.outlineVariant,
                    CircleShape
                )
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
                Box(
                    Modifier.size(7.dp).background(
                        if (clock.isRunning) colors.primary else colors.outline,
                        CircleShape
                    )
                )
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

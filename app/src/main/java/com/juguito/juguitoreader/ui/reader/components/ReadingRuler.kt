package com.juguito.juguitoreader.ui.reader.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import kotlin.math.roundToInt

@Composable
internal fun ReadingRuler(position: Float, zoom: Int, onMove: (Float) -> Unit, onTap: () -> Unit) {
    // Match the WebView's body line box. Only the band receives touches, never the whole page.
    val line = (EPUB_BODY_SIZE * EPUB_LINE_HEIGHT * zoom / 100f).dp
    val accent = MaterialTheme.colorScheme.primary
    val label = stringResource(R.string.reader_ruler)
    var fraction by remember(position) { mutableFloatStateOf(position) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val travel = with(LocalDensity.current) { (constraints.maxHeight - line.roundToPx()).coerceAtLeast(1) }
        val drag = rememberDraggableState { delta ->
            fraction = (fraction + delta / travel).coerceIn(0f, 1f)
        }
        Canvas(
            Modifier.fillMaxWidth().height(line)
                .offset { IntOffset(0, (travel * fraction).roundToInt()) }
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    setProgress { value ->
                        onMove(value.coerceIn(0f, 1f))
                        true
                    }
                }
                .draggable(drag, Orientation.Vertical, onDragStopped = { onMove(fraction) })
                .clickable(onClick = onTap)
        ) {
            drawRect(accent.copy(alpha = 0.18f))
            val stroke = 1.dp.toPx()
            for (y in listOf(stroke / 2, size.height - stroke / 2)) {
                drawLine(accent.copy(alpha = 0.75f), Offset(0f, y), Offset(size.width, y), stroke)
            }
            for (x in listOf(9.dp.toPx(), size.width - 9.dp.toPx())) {
                for (i in -1..1) drawCircle(accent, 1.3.dp.toPx(), Offset(x, center.y + i * 4.dp.toPx()))
            }
        }
    }
}

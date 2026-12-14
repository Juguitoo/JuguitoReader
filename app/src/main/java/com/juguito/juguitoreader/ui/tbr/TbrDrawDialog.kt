package com.juguito.juguitoreader.ui.tbr

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import kotlin.math.abs

@Composable
internal fun TbrDrawDialog(entries: List<TbrEntry>, draw: TbrDraw, onEvent: (TbrEvent) -> Unit) {
    val dismiss = { onEvent(TbrEvent.Dismiss) }
    val single = entries.size == 1
    var revealed by rememberSaveable(draw.round) { mutableStateOf(single) }
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(48.dp))
                    Text(stringResource(if (revealed) R.string.tbr_winner else R.string.tbr_drawing),
                        Modifier.weight(1f), textAlign = TextAlign.Center, fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = dismiss) {
                        Icon(Icons.Default.Close, stringResource(R.string.close))
                    }
                }
                key(draw.round) {
                    CoverReel(entries, draw.winner, revealed) { revealed = true }
                }
                if (revealed) {
                    Column(Modifier.padding(horizontal = 20.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(draw.winner.title, fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        if (draw.winner.author.isNotBlank()) {
                            Text(draw.winner.author, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { if (single) dismiss() else onEvent(TbrEvent.Draw) }) {
                        Text(stringResource(if (single) R.string.done else R.string.tbr_redraw))
                    }
                    TextButton(onClick = { onEvent(TbrEvent.OpenDraw) }) {
                        Text(stringResource(R.string.tbr_adjust))
                    }
                } else {
                    TextButton(onClick = { revealed = true }) { Text(stringResource(R.string.tbr_reveal)) }
                }
            }
        }
    }
}

@Composable
private fun CoverReel(entries: List<TbrEntry>, winner: TbrEntry, revealed: Boolean, onFinished: () -> Unit) {
    val winnerIndex = remember(entries, winner) { entries.indexOf(winner) }
    val remaining = remember { Animatable(12f) }
    LaunchedEffect(revealed) {
        if (!revealed) {
            remaining.animateTo(0f, tween(2400, easing = CubicBezierEasing(0.18f, 0.6f, 0.24f, 1f)))
            onFinished()
        }
    }
    // Only keep the visible covers and their immediate neighbours in composition.
    val center by remember { derivedStateOf { remaining.value.toInt() } }
    BoxWithConstraints(Modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
        val width = (maxWidth * 0.54f).coerceAtMost(180.dp)
        Spacer(Modifier.height(width * 1.5f + 36.dp))
        val slots = if (revealed) 0..0 else center - 2..center + 2
        for (slot in slots) {
            key(slot) {
                val entry = entries[(winnerIndex - slot).mod(entries.size)]
                TbrCover(entry, Modifier.width(width).graphicsLayer {
                    val left = if (revealed) 0f else remaining.value
                    val distance = left - slot
                    val focus = (1f - abs(distance)).coerceIn(0f, 1f)
                    val finish = (1f - left).coerceIn(0f, 1f)
                    translationX = distance * size.width * 0.91f
                    scaleX = 0.68f + focus * (0.18f + 0.14f * finish)
                    scaleY = scaleX
                    rotationY = -distance.coerceIn(-1f, 1f) * 22f
                    alpha = if (slot == 0) 1f else (0.45f + focus * 0.55f) * (1f - finish)
                }, large = true)
            }
        }
    }
}

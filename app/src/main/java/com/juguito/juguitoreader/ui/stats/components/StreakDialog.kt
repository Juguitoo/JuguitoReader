package com.juguito.juguitoreader.ui.stats.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.usecase.stats.StreakGrowth
import com.juguito.juguitoreader.ui.theme.JuguitoPrimary
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun StreakDialog(growth: StreakGrowth, onDismiss: () -> Unit) {
    val progress = remember(growth) { Animatable(0f) }
    val record = growth.previousBest > 0 && growth.days >= growth.previousBest
    val title = when {
        record && growth.days == growth.previousBest -> R.string.streak_tied
        record -> R.string.streak_record
        growth.days == 1 -> R.string.streak_started
        else -> R.string.streak_growing
    }
    Dialog(onDismissRequest = onDismiss) {
        LaunchedEffect(growth) {
            progress.animateTo(1f, tween(1450, easing = LinearEasing))
        }
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.widthIn(max = 400.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StreakFlame(record) { progress.value }
                Text(stringResource(title), style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center, fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold)
                Text(
                    pluralStringResource(R.plurals.streak_days, growth.days, growth.days),
                    modifier = Modifier.graphicsLayer {
                        val t = ((progress.value - 0.12f) * 3f).coerceIn(0f, 1f)
                        scaleX = 0.85f + 0.15f * t + 0.12f * sin(PI * t).toFloat()
                        scaleY = scaleX
                    },
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                StreakWeek(growth) { progress.value }
                val remaining = growth.previousBest - growth.days
                val today = growth.end == LocalDate.now()
                val detail = when {
                    remaining > 0 -> pluralStringResource(R.plurals.stats_streak_to_record, remaining, remaining)
                    record && today -> stringResource(R.string.streak_tomorrow_record)
                    record -> stringResource(R.string.streak_today_record)
                    today -> stringResource(R.string.streak_next)
                    else -> stringResource(R.string.streak_today)
                }
                Text(detail, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(contentColor = accentContent())) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

@Composable
private fun accentContent() = with(MaterialTheme.colorScheme) {
    if (primary == JuguitoPrimary) Color.White else onPrimary
}

@Composable
private fun StreakWeek(growth: StreakGrowth, progress: () -> Float) {
    val locale = LocalLocale.current.platformLocale
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(7) { index ->
            val day = growth.end.minusDays(6L - index)
            val active = day in growth.recentDays
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.widthIn(max = 34.dp).fillMaxWidth().aspectRatio(1f).graphicsLayer {
                    val t = ((progress() - 0.25f - index * 0.07f) * 5).coerceIn(0f, 1f)
                    if (active) {
                        scaleX = 0.7f + t * 0.3f + 0.23f * sin(PI * t).toFloat()
                        scaleY = scaleX
                    }
                }.background(if (active) colors.primary else colors.surfaceContainerHigh, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, color = if (active) accentContent() else colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun StreakFlame(record: Boolean, progress: () -> Float) {
    val flame = remember {
        Path().apply {
            moveTo(0f, 44f)
            cubicTo(-30f, 44f, -44f, 15f, -24f, -12f)
            quadraticTo(-25f, 1f, -15f, 6f)
            cubicTo(-21f, -14f, 3f, -23f, -2f, -48f)
            cubicTo(19f, -36f, 20f, -17f, 16f, -6f)
            quadraticTo(24f, -10f, 25f, -18f)
            cubicTo(46f, 19f, 25f, 44f, 0f, 44f)
            close()
        }
    }
    val fire = remember { Brush.verticalGradient(listOf(Color(0xFFFFB126), Color(0xFFFF522A)), -38f, 38f) }
    val gold = Color(0xFFFFB32C)
    val coral = Color(0xFFFF7644)
    val sparks = if (record) 18 else 10
    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
        val t = progress()
        val rise = (t * 3).coerceAtMost(1f)
        val pop = rise + 0.32f * sin(PI * rise).toFloat()
        val burst = ((t - 0.18f) / 0.82f).coerceIn(0f, 1f)
        drawCircle(if (record) gold.copy(alpha = 0.17f) else coral.copy(alpha = 0.1f), 53.dp.toPx() * rise)
        repeat(sparks) { i ->
            val angle = 2 * PI * i / sparks + 0.2
            val radius = (28f + (1f - (1f - burst) * (1f - burst)) * (31 + i % 4 * 5)).dp.toPx()
            val point = center + Offset(cos(angle).toFloat() * radius * 1.42f, sin(angle).toFloat() * radius * 0.8f)
            val color = if (i % 2 == 0) coral else gold
            val length = (3 + i % 4).dp.toPx() * sin(PI * burst).toFloat()
            rotate(160 * burst + i * 30f, point) {
                drawLine(color, point - Offset(0f, length), point + Offset(0f, length), length * 0.56f)
                drawLine(color, point - Offset(length, 0f), point + Offset(length, 0f), length * 0.56f)
            }
        }
        if (pop > 0f) translate(center.x, center.y + (1f - rise) * 18.dp.toPx()) {
            scale(0.94.dp.toPx() * pop, Offset.Zero) {
                drawPath(flame, fire)
                translate(0f, 20f) {
                    scale(0.48f, Offset.Zero) { drawPath(flame, Color(0xFFFFEA87)) }
                }
            }
        }
    }
}

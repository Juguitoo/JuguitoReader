package com.juguito.juguitoreader.ui.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.ReadingStats
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
internal fun StatsMetricGrid(stats: ReadingStats) {
    val trend = readingTimeTrend(stats.readingTimeComparison)
    val pagesPerHour = pagesPerHour(stats.readingAverageVelocity)
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.primaryContainer.copy(alpha = 0.6f))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(
                    Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(44.dp)
                )
                Column {
                    Text(stringResource(R.string.stats_streak), style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = pluralStringResource(R.plurals.streak_days, stats.readingStreak, stats.readingStreak),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.MilitaryTech, null, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.stats_record, stats.bestReadingStreak) +
                        " " + pluralStringResource(R.plurals.stats_day_unit, stats.bestReadingStreak),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        MetricLine(
            label = stringResource(R.string.stats_time_read),
            value = formatReadingMinutes(stats.readingTimeComparison.currentMinutes),
            caption = trend?.label,
            icon = Icons.Default.Schedule,
            captionIcon = trend?.let { trendIcon(it.trend) }
        )
        MetricLine(
            label = stringResource(R.string.stats_finished),
            value = stats.finishedInPeriod.size.toString() + " " +
                pluralStringResource(R.plurals.stats_book_unit, stats.finishedInPeriod.size),
            caption = stringResource(R.string.stats_finished_total, stats.totalFinished),
            icon = Icons.AutoMirrored.Filled.MenuBook
        )
        MetricLine(
            label = stringResource(R.string.stats_speed),
            value = stats.readingAverageVelocity.toString() + " " + stringResource(R.string.stats_wpm),
            caption = if (pagesPerHour > 0) stringResource(R.string.stats_pages_per_hour, pagesPerHour) else null,
            icon = Icons.Default.Speed
        )
    }
}

@Composable
private fun MetricLine(
    label: String,
    value: String,
    caption: String?,
    icon: ImageVector,
    captionIcon: ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(end = 10.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LoraFontFamily
                )
            }
            if (caption != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (captionIcon != null) Icon(captionIcon, null, modifier = Modifier.size(16.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun trendIcon(trend: ReadingTimeTrend): ImageVector {
    return when (trend) {
        ReadingTimeTrend.Up -> Icons.AutoMirrored.Filled.TrendingUp
        ReadingTimeTrend.Down -> Icons.AutoMirrored.Filled.TrendingDown
        ReadingTimeTrend.Flat -> Icons.AutoMirrored.Filled.TrendingFlat
    }
}

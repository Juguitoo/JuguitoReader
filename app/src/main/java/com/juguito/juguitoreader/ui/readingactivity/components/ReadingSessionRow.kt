package com.juguito.juguitoreader.ui.readingactivity.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.DailyReading
import kotlin.math.ceil

@Composable
internal fun ReadingSessionRow(
    session: DailyReading,
    isEditing: Boolean,
    showDigitalMetrics: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (isEditing) 0.dp else 12.dp)
                .padding(vertical = if (isEditing) 0.dp else 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = session.date,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SessionMetrics(session, showDigitalMetrics)
                if (isEditing) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit_session_cd, session.date)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_daily_reading_cd, session.date),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionMetrics(session: DailyReading, showDigitalMetrics: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = readingDurationLabel(session.timeSpentMillis),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        val hasDigitalMetrics = showDigitalMetrics &&
            (session.readingSpeed > 0 || session.reachedPercentage > 0f)
        if (hasDigitalMetrics) {
            Text(
                text = stringResource(R.string.reading_speed, session.readingSpeed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${session.reachedPercentage}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun readingDurationLabel(timeSpentMillis: Long): String {
    val minutes = ceil(timeSpentMillis / 60_000.0).toInt()
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return when {
        hours == 0 -> stringResource(R.string.session_duration_minutes, minutes)
        remainingMinutes == 0 -> stringResource(R.string.session_duration_hours, hours)
        else -> stringResource(R.string.session_duration_hours_minutes, hours, remainingMinutes)
    }
}

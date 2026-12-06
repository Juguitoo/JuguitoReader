package com.juguito.juguitoreader.ui.readingactivity.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.ui.common.components.JuguitoDialog
import java.time.LocalDate

@Composable
fun ReadingSessionFormDialog(
    session: DailyReading?,
    onDismiss: () -> Unit,
    onSave: (date: String, totalMillis: Long) -> Unit
) {
    val sessionDate = session?.date
    val sessionMillis = session?.timeSpentMillis
    val initialDuration = sessionMillis ?: 0L
    val initialMinutes = initialDuration / MILLIS_PER_MINUTE +
        if (initialDuration % MILLIS_PER_MINUTE == 0L) 0 else 1
    var date by rememberSaveable(sessionDate) {
        mutableStateOf(sessionDate ?: LocalDate.now().toString())
    }
    var hours by rememberSaveable(sessionDate, sessionMillis) {
        mutableIntStateOf(if (session == null) 0 else (initialMinutes / 60).coerceIn(0, 99).toInt())
    }
    var minutes by rememberSaveable(sessionDate, sessionMillis) {
        mutableIntStateOf(if (session == null) 0 else (initialMinutes % 60).toInt())
    }
    var durationChanged by rememberSaveable(sessionDate, sessionMillis) { mutableStateOf(false) }
    val enteredMillis = hours * MILLIS_PER_HOUR + minutes * MILLIS_PER_MINUTE
    val totalMillis = if (session != null && !durationChanged) session.timeSpentMillis else enteredMillis
    val isValid = hours in 0..99 && minutes in 0..59 && totalMillis > 0L

    JuguitoDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (session == null) R.string.add_session else R.string.edit_session),
        message = "",
        confirmButtonText = stringResource(R.string.save),
        dismissButtonText = stringResource(R.string.cancel),
        confirmEnabled = isValid,
        onConfirm = {
            onSave(date, totalMillis)
            onDismiss()
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (session == null) {
                    ReadingSessionDateField(date = date, onDateChange = { date = it })
                    Text(
                        text = stringResource(R.string.manual_session_add_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.session_date_value, date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = stringResource(R.string.session_duration_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DurationWheel(
                        value = hours,
                        range = 0..99,
                        label = stringResource(R.string.session_hours),
                        modifier = Modifier.weight(1f),
                        onValueChange = {
                            hours = it
                            durationChanged = true
                        }
                    )
                    DurationWheel(
                        value = minutes,
                        range = 0..59,
                        label = stringResource(R.string.session_minutes),
                        modifier = Modifier.weight(1f),
                        onValueChange = {
                            minutes = it
                            durationChanged = true
                        }
                    )
                }

                Text(
                    text = stringResource(R.string.session_duration_input_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

private const val MILLIS_PER_MINUTE = 60_000L
private const val MILLIS_PER_HOUR = 60 * MILLIS_PER_MINUTE

package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun JournalDateRange(
    startMillis: Long?,
    endMillis: Long?,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val emptyDate = stringResource(R.string.em_dash)
    val startText = formatJournalDate(startMillis) ?: emptyDate
    val endText = formatJournalDate(endMillis) ?: emptyDate
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DateSegment(
            label = stringResource(R.string.start_date_label),
            text = startText,
            onClick = onStartClick,
            modifier = Modifier.weight(1f).widthIn(min = 144.dp)
        )
        DateSegment(
            label = stringResource(R.string.end_date_label),
            text = endText,
            onClick = onEndClick,
            modifier = Modifier.weight(1f).widthIn(min = 144.dp)
        )
    }
}

@Composable
private fun DateSegment(
    label: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

internal fun formatJournalDate(millis: Long?): String? {
    if (millis == null) return null
    val format = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(millis))
}

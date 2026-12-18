package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.book.detail.BookDetailEvent
import com.juguito.juguitoreader.ui.book.detail.BookDetailUiState
import com.juguito.juguitoreader.ui.library.components.LibraryCover
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
fun BookHero(
    state: BookDetailUiState.Success,
    onEvent: (BookDetailEvent) -> Unit,
    onReadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = state.bookDraft
    val progress = state.readingProgress?.percentage
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 300.dp || (LocalDensity.current.fontScale > 1.3f && maxWidth < 480.dp)
            val cover: @Composable () -> Unit = {
                LibraryCover(state.book, Modifier.width(if (stacked) 100.dp else 112.dp), showFavourite = false)
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    cover()
                    BookIdentity(state)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    cover()
                    BookIdentity(state)
                }
            }
        }

        if (draft.isPhysical) {
            PhysicalProgress(state, onEvent)
        } else if (progress != null) {
            val chapter = state.readingProgress.currentValue
            ProgressSummary(
                label = if (chapter != null) stringResource(R.string.epub_chapter_title, chapter + 1)
                    else stringResource(R.string.reading_progress),
                percentage = progress
            )
        }

        if (draft.isPhysical || !draft.localFilePath.isNullOrBlank()) {
            Button(
                onClick = onReadClick,
                modifier = Modifier.fillMaxWidth().heightIn(min = if (draft.isPhysical) 40.dp else 50.dp),
                contentPadding = if (draft.isPhysical) PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    else ButtonDefaults.ContentPadding,
                shape = RoundedCornerShape(if (draft.isPhysical) 12.dp else 16.dp)
            ) {
                Icon(
                    if (draft.isPhysical) Icons.Default.Timer else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(if (draft.isPhysical) 20.dp else 24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        when {
                            draft.isPhysical -> R.string.session_start
                            (progress ?: 0) > 0 -> R.string.continue_reading
                            else -> R.string.read_book
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BookIdentity(state: BookDetailUiState.Success) {
    val draft = state.bookDraft
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                if (draft.isPhysical) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.Devices,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(if (draft.isPhysical) R.string.physical_format else R.string.digital_format),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = draft.title,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.Bold
        )
        if (draft.author.isNotBlank()) {
            Text(draft.author, style = MaterialTheme.typography.bodyLarge)
        }
        if (draft.series.isNotBlank()) {
            Text(
                text = if (draft.seriesOrder.isBlank()) draft.series
                    else stringResource(R.string.saga_volume, draft.series, draft.seriesOrder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ProgressSummary(label: String, percentage: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (percentage != null) {
                Text(
                    stringResource(R.string.progress_percent, percentage),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        if (percentage != null) {
            LinearProgressIndicator(
                progress = { percentage / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                drawStopIndicator = {}
            )
        }
    }
}

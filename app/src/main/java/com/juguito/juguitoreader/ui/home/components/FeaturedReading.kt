package com.juguito.juguitoreader.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book

@Composable
fun FeaturedReading(
    book: Book,
    onOpen: () -> Unit,
    onStartTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canRead = !book.isPhysical && !book.localFilePath.isNullOrBlank()
    val progress = book.readingProgress
    val percentage = progress?.percentage ?: 0
    val physicalProgress = progress?.takeIf {
        book.isPhysical && it.progressUnit != ProgressUnit.DIGITAL && it.percentage != null
    }
    val current = progress?.currentValue
    val total = progress?.totalValue
    val progressLabel = if (physicalProgress != null && current != null && total != null) {
        stringResource(
            if (physicalProgress.progressUnit == ProgressUnit.PAGES) R.string.session_page_of
            else R.string.session_chapter_of,
            current,
            total
        )
    } else if (canRead && current != null) {
        stringResource(R.string.epub_chapter_title, current + 1)
    } else {
        null
    }
    val actionLabel = stringResource(
        when {
            !canRead -> R.string.details
            percentage > 0 -> R.string.continue_reading
            else -> R.string.read_book
        }
    )
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = book.title,
            style = homeSerif(26.sp, lineHeight = 32.sp),
            textAlign = TextAlign.Center,
            color = colors.onSurface
        )
        if (book.author.isNotBlank()) {
            Text(
                text = book.author,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = colors.onSurfaceVariant
            )
        }
        if (canRead || physicalProgress != null) {
            FeaturedReadingProgress(percentage, progressLabel)
        }
        Button(
            onClick = if (book.isPhysical) onStartTimer else onOpen,
            modifier = Modifier.padding(top = 18.dp).fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (book.isPhysical) Icons.Default.Timer else Icons.Filled.PlayArrow,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (book.isPhysical) stringResource(R.string.session_start) else actionLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FeaturedReadingProgress(percentage: Int, progressLabel: String?) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (progressLabel != null) {
            Text(
                text = progressLabel,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text(
            text = stringResource(R.string.progress_percent, percentage),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
    LinearProgressIndicator(
        progress = { percentage / 100f },
        modifier = Modifier.padding(top = 6.dp).fillMaxWidth().height(6.dp),
        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        drawStopIndicator = {}
    )
}

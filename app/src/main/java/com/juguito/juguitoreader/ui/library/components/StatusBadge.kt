package com.juguito.juguitoreader.ui.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.common.toUiText

@Composable
internal fun statusAccent(status: BookStatus): Color {
    val colors = MaterialTheme.colorScheme
    return when (status) {
        BookStatus.PENDING -> colors.outline
        BookStatus.READING -> colors.primary
        BookStatus.FINISHED -> Color(0xFF459465)
        BookStatus.DROPPED -> colors.error
    }
}

@Composable
internal fun StatusBadge(book: Book) {
    val colors = MaterialTheme.colorScheme
    val accent = statusAccent(book.status)
    val status = book.status.toUiText().asString()
    val percentage = book.readingProgress?.percentage ?: if (book.isPhysical) null else 0
    val label = if (book.status == BookStatus.READING && percentage != null) {
        status + " · " + stringResource(R.string.progress_percent, percentage)
    } else status
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(accent, CircleShape))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (book.isPhysical) {
            Text(
                text = stringResource(R.string.physical_badge),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

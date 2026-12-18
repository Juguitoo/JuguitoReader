package com.juguito.juguitoreader.ui.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.model.Book

@Composable
fun BookLibraryGridItem(
    book: Book,
    onClick: () -> Unit,
    onDetails: () -> Unit,
    onStatusChange: (BookStatus) -> Unit,
    onDelete: () -> Unit,
    centerContent: Boolean = false,
) {
    var showMenu by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = { showMenu = true },
            onLongClickLabel = stringResource(R.string.options),
            role = Role.Button
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = if (centerContent) Alignment.CenterHorizontally else Alignment.Start
    ) {
        val cover = if (centerContent) Modifier.widthIn(max = 152.dp) else Modifier
        LibraryCover(book, cover.fillMaxWidth())
        Text(
            text = book.title,
            textAlign = if (centerContent) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.padding(top = 5.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (book.author.isNotBlank()) {
            Text(
                text = book.author,
                textAlign = if (centerContent) TextAlign.Center else TextAlign.Start,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusBadge(book)
    }
    if (showMenu) {
        BookLibraryActionsSheet(
            book = book,
            onDismiss = { showMenu = false },
            onDetails = onDetails,
            onStatusChange = onStatusChange,
            onDelete = onDelete
        )
    }
}

package com.juguito.juguitoreader.ui.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.common.components.BookActionIcon
import com.juguito.juguitoreader.ui.common.components.BookActionsPopup

@Composable
fun BookHomeActionsMenu(
    expanded: Boolean,
    book: Book,
    onDismiss: () -> Unit,
    onRead: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    showReadAction: Boolean = true
) {
    if (!expanded) return

    val canRead = showReadAction && !book.isPhysical && !book.localFilePath.isNullOrBlank()
    BookActionsPopup(onDismiss) {
        if (canRead) {
            BookActionIcon(Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.read_book),
                MaterialTheme.colorScheme.onPrimaryContainer) {
                onDismiss()
                onRead()
            }
        }
        BookActionIcon(Icons.Default.Info, stringResource(R.string.details)) {
            onDismiss()
            onDetails()
        }
        BookActionIcon(Icons.Default.Delete, stringResource(R.string.delete), MaterialTheme.colorScheme.error) {
            onDismiss()
            onDelete()
        }
    }
}

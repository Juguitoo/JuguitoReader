package com.juguito.juguitoreader.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.library.LibraryEvent

@Composable
fun LibraryMenu(
    expanded: Boolean,
    isImporting: Boolean,
    layoutMode: Int,
    onDismiss: () -> Unit,
    onNavigateToContentManager: () -> Unit,
    onImport: () -> Unit,
    onEvent: (LibraryEvent) -> Unit
) {
    if (!expanded) return

    val density = LocalDensity.current
    val verticalOffsetPx = with(density) { 36.dp.roundToPx() }

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(x = 0, y = verticalOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp
        ) {
            Column (
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(vertical = 4.dp)
            ) {

                LibraryMenuItem(
                    icon = Icons.Default.UploadFile,
                    text = stringResource(R.string.import_book_title),
                    onClick = {
                        onDismiss()
                        onImport()
                    },
                    enabled = !isImporting,
                    tint = MaterialTheme.colorScheme.primary
                )

                LibraryMenuItem(
                    icon = Icons.Default.Dashboard,
                    text = stringResource(R.string.content_manager),
                    onClick = {
                        onDismiss()
                        onNavigateToContentManager()
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LibraryMenuItem(
                    icon = if (layoutMode == 0) Icons.Default.ViewAgenda else Icons.Default.GridView,
                    text = if (layoutMode == 0) stringResource(R.string.library_rows) else stringResource(R.string.library_grid),
                    onClick = {
                        when (layoutMode) {
                            0 -> onEvent(LibraryEvent.OnLayoutModeChanged(1))
                            1 -> onEvent(LibraryEvent.OnLayoutModeChanged(0))
                        }
                        onDismiss()
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LibraryMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                onClick = onClick
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

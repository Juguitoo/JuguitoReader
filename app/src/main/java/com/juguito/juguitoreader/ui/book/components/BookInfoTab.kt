package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.juguito.juguitoreader.ui.common.components.AdaptiveSections
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.theme.accentOnSurface
import com.juguito.juguitoreader.ui.book.detail.BookDetailEvent
import com.juguito.juguitoreader.ui.book.detail.BookDetailUiState
import com.juguito.juguitoreader.utils.FileUtils

@Composable
fun BookInfoTab(
    state: BookDetailUiState.Success,
    onEvent: (BookDetailEvent) -> Unit,
    onPickCover: () -> Unit,
    onPickFile: () -> Unit,
    onAddFolderClick: () -> Unit
) {
    val context = LocalContext.current
    val draft = state.bookDraft
    AdaptiveSections(
        inset = 24.dp,
        first = {
            BookTypeSelector(
                isPhysical = draft.isPhysical,
                onTypeSelected = { onEvent(BookDetailEvent.OnIsPhysicalChanged(it)) }
            )

            Text(
                text = stringResource(R.string.technical_sheet),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = draft.title,
                onValueChange = { onEvent(BookDetailEvent.OnTitleChanged(it)) },
                label = { Text(stringResource(R.string.title_label)) },
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = draft.author,
                onValueChange = { onEvent(BookDetailEvent.OnAuthorChanged(it)) },
                label = { Text(stringResource(R.string.author_label)) },
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = draft.publisher,
                onValueChange = { onEvent(BookDetailEvent.OnPublisherChanged(it)) },
                label = { Text(stringResource(R.string.publisher_label)) },
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            )
            BookSeriesFields(
                series = draft.series,
                seriesOrder = draft.seriesOrder,
                availableSeries = state.availableSeries,
                onSeriesChanged = { onEvent(BookDetailEvent.OnSeriesChanged(it)) },
                onSeriesOrderChanged = { onEvent(BookDetailEvent.OnSeriesOrderChanged(it)) }
            )
        },
        second = {
            Text(
                text = stringResource(R.string.organization),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentOnSurface()
            )
            GenreHybridSelector(
                availableGenres = state.availableGenres,
                selectedGenres = draft.genres,
                onGenresChanged = { onEvent(BookDetailEvent.OnGenresChanged(it)) }
            )

            FolderMultiSelector(
                availableFolders = state.availableFolders,
                selectedFolders = draft.folders,
                onFoldersChanged = { onEvent(BookDetailEvent.OnFoldersChanged(it)) },
                onAddFolderClick = { onAddFolderClick() }
            )

            Text(
                text = stringResource(R.string.files),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentOnSurface()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!draft.isPhysical) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onPickFile, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FileUpload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (draft.localFilePath == null) stringResource(R.string.select) else stringResource(R.string.change))
                            }
                            if (draft.localFilePath != null) {
                                IconButton(onClick = {
                                    onEvent(BookDetailEvent.OnLocalFilePathChanged(null))
                                }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.remove_file),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        val fileName = draft.localFilePath?.let {
                            FileUtils.getFileNameFromUri(context, it)
                        } ?: stringResource(R.string.no_file_selected)
                        Text(text = fileName, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(100.dp, 150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPickCover() },
                    contentAlignment = Alignment.Center
                ) {
                    if (draft.coverUrl != null) {
                        AsyncImage(
                            model = draft.coverUrl,
                            contentDescription = stringResource(R.string.book_cover),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Icon(Icons.Default.PhotoCamera, stringResource(R.string.change_cover), tint = Color.White)
                }
            }
        }
    )
}

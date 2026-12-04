package com.juguito.juguitoreader.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import androidx.compose.ui.platform.LocalLocale

@Composable
fun FeaturedReading(
    book: Book,
    onOpen: () -> Unit,
    onRead: () -> Unit,
    onStartTimer: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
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
    val coverShape = RectangleShape
    val coverBorder = Color.White.copy(alpha = 0.10f)

    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.active_reading_label)
                        .uppercase(LocalLocale.current.platformLocale),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(144.dp)
                        .shadow(elevation = 8.dp, shape = coverShape)
                        .clip(coverShape)
                        .border(width = 1.dp, color = coverBorder, shape = coverShape)
                        .combinedClickable(
                            onClick = onOpen,
                            onLongClick = { showMenu = true },
                            onClickLabel = actionLabel,
                            onLongClickLabel = stringResource(R.string.options),
                            role = Role.Button
                        )
                ) {
                    BookCover(
                        coverUrl = book.coverUrl,
                        modifier = Modifier.fillMaxSize(),
                        shape = coverShape
                    )
                    CoverSpineScrim(modifier = Modifier.matchParentSize())
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 154.dp)
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = book.title,
                                style = homeSerif(size = 18.sp, lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = book.author,
                                modifier = Modifier.padding(top = 2.dp),
                                style = homeSans(size = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.options),
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BookHomeActionsMenu(
                                expanded = showMenu,
                                book = book,
                                onDismiss = { showMenu = false },
                                onRead = onRead,
                                onDetails = onDetails,
                                onDelete = onDelete
                            )
                        }
                    }

                    if (canRead || book.isPhysical) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canRead || physicalProgress != null) {
                                FeaturedReadingProgress(percentage, progressLabel)
                            }
                            Button(
                                onClick = if (book.isPhysical) onStartTimer else onOpen,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (book.isPhysical) Icons.Default.Timer else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (book.isPhysical) stringResource(R.string.session_start) else actionLabel,
                                    style = homeSans(size = 14.sp, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            )
        }
    }
}

@Composable
private fun FeaturedReadingProgress(percentage: Int, progressLabel: String?) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (progressLabel != null) {
            Surface(
                modifier = Modifier.weight(1f, fill = false),
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, accent)
            ) {
                Text(
                    text = progressLabel,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = homeSans(size = 12.sp, fontWeight = FontWeight.Medium),
                    color = accent
                )
            }
        }
        Text(
            text = stringResource(R.string.progress_read, percentage),
            style = homeSans(size = 12.sp, fontWeight = FontWeight.Bold),
            color = accent
        )
    }

    LinearProgressIndicator(
        progress = { percentage / 100f },
        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
        color = accent,
        trackColor = accent.copy(alpha = 0.10f),
        drawStopIndicator = {}
    )
}

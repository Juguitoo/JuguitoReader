package com.juguito.juguitoreader.ui.registry

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.SortOption
import com.juguito.juguitoreader.ui.common.components.JuguitoDatePickerDialog
import com.juguito.juguitoreader.ui.library.components.LibraryCover
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
internal data class RegistryColumns(val width: Dp, val largeText: Boolean) {
    val stacked = width < 360.dp || (largeText && width < 600.dp)
    val book = if (stacked) width else (width * 0.45f).coerceAtMost(300.dp)
    private val viewport = if (stacked) width else width - book
    val status = if (largeText) 182.dp else 122.dp
    val rating = if (largeText) 124.dp else 88.dp
    val date = if (largeText) 208.dp else 138.dp
    val comment = viewport.coerceAtMost(360.dp)
}

// The header and every visible row use the same scroll position and column widths.
@Composable
internal fun RegistryLine(
    columns: RegistryColumns,
    scroll: ScrollState,
    header: Boolean = false,
    identity: @Composable () -> Unit,
    fields: @Composable RowScope.() -> Unit
) {
    val values: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier.horizontalScroll(scroll)
                .heightIn(min = if (header || columns.stacked) 48.dp else 96.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            content = fields
        )
    }
    if (columns.stacked) {
        Column {
            identity()
            values(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            identity()
            values(Modifier.weight(1f))
        }
    }
}

@Composable
fun EmptyRegistryState(width: Dp) {
    Column(
        modifier = Modifier
            .width(width)
            .padding(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.no_books_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TableHeaderItem(
    text: String,
    width: Dp,
    sortOption: SortOption? = null,
    currentSort: SortOption? = null,
    onSortClick: (SortOption) -> Unit = {}
) {
    val isSorting = when (sortOption) {
        SortOption.TITLE_ASC -> currentSort == SortOption.TITLE_ASC || currentSort == SortOption.TITLE_DESC
        SortOption.RATING_DESC -> currentSort == SortOption.RATING_DESC || currentSort == SortOption.RATING_ASC
        SortOption.STARTED_AT_DESC -> currentSort == SortOption.STARTED_AT_DESC || currentSort == SortOption.STARTED_AT_ASC
        else -> false
    }

    Box(
        modifier = Modifier
            .width(width)
            .heightIn(min = 48.dp)
            .then(if (sortOption != null) Modifier.clickable {
                val nextSort = when (sortOption) {
                    SortOption.TITLE_ASC -> when (currentSort) {
                        SortOption.TITLE_ASC -> SortOption.TITLE_DESC
                        SortOption.TITLE_DESC -> SortOption.STARTED_AT_DESC
                        else -> SortOption.TITLE_ASC
                    }

                    SortOption.RATING_DESC -> when (currentSort) {
                        SortOption.RATING_DESC -> SortOption.RATING_ASC
                        SortOption.RATING_ASC -> SortOption.STARTED_AT_DESC
                        else -> SortOption.RATING_DESC
                    }

                    SortOption.STARTED_AT_DESC -> when (currentSort) {
                        SortOption.STARTED_AT_DESC -> SortOption.STARTED_AT_ASC
                        else -> SortOption.STARTED_AT_DESC
                    }

                    else -> sortOption
                }
                onSortClick(nextSort)
            } else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isSorting) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (sortOption != null) {
                val icon = when (currentSort) {
                    SortOption.TITLE_ASC if sortOption == SortOption.TITLE_ASC -> Icons.Default.ArrowUpward
                    SortOption.TITLE_DESC if sortOption == SortOption.TITLE_ASC -> Icons.Default.ArrowDownward
                    SortOption.RATING_DESC if sortOption == SortOption.RATING_DESC -> Icons.Default.ArrowDownward
                    SortOption.RATING_ASC if sortOption == SortOption.RATING_DESC -> Icons.Default.ArrowUpward
                    SortOption.STARTED_AT_DESC if sortOption == SortOption.STARTED_AT_DESC -> Icons.Default.ArrowDownward
                    SortOption.STARTED_AT_ASC if sortOption == SortOption.STARTED_AT_DESC -> Icons.Default.ArrowUpward
                    else -> null
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun RegistryRow(
    columns: RegistryColumns,
    scroll: ScrollState,
    book: Book,
    onEvent: (RegistryEvent) -> Unit,
    onEditClick: () -> Unit,
    onFlushFocusedCommentChange: ((() -> Unit)?) -> Unit,
    independent: Boolean = false
) {
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var localComment by remember { mutableStateOf(book.comment ?: "") }
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    fun flushComment() {
        if (localComment != (book.comment ?: "")) {
            onEvent(RegistryEvent.OnCommentChanged(book.id, localComment))
        }
    }

    val flushCommentState = rememberUpdatedState { flushComment() }

    LaunchedEffect(book.comment) {
        if (!isFocused) {
            localComment = book.comment ?: ""
        }
    }

    DisposableEffect(book.id) {
        onDispose {
            flushCommentState.value()
        }
    }

    if (showStartDatePicker) {
        JuguitoDatePickerDialog(
            initialDate = book.startDate,
            onDateSelected = { onEvent(RegistryEvent.OnStartDateChanged(book.id, it)) },
            onDismiss = { showStartDatePicker = false },
            onClear = { onEvent(RegistryEvent.OnStartDateChanged(book.id, null)) }
        )
    }

    if (showEndDatePicker) {
        JuguitoDatePickerDialog(
            initialDate = book.endDate,
            onDateSelected = { onEvent(RegistryEvent.OnEndDateChanged(book.id, it)) },
            onDismiss = { showEndDatePicker = false },
            onClear = { onEvent(RegistryEvent.OnEndDateChanged(book.id, null)) }
        )
    }

    val comment: @Composable () -> Unit = {
        Box(modifier = Modifier
            .then(if (independent) {
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            } else Modifier.width(columns.comment).fillMaxHeight())
            .clickable { focusRequester.requestFocus() }
            .padding(12.dp), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = localComment,
                onValueChange = { localComment = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        val wasFocused = isFocused
                        isFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            onFlushFocusedCommentChange { flushCommentState.value() }
                        } else if (wasFocused) {
                            flushCommentState.value()
                            onFlushFocusedCommentChange(null)
                        }
                    }
                    .semantics { contentDescription = book.title },
                maxLines = 3,
                decorationBox = { innerTextField ->
                    if (localComment.isEmpty()) {
                        Text(
                            stringResource(R.string.write_comment_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
    if (independent) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onEditClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LibraryCover(book, Modifier.width(48.dp), showFavourite = false)
                Column(Modifier.weight(1f)) {
                    if (book.author.isNotBlank()) Text(book.author, style = MaterialTheme.typography.bodyMedium)
                    if (!book.series.isNullOrBlank()) {
                        Text(
                            book.series + (book.seriesOrder?.let { " #" + it.toString().removeSuffix(".0") } ?: ""),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            RegistryStatusPicker(book.status) { onEvent(RegistryEvent.OnStatusChanged(book.id, it)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.rating_col), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Box(Modifier.width(columns.rating)) {
                    RegistryRatingInput(book.rating) { onEvent(RegistryEvent.OnRatingChanged(book.id, it)) }
                }
            }
            RegistryDate(R.string.start_col, book.startDate) { showStartDatePicker = true }
            RegistryDate(R.string.end_col, book.endDate) { showEndDatePicker = true }
            Text(stringResource(R.string.comment_col), style = MaterialTheme.typography.labelLarge)
            comment()
        }
        return
    }
    RegistryLine(columns, scroll, identity = {
        Row(
            modifier = Modifier
                .width(columns.book)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClickLabel = stringResource(R.string.edit), onClick = onEditClick)
                .heightIn(min = if (columns.stacked) 64.dp else 96.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (columns.book >= 230.dp) {
                LibraryCover(book, Modifier.width(if (columns.largeText) 72.dp else 56.dp), showFavourite = false)
            }
            Column(Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (book.author.isNotBlank()) {
                    Text(book.author, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!book.series.isNullOrBlank()) {
                    Text(
                        text = book.series + (book.seriesOrder?.let { " #" + it.toString().removeSuffix(".0") } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }) {
        Box(modifier = Modifier
            .width(columns.status)
            .fillMaxHeight(), contentAlignment = Alignment.Center) {
            RegistryStatusPicker(book.status) { onEvent(RegistryEvent.OnStatusChanged(book.id, it)) }
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier
            .width(columns.rating)
            .fillMaxHeight(), contentAlignment = Alignment.Center) {
            RegistryRatingInput(book.rating) { onEvent(RegistryEvent.OnRatingChanged(book.id, it)) }
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .width(columns.date)
                .fillMaxHeight()
                .clickable { showStartDatePicker = true }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(formatDate(book.startDate), style = MaterialTheme.typography.bodyMedium)
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .width(columns.date)
                .fillMaxHeight()
                .clickable { showEndDatePicker = true }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatDate(book.endDate),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        comment()
    }
}

@Composable
private fun RegistryDate(label: Int, date: Long?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Text(formatDate(date), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun GhostRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = stringResource(R.string.add_new_book_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatDate(millis: Long?): String {
    if (millis == null) return "-"
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}

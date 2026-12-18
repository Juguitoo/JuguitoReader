package com.juguito.juguitoreader.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.juguito.juguitoreader.ui.common.components.wideWindow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun ActiveReadingsSection(
    books: List<Book>,
    onOpenBook: (Book) -> Unit,
    onReadBook: (Int) -> Unit,
    onBookDetails: (Int) -> Unit,
    onDeleteBook: (Book) -> Unit,
    onStartTimer: (Int) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) return

    val pager = rememberPagerState(pageCount = { books.size })
    val selected = pager.currentPage.coerceIn(books.indices)
    val book = books[selected]
    val scope = rememberCoroutineScope()
    var showMenu by remember(book.id) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    if (books.size == 1) R.string.active_reading_label else R.string.active_readings
                ),
                style = homeSerif(20.sp, lineHeight = 26.sp),
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            if (books.size > 1) {
                IconButton(onClick = onViewAll) {
                    Icon(Icons.AutoMirrored.Filled.List, stringResource(R.string.see_all))
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.options))
                }
                BookHomeActionsMenu(
                    expanded = showMenu,
                    book = book,
                    onDismiss = { showMenu = false },
                    onRead = { onReadBook(book.id) },
                    onDetails = { onBookDetails(book.id) },
                    onDelete = { onDeleteBook(book) }
                )
            }
        }
        val wide = wideWindow()
        val covers: @Composable () -> Unit = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val width = (maxWidth * 0.41f).coerceAtMost(if (wide) 118.dp else 192.dp)
                HorizontalPager(
                    state = pager,
                    key = { books[it].id },
                    contentPadding = PaddingValues(horizontal = (maxWidth - width) / 2, vertical = if (wide) 8.dp else 14.dp),
                    pageSpacing = 16.dp
                ) { page ->
                    val item = books[page]
                    val shape = RoundedCornerShape(8.dp)
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(2f / 3)
                            .graphicsLayer {
                                val distance = abs(pager.getOffsetDistanceInPages(page)).coerceAtMost(1f)
                                scaleX = 1f - 0.22f * distance
                                scaleY = scaleX
                                alpha = 1f - 0.45f * distance
                            }
                            .shadow(7.dp, shape)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = {
                                    if (page == selected) onOpenBook(item)
                                    else scope.launch { pager.animateScrollToPage(page) }
                                },
                                onLongClick = if (page == selected) ({ showMenu = true }) else null,
                                onLongClickLabel = stringResource(R.string.options)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.coverUrl.isNullOrBlank()) {
                            Box(
                                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = item.title,
                                    modifier = Modifier.size(44.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else {
                            BookCover(item.coverUrl, Modifier.fillMaxSize(), item.title, shape)
                        }
                        CoverSpineScrim(Modifier.matchParentSize())
                    }
                }
            }
            if (books.size > 1) {
                Row(
                    Modifier.padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (books.size <= 10) {
                        repeat(books.size) { index ->
                            val active = selected == index
                            Box(
                                Modifier.width(if (active) 18.dp else 6.dp).height(6.dp)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(50)
                                    )
                            )
                        }
                    } else {
                        Text("${selected + 1} / ${books.size}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        val details: @Composable () -> Unit = {
            FeaturedReading(
                book = book,
                onOpen = { onOpenBook(book) },
                onStartTimer = { onStartTimer(book.id) }
            )
        }
        if (wide) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(0.44f), horizontalAlignment = Alignment.CenterHorizontally) { covers() }
                Box(Modifier.weight(0.56f)) { details() }
            }
        } else {
            covers()
            details()
        }
    }
}

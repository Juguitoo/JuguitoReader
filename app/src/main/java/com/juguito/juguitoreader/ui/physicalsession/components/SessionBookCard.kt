package com.juguito.juguitoreader.ui.physicalsession.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.home.components.BookCover
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
fun SessionBookCard(book: Book) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ){
            BookCover(book.coverUrl, Modifier.size(width = 80.dp, height = 120.dp))
            Row(
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val progress = book.readingProgress
                    val current = progress?.currentValue
                    val total = progress?.totalValue
                    if (progress != null && progress.progressUnit != ProgressUnit.DIGITAL &&
                        current != null && total != null && total > 0
                    ) {
                        Text(
                            text = stringResource(
                                if (progress.progressUnit == ProgressUnit.PAGES) R.string.session_page_of
                                else R.string.session_chapter_of,
                                current, total
                            ),
                            modifier = Modifier.align(Alignment.End),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        book.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = LoraFontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (book.author.isNotBlank()) {
                        Text(
                            book.author,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
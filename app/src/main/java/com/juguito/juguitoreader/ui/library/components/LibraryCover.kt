package com.juguito.juguitoreader.ui.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
internal fun LibraryCover(book: Book, modifier: Modifier = Modifier, showFavourite: Boolean = true) {
    var failed by remember(book.coverUrl) { mutableStateOf(false) }
    Box(modifier.aspectRatio(0.7f).shadow(2.dp, RoundedCornerShape(6.dp))) {
        if (book.coverUrl.isNullOrBlank() || failed) {
            IllustratedCover(book)
        } else {
            AsyncImage(
                model = book.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = { failed = true }
            )
        }
        if (showFavourite && book.isFavourite) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = stringResource(R.string.favourite),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                    .padding(4.dp).size(16.dp)
            )
        }
    }
}

private data class Landscape(val sky: Color, val horizon: Color, val hills: Color)

private val landscapes = listOf(
    Landscape(Color(0xFF25485C), Color(0xFFFFCF93), Color(0xFF162E40)),
    Landscape(Color(0xFF883F38), Color(0xFFFFBA78), Color(0xFF572D39)),
    Landscape(Color(0xFF365852), Color(0xFFE1DCA0), Color(0xFF163C39)),
    Landscape(Color(0xFF503B68), Color(0xFFEAB0AF), Color(0xFF30234B)),
    Landscape(Color(0xFF303865), Color(0xFF86C6CC), Color(0xFF1E2344)),
    Landscape(Color(0xFF784326), Color(0xFFFFDB88), Color(0xFF4F3423))
)

@Composable
private fun IllustratedCover(book: Book) {
    val seed = remember(book.title, book.author) { (book.title + book.author).hashCode() }
    val palette = landscapes[seed.mod(landscapes.size)]
    val initials = remember(book.author, book.title) {
        val words = book.author.ifBlank { book.title }.split(' ').filter(String::isNotBlank)
        listOfNotNull(words.firstOrNull(), words.lastOrNull()?.takeIf { words.size > 1 })
            .joinToString("") { it.take(1) }.uppercase()
    }
    Box(
        Modifier.fillMaxSize().clearAndSetSemantics {}.drawWithCache {
            val w = size.width
            val h = size.height
            val sky = Brush.verticalGradient(
                0f to palette.sky, 0.28f to palette.sky, 0.75f to palette.horizon
            )
            val sun = Offset(w * (0.25f + (seed ushr 8).mod(51) / 100f), h * 0.52f)
            val ridges = List(3) { layer ->
                val base = h * (0.56f + layer * 0.13f)
                val peak = w * (0.16f + (seed ushr (layer * 5)).mod(68) / 100f)
                Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, base)
                    cubicTo(peak, base + h * 0.23f, peak, base - h * 0.22f, w, base + h * 0.05f)
                    lineTo(w, h)
                    close()
                }
            }
            onDrawBehind {
                drawRect(sky)
                drawCircle(Color(0xFFFFEDBF), w * 0.15f, sun)
                ridges.forEachIndexed { index, path ->
                    drawPath(path, palette.hills, alpha = 0.4f + 0.3f * index)
                }
                drawLine(Color.White.copy(alpha = 0.18f), Offset(w * 0.07f, 0f), Offset(w * 0.07f, h))
            }
        },
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text = initials,
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = LoraFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

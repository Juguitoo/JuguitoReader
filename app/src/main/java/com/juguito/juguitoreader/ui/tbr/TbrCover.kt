package com.juguito.juguitoreader.ui.tbr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

private val coverColors = listOf(0xFFD8C3A6, 0xFFBBCBC6, 0xFFDAB5A4, 0xFFBFC8DB, 0xFFCEC3D6)

@Composable
internal fun TbrCover(entry: TbrEntry, modifier: Modifier = Modifier, large: Boolean = false) {
    val shape = RoundedCornerShape(10.dp)
    val color = Color(coverColors[entry.title.hashCode().mod(coverColors.size)])
    var failed by remember(entry.coverUrl) { mutableStateOf(false) }
    Box(modifier.aspectRatio(2f / 3f).shadow(2.dp, shape).clip(shape).background(color)
        .clearAndSetSemantics {}) {
        if (entry.coverUrl != null && !failed) {
            AsyncImage(model = entry.coverUrl, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, onError = { failed = true })
        } else {
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,
                Color.Black.copy(alpha = 0.1f)))).padding(if (large) 16.dp else 9.dp), verticalArrangement = Arrangement.SpaceBetween) {
                val initials = entry.author.split(' ').filter(String::isNotBlank).take(3)
                    .joinToString("") { it.take(1) }.uppercase()
                Text(initials, color = Color(0xFF463E35), fontSize = if (large) 15.sp else 10.sp, lineHeight = if (large) 18.sp else 12.sp,
                    letterSpacing = 1.sp, maxLines = 1)
                Text(entry.title, color = Color(0xFF261F1A), fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = if (large) 21.sp else 12.sp, lineHeight = if (large) 25.sp else 15.sp,
                    maxLines = if (large) 5 else 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

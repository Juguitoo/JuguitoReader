package com.juguito.juguitoreader.ui.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.reader.ReaderFont
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.juguito.juguitoreader.ui.reader.ReaderTheme

@Composable
fun ReaderPreviewBox(
    theme: ReaderTheme,
    textSizePercentage: Int,
    font: ReaderFont = ReaderFont.DEFAULT,
    modifier: Modifier = Modifier
) {
    val bgColor = Color(theme.bgColor.toColorInt())
    val textColor = Color(theme.textColor.toColorInt())

    val baseFontSize = 14f
    val scaleFactor = textSizePercentage / 100f

    val currentFontSize = (baseFontSize * scaleFactor).sp
    val currentLineHeight = (baseFontSize * font.lineHeight * scaleFactor).sp

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.reader_font_preview),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(if (font == ReaderFont.ORIGINAL) R.string.reader_font_original_hint else R.string.reader_font_sample),
                color = textColor,
                fontSize = currentFontSize,
                lineHeight = currentLineHeight,
                fontFamily = font.previewFamily,
                textAlign = if (font == ReaderFont.OPEN_DYSLEXIC) TextAlign.Start else TextAlign.Justify,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

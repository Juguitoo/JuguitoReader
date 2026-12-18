package com.juguito.juguitoreader.ui.reader

import androidx.annotation.FontRes
import androidx.annotation.StringRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.juguito.juguitoreader.R

enum class ReaderFont(
    @StringRes val label: Int,
    @FontRes val regular: Int? = null,
    @FontRes val italic: Int? = null,
    @FontRes val bold: Int? = null,
    @FontRes val boldItalic: Int? = null,
    val lineHeight: Float = 1.6f
) {
    DEFAULT(R.string.reader_font_default),
    ORIGINAL(R.string.reader_font_original),
    LORA(R.string.reader_font_lora, R.font.lora, R.font.lora_italic),
    LITERATA(R.string.reader_font_literata, R.font.literata, R.font.literata_italic, lineHeight = 1.7f),
    MERRIWEATHER(R.string.reader_font_merriweather, R.font.merriweather, R.font.merriweather_italic,
        R.font.merriweather_bold, R.font.merriweather_bolditalic),
    ROBOTO(R.string.reader_font_roboto, R.font.roboto, R.font.roboto_italic),
    OPEN_DYSLEXIC(R.string.reader_font_open_dyslexic, R.font.opendyslexic, R.font.opendyslexic_italic,
        R.font.opendyslexic_bold, R.font.opendyslexic_bolditalic, lineHeight = 1.9f);

    val previewFamily by lazy { regular?.let { FontFamily(Font(it)) } ?: FontFamily.Serif }

    companion object {
        fun fromPreference(value: String) = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

package com.juguito.juguitoreader.ui.settings

import com.juguito.juguitoreader.domain.enums.Language
import com.juguito.juguitoreader.ui.reader.ReaderTheme
import com.juguito.juguitoreader.ui.reader.ReaderFont
import com.juguito.juguitoreader.ui.theme.AppTheme

data class SettingsUiState(
    val appTheme: AppTheme = AppTheme.JUGUITO,
    val readerTheme: ReaderTheme = ReaderTheme.SEPIA,
    val textZoom: Int = 14,
    val readerFont: ReaderFont = ReaderFont.DEFAULT,
    val language: Language = Language.SPANISH,
    val autoStart: Boolean = false,
    val autoFinish: Boolean = false,
    val promptStatusChange: Boolean = true,
    val isLoading: Boolean = false
)

package com.juguito.juguitoreader.ui.settings

import com.juguito.juguitoreader.domain.enums.Language
import com.juguito.juguitoreader.ui.reader.ReaderTheme
import com.juguito.juguitoreader.ui.reader.ReaderFont
import com.juguito.juguitoreader.ui.theme.AppTheme

sealed interface SettingsEvent {
    data class OnStreakReminderChanged(val enabled: Boolean) : SettingsEvent
    data class OnAppThemeChanged(val theme: AppTheme): SettingsEvent
    data class OnReaderThemeChanged(val theme: ReaderTheme): SettingsEvent
    data class OnTextZoomChanged(val zoom: Int): SettingsEvent
    data class OnFontChanged(val font: ReaderFont): SettingsEvent
    data class OnLanguageChanged(val language: Language): SettingsEvent
    data class OnAutoPendingToReadingChanged(val enable: Boolean): SettingsEvent
    data class OnAutoFinishChanged(val enable: Boolean): SettingsEvent
    data class OnPromptStatusChangeChanged(val enable: Boolean): SettingsEvent
}

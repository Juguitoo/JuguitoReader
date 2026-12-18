package com.juguito.juguitoreader.domain.repository

import com.juguito.juguitoreader.domain.model.ReaderLayout
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val streakReminderFlow: Flow<Boolean>
    suspend fun saveStreakReminder(enabled: Boolean)

    val textZoomFlow: Flow<Int>
    val readerFontFlow: Flow<String>
    val readerLayoutFlow: Flow<ReaderLayout>
    val readerThemeFlow: Flow<String>
    val appThemeFlow: Flow<String>
    val readerBrightnessFlow: Flow<Float>
    val languageFlow: Flow<String>
    val autoStartReadingFlow: Flow<Boolean>
    val autoFinishReadingFlow: Flow<Boolean>
    val promptStatusChangeFlow: Flow<Boolean>
    val lastSeenChangelogVersionFlow: Flow<String?>
    val onboardingCompletedFlow: Flow<Boolean>
    val readerGuideCompletedFlow: Flow<Boolean>
    val libraryLayoutModeFlow: Flow<Int>

    suspend fun saveTextZoom(textZoom: Int)
    suspend fun saveReaderFont(font: String)
    suspend fun saveReaderLayout(layout: ReaderLayout)
    suspend fun saveReaderTheme(readerTheme: String)
    suspend fun saveAppTheme(appTheme: String)
    suspend fun saveReaderBrightness(readerBrightness: Float)
    suspend fun saveLanguage(language: String)
    suspend fun saveAutoStartReading(enable: Boolean)
    suspend fun saveAutoFinishReading(enable: Boolean)
    suspend fun savePromptStatusChange(enable: Boolean)
    suspend fun saveLastSeenChangelogVersion(version: String)
    suspend fun saveOnboardingCompleted(completed: Boolean)
    suspend fun saveReaderGuideCompleted(completed: Boolean)
    suspend fun saveLibraryLayoutMode(layoutMode: Int)
}

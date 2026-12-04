package com.juguito.juguitoreader.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val textZoomFlow: Flow<Int>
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
    val physicalSessionDarkThemeFlow: Flow<Boolean?>

    suspend fun saveTextZoom(textZoom: Int)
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
    suspend fun savePhysicalSessionDarkTheme(dark: Boolean)
}

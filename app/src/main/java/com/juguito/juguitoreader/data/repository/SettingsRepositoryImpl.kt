package com.juguito.juguitoreader.data.repository

import com.juguito.juguitoreader.domain.model.ReaderLayout
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.juguito.juguitoreader.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {
    private companion object {
        val STREAK_REMINDER = booleanPreferencesKey("streak_reminder")
        val TEXT_ZOOM = intPreferencesKey("text_zoom")
        val READER_LAYOUT = stringPreferencesKey("reader_layout")
        val READER_FONT = stringPreferencesKey("reader_font")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val APP_THEME = stringPreferencesKey("app_theme")
        val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_START_READING = booleanPreferencesKey("auto_start_reading")
        val AUTO_FINISH_READING = booleanPreferencesKey("auto_finish_reading")
        val PROMPT_STATUS_CHANGE = booleanPreferencesKey("prompt_status_change")
        val LAST_SEEN_CHANGELOG_VERSION = stringPreferencesKey("last_seen_changelog_version")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val READER_GUIDE_COMPLETED = booleanPreferencesKey("reader_guide_completed")
        val LIBRARY_LAYOUT_MODE = intPreferencesKey("library_layout_mode")
    }

    override val streakReminderFlow = context.dataStore.data.map { it[STREAK_REMINDER] ?: false }

    override suspend fun saveStreakReminder(enabled: Boolean) {
        context.dataStore.edit { it[STREAK_REMINDER] = enabled }
    }

    override val textZoomFlow: Flow<Int> = context.dataStore.data.map { it[TEXT_ZOOM] ?: 100 }
    override val readerLayoutFlow = context.dataStore.data.map { ReaderLayout.decode(it[READER_LAYOUT]) }
    override val readerFontFlow: Flow<String> = context.dataStore.data.map { it[READER_FONT] ?: "DEFAULT" }
    override val readerThemeFlow: Flow<String> = context.dataStore.data.map { it[READER_THEME] ?: "SEPIA" }
    override val appThemeFlow: Flow<String> = context.dataStore.data.map { it[APP_THEME] ?: "JUGUITO" }
    override val readerBrightnessFlow: Flow<Float> = context.dataStore.data.map { it[READER_BRIGHTNESS] ?: 0.5f }
    override val languageFlow: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "SYSTEM" }
    override val autoStartReadingFlow: Flow<Boolean> = context.dataStore.data.map { it[AUTO_START_READING] ?: false }
    override val autoFinishReadingFlow: Flow<Boolean> = context.dataStore.data.map { it[AUTO_FINISH_READING] ?: false }
    override val promptStatusChangeFlow: Flow<Boolean> = context.dataStore.data.map { it[PROMPT_STATUS_CHANGE] ?: true }
    override val lastSeenChangelogVersionFlow: Flow<String?> = context.dataStore.data.map { it[LAST_SEEN_CHANGELOG_VERSION] }
    override val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }
    override val readerGuideCompletedFlow: Flow<Boolean> = context.dataStore.data.map { it[READER_GUIDE_COMPLETED] ?: false }
    override val libraryLayoutModeFlow: Flow<Int> = context.dataStore.data.map { it[LIBRARY_LAYOUT_MODE] ?: 0 }

    override suspend fun saveReaderLayout(layout: ReaderLayout) {
        context.dataStore.edit { it[READER_LAYOUT] = layout.encode() }
    }

    override suspend fun saveReaderFont(font: String) {
        context.dataStore.edit { it[READER_FONT] = font }
    }

    override suspend fun saveTextZoom(textZoom: Int) {
        context.dataStore.edit { it[TEXT_ZOOM] = textZoom }
    }

    override suspend fun saveReaderTheme(readerTheme: String) {
        context.dataStore.edit { it[READER_THEME] = readerTheme }
    }

    override suspend fun saveAppTheme(appTheme: String) {
        context.dataStore.edit { it[APP_THEME] = appTheme }
    }

    override suspend fun saveReaderBrightness(readerBrightness: Float) {
        context.dataStore.edit { it[READER_BRIGHTNESS] = readerBrightness }
    }

    override suspend fun saveLanguage(language: String) {
        context.dataStore.edit { it[LANGUAGE] = language }
    }

    override suspend fun saveAutoStartReading(enable: Boolean) {
        context.dataStore.edit { it[AUTO_START_READING] = enable }
    }

    override suspend fun saveAutoFinishReading(enable: Boolean) {
        context.dataStore.edit { it[AUTO_FINISH_READING] = enable }
    }

    override suspend fun savePromptStatusChange(enable: Boolean) {
        context.dataStore.edit { it[PROMPT_STATUS_CHANGE] = enable }
    }

    override suspend fun saveLastSeenChangelogVersion(version: String) {
        context.dataStore.edit { it[LAST_SEEN_CHANGELOG_VERSION] = version }
    }

    override suspend fun saveOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun saveReaderGuideCompleted(completed: Boolean) {
        context.dataStore.edit { it[READER_GUIDE_COMPLETED] = completed }
    }

    override suspend fun saveLibraryLayoutMode(layoutMode: Int) {
        context.dataStore.edit { it[LIBRARY_LAYOUT_MODE] = layoutMode }
    }

}

package com.juguito.juguitoreader.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.domain.model.FooterItem
import com.juguito.juguitoreader.domain.model.ReaderLayout
import com.juguito.juguitoreader.domain.model.ReaderShortcut
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryImplTest {

    @Test
    fun `reader font defaults to previous style and saves independently of zoom`() = runTest {
        assertThat(repository.readerFontFlow.first()).isEqualTo("DEFAULT")
        repository.saveReaderFont("LORA")
        assertThat(repository.readerFontFlow.first()).isEqualTo("LORA")
        assertThat(repository.textZoomFlow.first()).isEqualTo(100)
    }

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private lateinit var testDataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepositoryImpl
    private val context = mockk<Context>()

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        val testScope = TestScope(testDispatcher)
        
        testDataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { File(tmpFolder.newFolder(), "settings.preferences_pb") }
        )

        mockkStatic("com.juguito.juguitoreader.data.repository.SettingsRepositoryImplKt")
        every { context.dataStore } returns testDataStore
        
        repository = SettingsRepositoryImpl(context)
    }

    @Test
    fun `textZoomFlow returns default value when empty`() = runTest {
        assertThat(repository.textZoomFlow.first()).isEqualTo(100)
    }

    @Test
    fun `saveTextZoom updates the flow`() = runTest {
        repository.saveTextZoom(150)
        assertThat(repository.textZoomFlow.first()).isEqualTo(150)
    }

    @Test
    fun `readerThemeFlow returns default value when empty`() = runTest {
        assertThat(repository.readerThemeFlow.first()).isEqualTo("SEPIA")
    }

    @Test
    fun `saveReaderTheme updates the flow`() = runTest {
        repository.saveReaderTheme("NIGHT")
        assertThat(repository.readerThemeFlow.first()).isEqualTo("NIGHT")
    }

    @Test
    fun `appThemeFlow returns default value when empty`() = runTest {
        assertThat(repository.appThemeFlow.first()).isEqualTo("JUGUITO")
    }

    @Test
    fun `saveAppTheme updates the flow`() = runTest {
        repository.saveAppTheme("NEON")
        assertThat(repository.appThemeFlow.first()).isEqualTo("NEON")
    }

    @Test
    fun `readerBrightnessFlow returns default value when empty`() = runTest {
        assertThat(repository.readerBrightnessFlow.first()).isEqualTo(0.5f)
    }

    @Test
    fun `saveReaderBrightness updates the flow`() = runTest {
        repository.saveReaderBrightness(0.8f)
        assertThat(repository.readerBrightnessFlow.first()).isEqualTo(0.8f)
    }

    @Test
    fun `languageFlow returns default value when empty`() = runTest {
        assertThat(repository.languageFlow.first()).isEqualTo("SYSTEM")
    }

    @Test
    fun `saveLanguage updates the flow`() = runTest {
        repository.saveLanguage("ENGLISH")
        assertThat(repository.languageFlow.first()).isEqualTo("ENGLISH")
    }

    @Test
    fun `lastSeenChangelogVersion returns null when empty`() = runTest {
        assertThat(repository.lastSeenChangelogVersionFlow.first()).isNull()
    }

    @Test
    fun `saveLastSeenChangelogVersion updates the flow`() = runTest {
        repository.saveLastSeenChangelogVersion("1.2.1")
        assertThat(repository.lastSeenChangelogVersionFlow.first()).isEqualTo("1.2.1")
    }

    @Test
    fun `onboardingCompletedFlow returns false when empty`() = runTest {
        assertThat(repository.onboardingCompletedFlow.first()).isFalse()
    }

    @Test
    fun `saveOnboardingCompleted updates the flow`() = runTest {
        repository.saveOnboardingCompleted(true)
        assertThat(repository.onboardingCompletedFlow.first()).isTrue()
    }

    @Test
    fun `readerGuideCompletedFlow returns false when empty`() = runTest {
        assertThat(repository.readerGuideCompletedFlow.first()).isFalse()
    }

    @Test
    fun `saveReaderGuideCompleted updates the flow`() = runTest {
        repository.saveReaderGuideCompleted(true)
        assertThat(repository.readerGuideCompletedFlow.first()).isTrue()
    }

    @Test
    fun `libraryLayoutModeFlow returns default value when empty`() = runTest {
        assertThat(repository.libraryLayoutModeFlow.first()).isEqualTo(0)
    }

    @Test
    fun `saveLibraryLayoutMode updates the flow`() = runTest {
        repository.saveLibraryLayoutMode(1)
        assertThat(repository.libraryLayoutModeFlow.first()).isEqualTo(1)
    }

    @Test
    fun `reader layout preserves order and explicit empty lists`() = runTest {
        assertThat(repository.readerLayoutFlow.first()).isEqualTo(ReaderLayout())
        val layout = ReaderLayout(listOf(FooterItem.CLOCK, FooterItem.CHAPTER), listOf(ReaderShortcut.FONT, ReaderShortcut.TEXT))
        repository.saveReaderLayout(layout)
        assertThat(repository.readerLayoutFlow.first()).isEqualTo(layout)
        val hidden = ReaderLayout(emptyList(), emptyList())
        repository.saveReaderLayout(hidden)
        assertThat(repository.readerLayoutFlow.first()).isEqualTo(hidden)
    }

    @Test
    fun `restored layout ignores unknown and duplicate entries without losing extra shortcuts`() {
        val layout = ReaderLayout.decode("BATTERY,OTHER,BATTERY:FONT,TEXT,FONT,THEME,FOOTER")
        assertThat(layout.footer).containsExactly(FooterItem.BATTERY)
        assertThat(layout.shortcuts).containsExactly(ReaderShortcut.FONT, ReaderShortcut.TEXT, ReaderShortcut.THEME, ReaderShortcut.FOOTER).inOrder()
        assertThat(layout.rulerEnabled).isFalse()
        val full = ReaderLayout(shortcuts = ReaderShortcut.entries, rulerEnabled = true, rulerPosition = 0.73f)
        assertThat(ReaderLayout.decode(full.encode())).isEqualTo(full)
        assertThat(ReaderLayout.decode("::true:NaN").rulerPosition).isEqualTo(ReaderLayout().rulerPosition)
        assertThat(ReaderLayout.decode("invalid")).isEqualTo(ReaderLayout())
    }
}

package com.juguito.juguitoreader.ui.reader

import com.juguito.juguitoreader.domain.enums.ProgressUnit
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.juguito.juguitoreader.R
import com.google.common.truth.Truth.assertThat
import androidx.test.platform.app.InstrumentationRegistry
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.EpubContent
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class ReaderScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun readerScreen_shows_book_title_when_controls_visible() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val baseDir = File(context.filesDir, "reader-test/1").apply { mkdirs() }.absolutePath

        val book = Book(id = 1, title = "Moby Dick", author = "Melville", isPhysical = false)
        val epubContent = EpubContent(baseDir = baseDir, spine = listOf("ch1"), chaptersTree = emptyList())
        val progress = ReadingProgress(bookId = 1, progressUnit = ProgressUnit.DIGITAL, totalValue = 10, currentValue = 0, scrollPosition = 0f, lastReadAt = 0L)
        
        val successState = ReaderUiState.Success(
            book = book,
            epubContent = epubContent,
            bookSessions = emptyList(),
            bookmarks = emptyList(),
            readingProgress = progress,
            currentChapterIndex = 0,
            isControlsVisible = true
        )

        val events = mutableListOf<ReaderEvent>()
        composeTestRule.setContent {
            JuguitoReaderTheme {
                ReaderContent(
                    state = successState,
                    onEvent = { events.add(it) }
                )
            }
        }

        composeTestRule.onNodeWithText("Moby Dick").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.font_size)).performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.reader_font)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.reader_font_lora)).performClick()
        composeTestRule.runOnIdle { assertThat(events).contains(ReaderEvent.OnFontChanged(ReaderFont.LORA)) }
    }
}

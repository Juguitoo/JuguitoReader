package com.juguito.juguitoreader.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.EpubContent
import com.juguito.juguitoreader.domain.model.FooterItem
import com.juguito.juguitoreader.domain.model.ReaderLayout
import com.juguito.juguitoreader.domain.model.ReaderShortcut
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import java.io.File
import org.junit.Rule
import org.junit.Test

class ReaderScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun successState(): ReaderUiState.Success {
        val baseDir = File(context.filesDir, "reader-test/1").apply { mkdirs() }.absolutePath

        val book = Book(id = 1, title = "Moby Dick", author = "Melville", isPhysical = false)
        val epubContent = EpubContent(baseDir = baseDir, spine = listOf("ch1"), chaptersTree = emptyList())
        val progress = ReadingProgress(bookId = 1, progressUnit = ProgressUnit.DIGITAL, totalValue = 10, currentValue = 0, scrollPosition = 0f, lastReadAt = 0L)
        
        return ReaderUiState.Success(
            book = book,
            epubContent = epubContent,
            bookSessions = emptyList(),
            bookmarks = emptyList(),
            readingProgress = progress,
            currentChapterIndex = 0,
            isControlsVisible = true
        )

    }

    @Test
    fun readerScreen_shows_book_title_when_controls_visible() {
        val successState = successState()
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

    @Test
    fun footerEditor_savesIndicatorsInChosenOrder() {
        val state = successState()
        val events = mutableListOf<ReaderEvent>()
        composeTestRule.setContent {
            JuguitoReaderTheme { ReaderContent(state = state, onEvent = { events.add(it) }) }
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.reader_footer)).performClick()
        val clock = context.getString(R.string.reader_clock)
        composeTestRule.onNodeWithText(clock).performScrollTo().performClick()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.reader_move_up, clock)).performScrollTo().performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.save)).performScrollTo().performClick()
        composeTestRule.runOnIdle {
            val layout = ReaderLayout(footer = listOf(FooterItem.CHAPTER, FooterItem.CLOCK, FooterItem.REMAINING))
            assertThat(events).contains(ReaderEvent.OnLayoutChanged(layout))
        }
    }

    @Test
    fun emptyShortcuts_keepAllActionsAvailableInMore() {
        val state = successState().copy(layout = ReaderLayout(emptyList(), emptyList()))
        composeTestRule.setContent {
            JuguitoReaderTheme { ReaderContent(state = state, onEvent = {}) }
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.font_size)).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        listOf(R.string.reader_footer, R.string.reader_shortcuts, R.string.font_size, R.string.brightness,
            R.string.change_theme, R.string.reader_font, R.string.reader_ruler_on).forEach {
            composeTestRule.onNodeWithText(context.getString(it)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun footer_displaysCurrentProgressAndSessionWhenControlsAreHidden() {
        val state = successState().copy(
            isControlsVisible = false,
            timeRemaining = 12,
            layout = ReaderLayout(footer = FooterItem.entries)
        )
        composeTestRule.setContent {
            JuguitoReaderTheme { ReaderContent(state = state, sessionDuration = { 65000L }, onEvent = {}) }
        }
        composeTestRule.onNodeWithText("00:01:05").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 / 1").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.reader_percentage, 0)).assertIsDisplayed()
    }

    @Test
    fun draggingRuler_changesItsPositionWithoutTogglingControls() {
        val state = successState().copy(isControlsVisible = false, layout = ReaderLayout(rulerEnabled = true))
        val events = mutableListOf<ReaderEvent>()
        composeTestRule.setContent {
            JuguitoReaderTheme { ReaderContent(state = state, onEvent = { events.add(it) }) }
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.reader_ruler))
            .assertIsDisplayed().performTouchInput { swipe(center, center + Offset(0f, 200f)) }
        composeTestRule.runOnIdle {
            val moved = events.filterIsInstance<ReaderEvent.OnLayoutChanged>().single().layout
            assertThat(moved.rulerPosition).isGreaterThan(state.layout.rulerPosition)
            assertThat(events).doesNotContain(ReaderEvent.OnToggleControls)
        }
    }

    @Test
    fun narrowPanel_keepsFourthShortcutAndMovesRulerToMoreWithoutChangingOrder() {
        val state = successState().copy(layout = ReaderLayout(shortcuts = ReaderShortcut.entries))
        val events = mutableListOf<ReaderEvent>()
        composeTestRule.setContent {
            JuguitoReaderTheme {
                Box(androidx.compose.ui.Modifier.width(320.dp)) {
                    ReaderContent(state = state, onEvent = { events.add(it) })
                }
            }
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.reader_font)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.reader_ruler_on)).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.reader_ruler_on)).performScrollTo().performClick()
        composeTestRule.runOnIdle {
            assertThat(events).contains(ReaderEvent.OnLayoutChanged(state.layout.copy(rulerEnabled = true)))
            assertThat(events).contains(ReaderEvent.OnToggleControls)
        }
    }
}

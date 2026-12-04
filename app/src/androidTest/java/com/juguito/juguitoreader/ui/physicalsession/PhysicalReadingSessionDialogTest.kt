package com.juguito.juguitoreader.ui.physicalsession

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.model.copy
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PhysicalReadingSessionDialogTest {
    @get:Rule val composeTestRule = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val book = Book(1, "Book", "Author", isPhysical = true)

    @Test
    fun exitDialogCanReturnToTheSession() {
        var event: PhysicalReadingSessionEvent? = null
        composeTestRule.setContent {
            JuguitoReaderTheme {
                ExitSessionDialog { event = it }
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.session_discard)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.session_back)).performClick()
        composeTestRule.runOnIdle { assertEquals(PhysicalReadingSessionEvent.DismissDialog, event) }
    }

    @Test
    fun showsConfiguredChapterTotalAndAllowsSavingOnlyTime() {
        val configuredBook = book.copy(readingProgress = ReadingProgress(1, ProgressUnit.CHAPTERS, 20, 7, 0f, 0))
        var event: PhysicalReadingSessionEvent? = null
        composeTestRule.setContent {
            JuguitoReaderTheme {
                FinishSessionDialog(PhysicalReadingSessionUiState(), configuredBook) { event = it }
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.session_previous_chapter, 7, 20))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.session_total_chapters)).assertDoesNotExist()
        composeTestRule.onNodeWithText(context.getString(R.string.session_save_time)).performClick()
        composeTestRule.runOnIdle { assertEquals(PhysicalReadingSessionEvent.SaveTime, event) }
    }

    @Test
    fun configuresProgressOnlyAfterExpandingTheForm() {
        var event: PhysicalReadingSessionEvent? = null
        composeTestRule.setContent {
            JuguitoReaderTheme {
                FinishSessionDialog(PhysicalReadingSessionUiState(), book) { event = it }
            }
        }

        composeTestRule.onNodeWithText(context.getString(R.string.session_page)).assertDoesNotExist()
        composeTestRule.onNodeWithText(context.getString(R.string.session_add_progress)).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.session_page)).performScrollTo().performTextInput("42")
        composeTestRule.onNodeWithText(context.getString(R.string.session_total_pages)).performScrollTo().performTextInput("320")
        composeTestRule.onNodeWithText(context.getString(R.string.session_save_progress)).performClick()
        composeTestRule.runOnIdle {
            assertEquals(PhysicalReadingSessionEvent.SaveProgress(ProgressUnit.PAGES, 42, 320), event)
        }
    }
}

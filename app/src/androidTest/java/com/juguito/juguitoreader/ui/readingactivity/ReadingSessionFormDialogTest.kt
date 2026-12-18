package com.juguito.juguitoreader.ui.readingactivity

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.ui.readingactivity.components.ReadingSessionFormDialog
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Rule
import org.junit.Test

class ReadingSessionFormDialogTest {
    @get:Rule val compose = createComposeRule()

    private val save = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.save)
    private var savedMillis: Long? = null

    private fun showForm() {
        val session = DailyReading(1, "2026-01-01", 42_500L, 0f, 0)
        compose.setContent {
            JuguitoReaderTheme {
                ReadingSessionFormDialog(session, onDismiss = {}) { _, millis -> savedMillis = millis }
            }
        }
    }

    @Test
    fun savingWithoutEditingPreservesSeconds() {
        showForm()
        compose.onNodeWithText(save).performClick()
        compose.runOnIdle { assertThat(savedMillis).isEqualTo(42_500L) }
    }

    @Test
    fun saveUsesTypedMinutesWithoutKeyboardConfirmation() {
        showForm()
        compose.onNode(hasText("01") and hasClickAction()).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("60")
        compose.onNodeWithText(save).assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("11")
        compose.onNodeWithText(save).performClick()
        compose.runOnIdle { assertThat(savedMillis).isEqualTo(660_000L) }
    }
}

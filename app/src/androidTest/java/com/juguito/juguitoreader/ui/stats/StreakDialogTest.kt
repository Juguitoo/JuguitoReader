package com.juguito.juguitoreader.ui.stats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.usecase.stats.StreakGrowth
import com.juguito.juguitoreader.ui.stats.components.StreakDialog
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class StreakDialogTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun tiedRecordShowsCurrentStreakAndCanBeDismissed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val today = LocalDate.now()
        val growth = StreakGrowth(4, 4, today, (0L..3L).map { today.minusDays(it) }.toSet())
        var dismissed = false
        rule.setContent {
            JuguitoReaderTheme { StreakDialog(growth) { dismissed = true } }
        }
        rule.onNodeWithText(context.getString(R.string.streak_tied)).assertIsDisplayed()
        rule.onNodeWithText(context.resources.getQuantityString(R.plurals.streak_days, 4, 4)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.done)).performScrollTo().performClick()
        rule.runOnIdle { assertThat(dismissed).isTrue() }
    }
}

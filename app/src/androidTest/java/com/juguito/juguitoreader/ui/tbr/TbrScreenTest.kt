package com.juguito.juguitoreader.ui.tbr

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Rule
import org.junit.Test

class TbrScreenTest {
    @get:Rule val rule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val entry = TbrEntry(1, "Dune", "Frank Herbert", "Dune", "Ficción")

    @Test
    fun tbrTabOpensTheList() {
        var selected = false
        rule.setContent {
            JuguitoReaderTheme {
                com.juguito.juguitoreader.ui.navigation.JuguitoNavigationBar(
                    "home", {}, {}, { selected = true }, {}, {}
                )
            }
        }
        val label = context.getString(R.string.tbr_label)
        rule.onNode(hasText(label) or hasContentDescription(label)).performClick()
        rule.runOnIdle { assertThat(selected).isTrue() }
    }

    @Test
    fun searchMatchesUnaccentedGenreAndTargetsCorrectBook() {
        val events = mutableListOf<TbrEvent>()
        rule.setContent {
            JuguitoReaderTheme {
                TbrContent(TbrUiState(loading = false, entries = listOf(entry, TbrEntry(2, "Other")),
                    query = "FICCION"), { events.add(it) })
            }
        }
        rule.onNodeWithText("Dune").assertIsDisplayed()
        rule.onNodeWithText("Other").assertDoesNotExist()
        rule.onNodeWithContentDescription(context.getString(R.string.options)).performClick()
        rule.onNodeWithText(context.getString(R.string.tbr_edit)).assertDoesNotExist()
        rule.onNodeWithContentDescription(context.getString(R.string.tbr_edit)).performClick()
        rule.onNodeWithContentDescription(context.getString(R.string.options)).performClick()
        rule.onNodeWithText(context.getString(R.string.tbr_remove)).assertDoesNotExist()
        rule.onNodeWithContentDescription(context.getString(R.string.tbr_remove)).performClick()
        rule.runOnIdle { assertThat(events).containsExactly(TbrEvent.Edit(entry), TbrEvent.Remove(entry)).inOrder() }
    }

    @Test
    fun diceOpensFiltersAndStartsDrawWithoutChangingSearch() {
        val state = mutableStateOf(TbrUiState(loading = false, query = "missing",
            entries = listOf(entry, entry.copy(id = 2, series = "Other"))))
        var drawRequested = false
        rule.setContent {
            JuguitoReaderTheme {
                TbrContent(state.value, { event ->
                    when (event) {
                        TbrEvent.OpenDraw -> state.value = state.value.copy(drawFilters = TbrFilters())
                        is TbrEvent.Filter -> state.value = state.value.copy(drawFilters = event.filters)
                        TbrEvent.Draw -> drawRequested = true
                        else -> Unit
                    }
                })
            }
        }
        rule.onNodeWithContentDescription(context.getString(R.string.filter_books)).assertDoesNotExist()
        rule.onNodeWithContentDescription(context.getString(R.string.tbr_draw)).performClick()
        rule.onNodeWithText(context.getString(R.string.tbr_genre)).performTextInput("ficcion")
        rule.onNodeWithText(context.getString(R.string.tbr_series)).performTextInput("Dun")
        rule.onNodeWithText(context.getString(R.string.tbr_count, 1, 2)).assertExists()
        rule.onNodeWithText(context.getString(R.string.tbr_spin)).performScrollTo().performClick()
        rule.runOnIdle {
            assertThat(drawRequested).isTrue()
            assertThat(state.value.candidates).containsExactly(entry)
            assertThat(state.value.query).isEqualTo("missing")
        }
    }

    @Test
    fun emptyListHasNoDrawAction() {
        rule.setContent { JuguitoReaderTheme { TbrContent(TbrUiState(loading = false), {}) } }
        rule.onNodeWithContentDescription(context.getString(R.string.tbr_draw)).assertDoesNotExist()
    }

    @Test
    fun onlyBookAppearsWithoutSpinningAndCannotBeRedrawn() {
        rule.setContent {
            JuguitoReaderTheme { TbrDrawDialog(listOf(entry), TbrDraw(entry, 1)) {} }
        }
        rule.onNodeWithText(entry.title).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.tbr_redraw)).assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.tbr_reveal)).assertDoesNotExist()
    }

    @Test
    fun reelShowsChosenBookAndAllowsRedraw() {
        val events = mutableListOf<TbrEvent>()
        rule.setContent {
            JuguitoReaderTheme {
                TbrDrawDialog(listOf(TbrEntry(8, "Other"), entry), TbrDraw(entry, 1)) { events.add(it) }
            }
        }
        rule.mainClock.advanceTimeBy(3000)
        rule.onNodeWithText(entry.title).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.tbr_redraw)).performClick()
        rule.runOnIdle { assertThat(events).containsExactly(TbrEvent.Draw) }
    }

    @Test
    fun emptyDraftCannotBeSaved() {
        rule.setContent {
            JuguitoReaderTheme {
                TbrContent(TbrUiState(loading = false, draft = TbrEntry()), {})
            }
        }
        rule.onNodeWithText(context.getString(R.string.save)).assertIsNotEnabled()
        rule.onAllNodes(hasSetTextAction()).assertCountEquals(4)
    }
}

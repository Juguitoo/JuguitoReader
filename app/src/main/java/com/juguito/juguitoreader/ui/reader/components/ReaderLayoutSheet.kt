package com.juguito.juguitoreader.ui.reader.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.FooterItem
import com.juguito.juguitoreader.domain.model.ReaderLayout
import com.juguito.juguitoreader.domain.model.ReaderShortcut
import com.juguito.juguitoreader.ui.reader.ReaderUiState
import com.juguito.juguitoreader.ui.theme.JuguitoPrimary
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

private val selectionColor: Color
    @Composable get() = with(MaterialTheme.colorScheme) {
        if (primary == JuguitoPrimary) Color.White else onPrimary
    }

internal enum class ReaderPanel { MORE, FOOTER, SHORTCUTS }

internal val FooterItem.label get() = when (this) {
    FooterItem.CHAPTER -> R.string.reader_chapter
    FooterItem.REMAINING -> R.string.reader_remaining
    FooterItem.PROGRESS -> R.string.reader_percent
    FooterItem.CLOCK -> R.string.reader_clock
    FooterItem.BATTERY -> R.string.reader_battery
    FooterItem.SESSION -> R.string.reader_session
}

internal val ReaderShortcut.label get() = when (this) {
    ReaderShortcut.TEXT -> R.string.font_size
    ReaderShortcut.BRIGHTNESS -> R.string.brightness
    ReaderShortcut.THEME -> R.string.change_theme
    ReaderShortcut.FONT -> R.string.reader_font
    ReaderShortcut.RULER -> R.string.reader_ruler
    ReaderShortcut.FOOTER -> R.string.reader_footer
}

internal fun ReaderShortcut.actionLabel(layout: ReaderLayout): Int = when {
    this != ReaderShortcut.RULER -> label
    layout.rulerEnabled -> R.string.reader_ruler_off
    else -> R.string.reader_ruler_on
}

internal val ReaderShortcut.icon get() = when (this) {
    ReaderShortcut.TEXT -> Icons.Default.FormatSize
    ReaderShortcut.BRIGHTNESS -> Icons.Default.LightMode
    ReaderShortcut.THEME -> Icons.Default.Palette
    ReaderShortcut.FONT -> Icons.Default.FontDownload
    ReaderShortcut.RULER -> Icons.Default.Straighten
    ReaderShortcut.FOOTER -> Icons.Default.ViewAgenda
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderLayoutSheet(
    panel: ReaderPanel,
    capacity: Int,
    state: ReaderUiState.Success,
    sessionDuration: () -> Long,
    onPanel: (ReaderPanel?) -> Unit,
    onAction: (ReaderShortcut) -> Unit,
    onSave: (ReaderLayout) -> Unit
) {
    ModalBottomSheet(onDismissRequest = { onPanel(null) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        key(panel) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                val title = when (panel) {
                    ReaderPanel.MORE -> R.string.more_options
                    ReaderPanel.FOOTER -> R.string.reader_footer
                    ReaderPanel.SHORTCUTS -> R.string.reader_shortcuts
                }
                Text(stringResource(title), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    fontFamily = LoraFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                if (panel == ReaderPanel.MORE) {
                    MenuAction(ReaderShortcut.FOOTER.icon, R.string.reader_footer) { onPanel(ReaderPanel.FOOTER) }
                    MenuAction(Icons.Default.Tune, R.string.reader_shortcuts) { onPanel(ReaderPanel.SHORTCUTS) }
                    val hidden = ReaderShortcut.entries - state.layout.shortcuts.take(capacity).toSet() - ReaderShortcut.FOOTER
                    if (hidden.isNotEmpty()) HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                    hidden.forEach { action ->
                        MenuAction(action.icon, action.actionLabel(state.layout)) { onAction(action) }
                    }
                } else {
                    val footer = panel == ReaderPanel.FOOTER
                    var encoded by rememberSaveable { mutableStateOf(state.layout.encode()) }
                    val draft = remember(encoded) { ReaderLayout.decode(encoded) }
                    Text(if (footer) stringResource(R.string.reader_footer_hint) else stringResource(R.string.reader_shortcuts_hint, capacity),
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (footer) {
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Color(state.theme.bgColor.toColorInt()), shape = MaterialTheme.shapes.medium) {
                            if (draft.footer.isEmpty()) {
                                Text(stringResource(R.string.reader_hidden), Modifier.padding(12.dp),
                                    color = Color(state.theme.textColor.toColorInt()))
                            } else ReaderFooter(state, sessionDuration, draft.footer, preview = true)
                        }
                        OrderedItems(FooterItem.entries, draft.footer, { it.label }) {
                            encoded = draft.copy(footer = it).encode()
                        }
                    } else {
                        OrderedItems(ReaderShortcut.entries, draft.shortcuts, { it.label }) {
                            encoded = draft.copy(shortcuts = it).encode()
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            val defaults = ReaderLayout()
                            encoded = if (footer) draft.copy(footer = defaults.footer).encode()
                                else draft.copy(shortcuts = defaults.shortcuts).encode()
                        }) { Text(stringResource(R.string.reader_defaults)) }
                        Button(onClick = { onSave(draft) }, colors = ButtonDefaults.buttonColors(contentColor = selectionColor)) { Text(stringResource(R.string.save)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(icon, null)
        Text(stringResource(label))
    }
}

@Composable
private fun <T : Any> OrderedItems(
    choices: List<T>,
    selected: List<T>,
    label: (T) -> Int,
    onChange: (List<T>) -> Unit
) {
    (selected + choices.filterNot { it in selected }).forEach { item ->
        key(item) {
            val position = selected.indexOf(item)
            val checked = position >= 0
            val text = stringResource(label(item))
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 52.dp).toggleable(checked, role = Role.Checkbox) {
                    onChange(if (checked) selected - item else selected + item)
                }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Checkbox(checked, onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkmarkColor = selectionColor))
                    Text(text)
                }
                if (checked && selected.size > 1) {
                    fun move(to: Int) = onChange(selected.toMutableList().apply { removeAt(position); add(to, item) })
                    IconButton(enabled = position > 0, onClick = { move(position - 1) }) {
                        Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.reader_move_up, text))
                    }
                    IconButton(enabled = position < selected.lastIndex, onClick = { move(position + 1) }) {
                        Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.reader_move_down, text))
                    }
                }
            }
        }
    }
}

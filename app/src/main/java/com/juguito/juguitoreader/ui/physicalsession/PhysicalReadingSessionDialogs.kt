package com.juguito.juguitoreader.ui.physicalsession

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
internal fun ExitSessionDialog(onEvent: (PhysicalReadingSessionEvent) -> Unit) {
    ReadingSessionDialog(
        onDismissRequest = { onEvent(PhysicalReadingSessionEvent.DismissDialog) },
        title = stringResource(R.string.session_exit_title),
        icon = Icons.Default.Timer,
        content = {
            Text(
                stringResource(R.string.session_exit_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        actions = {
            Button(
                onClick = { onEvent(PhysicalReadingSessionEvent.DismissDialog) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.session_back))
            }
            FilledTonalButton(
                onClick = { onEvent(PhysicalReadingSessionEvent.Finish) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.session_finish))
            }
            TextButton(
                onClick = { onEvent(PhysicalReadingSessionEvent.Discard) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.session_discard), color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

@Composable
internal fun FinishSessionDialog(
    state: PhysicalReadingSessionUiState,
    book: Book,
    onEvent: (PhysicalReadingSessionEvent) -> Unit
) {
    val previous = book.readingProgress?.takeUnless { it.progressUnit == ProgressUnit.DIGITAL }
    val previousTotal = previous?.totalValue?.takeIf { it > 0 }
    val previousCurrent = previous?.currentValue
    val canChooseUnit = previousTotal == null && (previousCurrent ?: 0) == 0
    var expanded by rememberSaveable { mutableStateOf(previousTotal != null) }
    var unit by rememberSaveable { mutableStateOf(previous?.progressUnit ?: ProgressUnit.PAGES) }
    var currentText by rememberSaveable { mutableStateOf(previousCurrent?.toString().orEmpty()) }
    var totalText by rememberSaveable { mutableStateOf(previousTotal?.toString().orEmpty()) }
    val current = currentText.toIntOrNull()
    val total = totalText.toIntOrNull()
    val valid = total != null && total > 0 && current != null && current in 0..total
    val invalid = (currentText.isNotEmpty() && current == null) ||
        (totalText.isNotEmpty() && (total == null || total <= 0)) ||
        (current != null && total != null && current > total)
    val pages = unit == ProgressUnit.PAGES

    ReadingSessionDialog(
        onDismissRequest = { onEvent(PhysicalReadingSessionEvent.DismissDialog) },
        title = stringResource(R.string.session_finish),
        icon = Icons.Default.Check,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        stringResource(R.string.session_elapsed, formatSessionTime(state.clock.accumulatedMillis)),
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (previousTotal != null) {
                    Text(
                        if (previousCurrent != null) {
                            stringResource(
                                if (pages) R.string.session_previous_page else R.string.session_previous_chapter,
                                previousCurrent, previousTotal
                            )
                        } else {
                            stringResource(
                                if (pages) R.string.session_known_total_pages else R.string.session_known_total_chapters,
                                previousTotal
                            )
                        }
                    )
                }
                if (expanded) {
                    if (canChooseUnit) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = pages,
                                onClick = { unit = ProgressUnit.PAGES },
                                label = { Text(stringResource(R.string.pages)) },
                                enabled = !state.saving
                            )
                            FilterChip(
                                selected = !pages,
                                onClick = { unit = ProgressUnit.CHAPTERS },
                                label = { Text(stringResource(R.string.chapters)) },
                                enabled = !state.saving
                            )
                        }
                    }
                    SessionProgressField(
                        text = currentText,
                        onEdit = { currentText = it },
                        label = stringResource(if (pages) R.string.session_page else R.string.session_chapter),
                        enabled = !state.saving,
                        isError = invalid
                    )
                    if (previousTotal == null) {
                        SessionProgressField(
                            text = totalText,
                            onEdit = { totalText = it },
                            label = stringResource(
                                if (pages) R.string.session_total_pages else R.string.session_total_chapters
                            ),
                            enabled = !state.saving,
                            isError = invalid
                        )
                    }
                    if (invalid) {
                        Text(stringResource(R.string.session_invalid_progress), color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    OutlinedButton(
                        onClick = { expanded = true },
                        enabled = !state.saving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.session_add_progress))
                    }
                }
                if (state.saving) {
                    Text(stringResource(R.string.session_saving))
                }
                state.saveError?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
            }
        },
        actions = {
            val saveTime = { onEvent(PhysicalReadingSessionEvent.SaveTime) }
            if (expanded) {
                Button(
                    onClick = {
                        if (current != null && total != null) {
                            onEvent(PhysicalReadingSessionEvent.SaveProgress(unit, current, total))
                        }
                    },
                    enabled = valid && !state.saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.session_save_progress))
                }
                OutlinedButton(onClick = saveTime, enabled = !state.saving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.session_save_time))
                }
            } else {
                Button(onClick = saveTime, enabled = !state.saving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.session_save_time))
                }
            }
        }
    )
}

@Composable
private fun ReadingSessionDialog(
    onDismissRequest: () -> Unit,
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.padding(10.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge, fontFamily = LoraFontFamily)
                }
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                ) {
                    content()
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    actions()
                }
            }
        }
    }
}

@Composable
private fun SessionProgressField(
    text: String,
    onEdit: (String) -> Unit,
    label: String,
    enabled: Boolean,
    isError: Boolean
) {
    OutlinedTextField(
        value = text,
        onValueChange = { value -> if (value.all(Char::isDigit)) onEdit(value) },
        label = { Text(label) },
        enabled = enabled,
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

package com.juguito.juguitoreader.ui.physicalsession

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@Composable
internal fun ExitSessionSheet(onEvent: (PhysicalReadingSessionEvent) -> Unit) {
    ReadingSessionSheet(
        onDismissRequest = { onEvent(PhysicalReadingSessionEvent.DismissDialog) },
        title = stringResource(R.string.session_exit_title),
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
            OutlinedButton(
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
internal fun FinishSessionSheet(
    state: PhysicalReadingSessionUiState,
    book: Book,
    onEvent: (PhysicalReadingSessionEvent) -> Unit
) {
    val previous = book.readingProgress?.takeUnless { it.progressUnit == ProgressUnit.DIGITAL }
    val previousTotal = previous?.totalValue?.takeIf { it > 0 }
    val previousCurrent = previous?.currentValue
    val canChooseUnit = previousTotal == null && (previousCurrent ?: 0) == 0
    var unit by rememberSaveable { mutableStateOf(previous?.progressUnit ?: ProgressUnit.PAGES) }
    var currentText by rememberSaveable { mutableStateOf(previousCurrent?.toString().orEmpty()) }
    var totalText by rememberSaveable { mutableStateOf(previousTotal?.toString().orEmpty()) }
    val current = currentText.toIntOrNull()
    val total = totalText.toIntOrNull()
    val progressChange = if (total != null && total > 0 && current != null &&
        current in 0..total &&
        (unit != previous?.progressUnit || total != previousTotal || current != previousCurrent)
    ) {
        PhysicalReadingSessionEvent.SaveProgress(unit, current, total)
    } else {
        null
    }
    val invalid = (
        (currentText.isNotEmpty() && current == null) ||
            (totalText.isNotEmpty() && (total == null || total <= 0)) ||
            (current != null && total != null && current > total)
        )
    val pages = unit == ProgressUnit.PAGES

    ReadingSessionSheet(
        onDismissRequest = { onEvent(PhysicalReadingSessionEvent.DismissDialog) },
        title = stringResource(R.string.session_finish),
        saving = state.saving,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.session_elapsed), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        formatSessionTime(state.clock.accumulatedMillis),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = LoraFontFamily
                    )
                }
                HorizontalDivider()
                if (canChooseUnit) {
                    Text(stringResource(R.string.session_add_progress), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                } else {
                    Text(stringResource(R.string.reading_progress), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (canChooseUnit) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.progress_unit_label),
                                style = MaterialTheme.typography.titleSmall
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    } else {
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
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val currentLabel = stringResource(if (pages) R.string.session_page else R.string.session_chapter)
                    Text(currentLabel, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SessionProgressField(
                            text = currentText,
                            onEdit = { currentText = it },
                            label = currentLabel,
                            enabled = !state.saving,
                            isError = invalid,
                            modifier = Modifier.weight(1f)
                        )
                        if (previousTotal != null) {
                            Text("/ $previousTotal", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text(stringResource(R.string.session_of), style = MaterialTheme.typography.bodyMedium)
                            SessionProgressField(
                                text = totalText,
                                onEdit = { totalText = it },
                                label = stringResource(
                                    if (pages) R.string.session_total_pages else R.string.session_total_chapters
                                ),
                                enabled = !state.saving,
                                isError = invalid,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (invalid) {
                        Text(stringResource(R.string.session_invalid_progress), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (state.saving) {
                    Text(stringResource(R.string.session_saving))
                }
                state.saveError?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error) }
            }
        },
        actions = {
            Button(
                onClick = { onEvent(progressChange ?: PhysicalReadingSessionEvent.SaveTime) },
                enabled = !invalid && !state.saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(
                    if (progressChange == null) R.string.session_save_time else R.string.session_save_progress
                ))
            }
            TextButton(
                onClick = { onEvent(PhysicalReadingSessionEvent.Discard) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.session_exit_without_saving))
            }
        }
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ReadingSessionSheet(
    onDismissRequest: () -> Unit,
    title: String,
    saving: Boolean = false,
    content: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    val isSaving by rememberUpdatedState(saving)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !isSaving }
    )
    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismissRequest() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        tonalElevation = 0.dp
    ) {
        val scrollSheet = LocalConfiguration.current.screenHeightDp < 600 ||
            LocalDensity.current.fontScale > 1.25f
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier.padding(horizontal = 24.dp)
                .then(if (scrollSheet) Modifier.verticalScroll(scroll) else Modifier),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = LoraFontFamily
                )
                IconButton(onClick = onDismissRequest, enabled = !saving) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
            }
            Column(
                modifier = if (scrollSheet) Modifier else Modifier.weight(1f, fill = false).verticalScroll(scroll)
            ) {
                content()
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                actions()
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
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    BasicTextField(
        value = text,
        onValueChange = { value -> if (value.all(Char::isDigit)) onEdit(value) },
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = colors.onSurface,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(colors.surface, shape)
            .border(1.dp, if (isError) colors.error else colors.outlineVariant, shape)
            .semantics { contentDescription = label }
            .padding(horizontal = 8.dp, vertical = 10.dp)
    )
}

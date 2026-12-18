package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.ui.book.detail.BookDetailEvent
import com.juguito.juguitoreader.ui.book.detail.BookDetailUiState
import com.juguito.juguitoreader.ui.common.components.JuguitoDialog

@Composable
fun PhysicalProgress(
    state: BookDetailUiState.Success,
    onEvent: (BookDetailEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var showUnitMenu by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val readingProgress = state.readingProgress

    if (state.pendingUnitProgress != null && state.pendingUnitProgress != readingProgress?.progressUnit) {
        JuguitoDialog(
            onDismissRequest = { onEvent(BookDetailEvent.OnCancelProgressUnitChange) },
            title = stringResource(R.string.change_progress_unit_title),
            message = stringResource(R.string.change_progress_unit_message),
            onConfirm = { onEvent(BookDetailEvent.OnConfirmProgressUnitChange) },
            dismissButtonText = stringResource(R.string.cancel),
            confirmButtonText = stringResource(R.string.accept)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.reading_progress),
                modifier = Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (readingProgress != null) {
                ProgressUnitSelector(
                    unit = readingProgress.progressUnit,
                    expanded = showUnitMenu,
                    onExpandedChange = { showUnitMenu = it },
                    onUnitSelected = { unit ->
                        showUnitMenu = false
                        onEvent(BookDetailEvent.OnProgressUnitChangeRequested(unit))
                    }
                )
            }
        }

        if (readingProgress == null) {
            OutlinedButton(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                onClick = { onEvent(BookDetailEvent.OnStartReadingProgress) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = stringResource(R.string.start_progress), textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val currentValue = readingProgress.currentValue ?: 0
                val totalValue = readingProgress.totalValue ?: 0

                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val separate = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.25f ||
                        totalValue >= 10_000 || currentValue >= 10_000
                    val totalField: @Composable (Modifier) -> Unit = { fieldModifier ->
                        ProgressNumberField(
                            value = totalValue,
                            label = stringResource(R.string.total_value),
                            maximumValue = Int.MAX_VALUE,
                            modifier = fieldModifier,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onValueCommitted = { onEvent(BookDetailEvent.OnTotalValueChanged(it)) }
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (separate) {
                            Text(stringResource(R.string.current_value), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onEvent(BookDetailEvent.OnCurrentValueDecremented)
                                },
                                enabled = currentValue > 0
                            ) {
                                Icon(Icons.Default.Remove, stringResource(R.string.decrease_progress))
                            }
                            ProgressNumberField(
                                value = currentValue,
                                label = stringResource(R.string.current_value),
                                maximumValue = totalValue,
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                onValueCommitted = { onEvent(BookDetailEvent.OnCurrentValueChanged(it)) }
                            )
                            if (!separate) {
                                Text("/", style = MaterialTheme.typography.bodyLarge)
                                totalField(Modifier.weight(1f))
                            }
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onEvent(BookDetailEvent.OnCurrentValueIncremented)
                                },
                                enabled = currentValue < totalValue
                            ) {
                                Icon(Icons.Default.Add, stringResource(R.string.increase_progress))
                            }
                        }
                        if (separate) {
                            Text(stringResource(R.string.total_value), style = MaterialTheme.typography.labelLarge)
                            totalField(Modifier.fillMaxWidth().padding(horizontal = 56.dp))
                        }
                    }
                }
                readingProgress.percentage?.let { percentage ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { percentage / 100f },
                            modifier = Modifier.weight(1f).height(6.dp),
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            drawStopIndicator = {}
                        )
                        Text(
                            stringResource(R.string.progress_percent, percentage),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressUnitSelector(
    unit: ProgressUnit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onUnitSelected: (ProgressUnit) -> Unit
) {
    val unitLabel = when (unit) {
        ProgressUnit.PAGES -> stringResource(R.string.pages)
        ProgressUnit.CHAPTERS -> stringResource(R.string.chapters)
        ProgressUnit.DIGITAL -> stringResource(R.string.digital_format)
    }

    Box {
        Surface(
            onClick = { onExpandedChange(true) },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.heightIn(min = 34.dp).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.progress_unit_selector, unitLabel),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.pages)) },
                onClick = { onUnitSelected(ProgressUnit.PAGES) }
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.chapters)) },
                onClick = { onUnitSelected(ProgressUnit.CHAPTERS) }
            )
        }
    }
}

@Composable
private fun ProgressNumberField(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    maximumValue: Int? = null,
    textStyle: TextStyle,
    onValueCommitted: (Int) -> Unit
) {
    var input by remember(value) { mutableStateOf(value.toString()) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(value) {
        if (!isFocused) input = value.toString()
    }

    fun commitInput() {
        val parsedValue = input.toLongOrNull()
        if (
            parsedValue == null ||
            parsedValue > Int.MAX_VALUE ||
            (maximumValue != null && parsedValue > maximumValue)
        ) {
            input = value.toString()
        } else {
            onValueCommitted(parsedValue.toInt())
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BasicTextField(
            value = input,
            onValueChange = { newInput ->
                val digitsOnly = newInput.filter { it in '0'..'9' }
                if (digitsOnly.length <= Int.MAX_VALUE.toString().length) {
                    input = digitsOnly
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .onFocusChanged { focusState ->
                    if (isFocused && !focusState.isFocused) commitInput()
                    isFocused = focusState.isFocused
                }
                .semantics { contentDescription = label },
            textStyle = textStyle.copy(textAlign = TextAlign.Center),
            singleLine = true,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) { inner() }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            )
        )
        HorizontalDivider(
            thickness = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    }
}

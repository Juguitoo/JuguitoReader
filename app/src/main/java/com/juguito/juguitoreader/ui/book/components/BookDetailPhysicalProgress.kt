package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun BookDetailPhysicalProgress(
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
        Text(
            text = stringResource(R.string.reading_progress),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (readingProgress == null) {
            Button(
                modifier = Modifier.fillMaxWidth(),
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
                ProgressUnitSelector(
                    unit = readingProgress.progressUnit,
                    expanded = showUnitMenu,
                    onExpandedChange = { showUnitMenu = it },
                    onUnitSelected = { unit ->
                        showUnitMenu = false
                        onEvent(BookDetailEvent.OnProgressUnitChangeRequested(unit))
                    }
                )

                val currentValue = readingProgress.currentValue ?: 0
                val totalValue = readingProgress.totalValue ?: 0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            onEvent(BookDetailEvent.OnCurrentValueDecremented)
                        },
                        enabled = currentValue > 0
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.decrease_progress)
                        )
                    }

                    ProgressNumberField(
                        value = currentValue,
                        label = stringResource(R.string.current_value),
                        maximumValue = totalValue,
                        modifier = Modifier.widthIn(min = 48.dp, max = 72.dp),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        onValueCommitted = { onEvent(BookDetailEvent.OnCurrentValueChanged(it)) }
                    )

                    Text(
                        text = "/",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ProgressNumberField(
                        value = totalValue,
                        label = stringResource(R.string.total_value),
                        maximumValue = Int.MAX_VALUE,
                        modifier = Modifier.widthIn(min = 48.dp, max = 72.dp),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        onValueCommitted = { onEvent(BookDetailEvent.OnTotalValueChanged(it)) }
                    )

                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            onEvent(BookDetailEvent.OnCurrentValueIncremented)
                        },
                        enabled = currentValue < totalValue
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.increase_progress)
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
        OutlinedButton(
            modifier = Modifier.height(30.dp),
            onClick = { onExpandedChange(true) },
            shape = CircleShape
        ) {
            Text(
                text = stringResource(R.string.progress_unit_selector, unitLabel),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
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
                .onFocusChanged { focusState ->
                    if (isFocused && !focusState.isFocused) commitInput()
                    isFocused = focusState.isFocused
                }
                .semantics { contentDescription = label },
            textStyle = textStyle.copy(textAlign = TextAlign.Center),
            singleLine = true,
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

package com.juguito.juguitoreader.ui.readingactivity.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
internal fun DurationWheel(
    value: String,
    range: IntRange,
    label: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    val number = value.toIntOrNull()
    val valid = number != null && number in range
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isEditing by rememberSaveable(label) { mutableStateOf(false) }

    LaunchedEffect(isEditing) {
        if (isEditing) focusRequester.requestFocus()
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (isEditing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_HEIGHT),
                contentAlignment = Alignment.Center
            ) {
                OutlinedTextField(
                    value = value,
                    isError = !valid,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all(Char::isDigit)) onValueChange(input)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (valid) {
                                isEditing = false
                                keyboardController?.hide()
                            }
                        }
                    ),
                    singleLine = true
                )
            }
        } else {
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (number ?: range.first) - range.first
            )
            LaunchedEffect(listState) {
                snapshotFlow {
                    val layout = listState.layoutInfo
                    val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
                    layout.visibleItemsInfo.minByOrNull { item ->
                        abs(item.offset + item.size / 2 - center)
                    }?.index
                }.collect { index ->
                    if (index != null) onValueChange((range.first + index).toString())
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_HEIGHT),
                contentPadding = PaddingValues(vertical = WHEEL_ROW_HEIGHT),
                flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
            ) {
                items(range.toList(), key = { it }) { itemValue ->
                    val isSelected = itemValue == number
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WHEEL_ROW_HEIGHT)
                            .then(
                                if (isSelected) {
                                    Modifier.clickable {
                                        isEditing = true
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = itemValue.toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = itemValue.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val WHEEL_ROW_HEIGHT = 36.dp
private val WHEEL_HEIGHT = WHEEL_ROW_HEIGHT * 3

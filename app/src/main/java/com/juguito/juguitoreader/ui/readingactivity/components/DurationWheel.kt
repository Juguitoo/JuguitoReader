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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun DurationWheel(
    value: Int,
    range: IntRange,
    label: String,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = value.coerceIn(range) - range.first
    )
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    var isEditing by rememberSaveable(label) { mutableStateOf(false) }
    val isEditingLatest by rememberUpdatedState(isEditing)
    var typedValue by rememberSaveable(label) { mutableStateOf(value.toString()) }

    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs(item.offset + item.size / 2 - center)
            }?.index
        }
            .distinctUntilChanged()
            .collect { centeredValue ->
                if (!isEditingLatest && centeredValue != null) {
                    onValueChange((range.first + centeredValue).coerceIn(range))
                }
            }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) focusRequester.requestFocus()
    }

    LaunchedEffect(value, isEditing) {
        if (!isEditing) typedValue = value.toString()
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
                    value = typedValue,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all(Char::isDigit)) typedValue = input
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
                            typedValue.toIntOrNull()?.takeIf { it in range }?.let { enteredValue ->
                                onValueChange(enteredValue)
                                coroutineScope.launch {
                                    listState.animateScrollToItem(enteredValue - range.first)
                                }
                            }
                            isEditing = false
                            keyboardController?.hide()
                        }
                    ),
                    singleLine = true
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WHEEL_HEIGHT),
                contentPadding = PaddingValues(vertical = WHEEL_ROW_HEIGHT),
                flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
            ) {
                items(range.toList(), key = { it }) { itemValue ->
                    val isSelected = itemValue == value
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WHEEL_ROW_HEIGHT)
                            .then(
                                if (isSelected) {
                                    Modifier.clickable {
                                        typedValue = itemValue.toString()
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

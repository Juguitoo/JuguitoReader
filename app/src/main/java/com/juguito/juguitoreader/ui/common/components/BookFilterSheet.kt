package com.juguito.juguitoreader.ui.common.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.domain.model.BookCriteria
import com.juguito.juguitoreader.domain.model.SortOption
import com.juguito.juguitoreader.ui.common.toUiText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookFilterSheet(
    currentCriteria: BookCriteria,
    availableSeries: List<String>,
    availableAuthors: List<String>,
    onCriteriaChanged: (BookCriteria) -> Unit,
    onDismiss: () -> Unit,
    onClearFilters: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.filter_books),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClearFilters) { Text(stringResource(R.string.clear_filters)) }
            }

            // Estado de lectura
            Text(
                stringResource(R.string.reading_status),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BookStatus.entries.forEach { status ->
                    val isChecked = currentCriteria.statuses.contains(status)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .toggleable(value = isChecked, role = Role.Checkbox) { checked ->
                                val newStatuses = if (checked) {
                                    currentCriteria.statuses + status
                                } else {
                                    currentCriteria.statuses - status
                                }
                                onCriteriaChanged(currentCriteria.copy(statuses = newStatuses))
                            }
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = null
                        )
                        Text(
                            text = status.toUiText().asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            // Saga
            if (availableSeries.isNotEmpty()) {
                Text(
                    stringResource(R.string.saga_series),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = currentCriteria.series ?: stringResource(R.string.all_sagas),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.all_sagas)) },
                            onClick = {
                                onCriteriaChanged(currentCriteria.copy(series = null))
                                expanded = false
                            }
                        )
                        availableSeries.forEach { series ->
                            DropdownMenuItem(
                                text = { Text(series) },
                                onClick = {
                                    onCriteriaChanged(currentCriteria.copy(series = series))
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (availableAuthors.isNotEmpty()) {
                Text(
                    stringResource(R.string.authors),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = currentCriteria.author ?: stringResource(R.string.all_authors),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.all_authors)) },
                            onClick = {
                                onCriteriaChanged(currentCriteria.copy(author = null))
                                expanded = false
                            }
                        )
                        availableAuthors.forEach { authors ->
                            DropdownMenuItem(
                                text = { Text(authors) },
                                onClick = {
                                    onCriteriaChanged(currentCriteria.copy(author = authors))
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Ordenación específica
            Text(
                stringResource(R.string.other_filters),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentCriteria.favouritesOnly,
                    onClick = {
                        onCriteriaChanged(currentCriteria.copy(favouritesOnly = !currentCriteria.favouritesOnly))
                    },
                    label = { Text(stringResource(R.string.favourites)) }
                )
                FilterChip(
                    selected = currentCriteria.sortBy == SortOption.SERIES_ORDER_ASC,
                    onClick = {
                        val newSortBy =
                            if (currentCriteria.sortBy == SortOption.SERIES_ORDER_ASC) SortOption.STARTED_AT_DESC
                            else SortOption.SERIES_ORDER_ASC
                        onCriteriaChanged(currentCriteria.copy(sortBy = newSortBy))
                    },
                    label = { Text(stringResource(R.string.series_order)) }
                )
            }
        }
    }
}

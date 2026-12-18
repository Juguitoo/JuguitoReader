package com.juguito.juguitoreader.ui.tbr

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TbrFilterSheet(filters: TbrFilters, count: Int, total: Int, onEvent: (TbrEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(TbrEvent.Dismiss) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.tbr_draw), style = MaterialTheme.typography.titleLarge,
                fontFamily = LoraFontFamily)
            Text(stringResource(R.string.tbr_filter_hint), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(filters.genre, { onEvent(TbrEvent.Filter(filters.copy(genre = it))) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.tbr_genre)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            OutlinedTextField(filters.series, { onEvent(TbrEvent.Filter(filters.copy(series = it))) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.tbr_series)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
            Text(if (count == 0) stringResource(R.string.tbr_no_matches) else stringResource(R.string.tbr_count, count, total),
                style = MaterialTheme.typography.labelLarge)
            Button(enabled = count > 0, onClick = { onEvent(TbrEvent.Draw) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.tbr_spin))
            }
            if (filters.active) TextButton(onClick = { onEvent(TbrEvent.Filter(TbrFilters())) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.clear_filters))
            }
        }
    }
}

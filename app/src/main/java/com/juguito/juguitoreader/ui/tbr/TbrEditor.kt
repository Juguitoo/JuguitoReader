package com.juguito.juguitoreader.ui.tbr

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TbrEditor(entry: TbrEntry, busy: Boolean, error: UiText?, onEvent: (TbrEvent) -> Unit) {
    val dismiss = { onEvent(TbrEvent.Dismiss) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onEvent(TbrEvent.Edit(entry.copy(coverUrl = uri.toString())))
    }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(if (entry.id == 0L) R.string.tbr_add else R.string.tbr_edit),
                style = MaterialTheme.typography.titleLarge, fontFamily = LoraFontFamily)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TbrCover(entry, Modifier.width(64.dp))
                Column {
                    OutlinedButton(enabled = !busy, onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(stringResource(if (entry.coverUrl == null) R.string.add_cover else R.string.change_cover))
                    }
                    if (entry.coverUrl != null) {
                        TextButton(enabled = !busy, onClick = { onEvent(TbrEvent.Edit(entry.copy(coverUrl = null))) }) {
                            Text(stringResource(R.string.tbr_clear_cover))
                        }
                    }
                }
            }
            EntryField(entry.title, R.string.tbr_book_title, busy) { onEvent(TbrEvent.Edit(entry.copy(title = it))) }
            EntryField(entry.author, R.string.tbr_author, busy) { onEvent(TbrEvent.Edit(entry.copy(author = it))) }
            EntryField(entry.series, R.string.tbr_series, busy) { onEvent(TbrEvent.Edit(entry.copy(series = it))) }
            EntryField(entry.genre, R.string.tbr_genre, busy, ImeAction.Done) { onEvent(TbrEvent.Edit(entry.copy(genre = it))) }
            if (error != null) Text(error.asString(), color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = dismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
                Button(onClick = { onEvent(TbrEvent.Save) }, enabled = !busy && entry.title.isNotBlank(),
                    modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@Composable
private fun EntryField(value: String, label: Int, busy: Boolean, action: ImeAction = ImeAction.Next, change: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = change,
        modifier = Modifier.fillMaxWidth(),
        enabled = !busy,
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = action)
    )
}

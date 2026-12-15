package com.juguito.juguitoreader.ui.reader.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.reader.ReaderFont
import com.juguito.juguitoreader.ui.reader.ReaderTheme
import com.juguito.juguitoreader.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderFontSheet(
    selected: ReaderFont,
    theme: ReaderTheme,
    onDismiss: () -> Unit,
    onSelect: (ReaderFont) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.fillMaxWidth().selectableGroup(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.reader_font), fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.reader_font_hint), style = MaterialTheme.typography.bodyMedium)
            }
            items(ReaderFont.entries, key = { it.name }) { font ->
                val active = font == selected
                Surface(shape = MaterialTheme.shapes.large,
                    color = Color(theme.bgColor.toColorInt()), contentColor = Color(theme.textColor.toColorInt()),
                    border = androidx.compose.foundation.BorderStroke(if (active) 2.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) { onSelect(font) }
                        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(font.label), Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            RadioButton(selected = active, onClick = null,
                                colors = RadioButtonDefaults.colors(unselectedColor = LocalContentColor.current))
                        }
                        Text(stringResource(if (font == ReaderFont.ORIGINAL) R.string.reader_font_original_hint
                            else R.string.reader_font_sample), fontFamily = font.previewFamily, fontSize = 16.sp,
                            lineHeight = (16 * font.lineHeight).sp)
                    }
                }
            }
        }
    }
}

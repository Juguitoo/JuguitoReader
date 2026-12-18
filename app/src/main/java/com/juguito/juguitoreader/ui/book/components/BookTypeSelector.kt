package com.juguito.juguitoreader.ui.book.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.theme.accentOnSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookTypeSelector(
    isPhysical: Boolean,
    onTypeSelected: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.format),
            style = MaterialTheme.typography.titleSmall,
            color = accentOnSurface()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isPhysical,
                onClick = { onTypeSelected(false) },
                label = { Text(stringResource(R.string.digital_format)) }
            )
            FilterChip(
                selected = isPhysical,
                onClick = { onTypeSelected(true) },
                label = { Text(stringResource(R.string.physical_book)) }
            )
        }
    }
}

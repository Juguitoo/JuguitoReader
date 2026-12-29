package com.juguito.juguitoreader.ui.registry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.ui.common.toUiText
import com.juguito.juguitoreader.ui.library.components.statusAccent

@Composable
fun RegistryStatusPicker(status: BookStatus, onStatusSelected: (BookStatus) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.padding(horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.DropdownList) { expanded = true }
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusDot(status)
            Text(
                status.toUiText().asString(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface
            )
            Icon(Icons.Default.ArrowDropDown, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = colors.surfaceContainer
        ) {
            BookStatus.entries.forEach { statusOption ->
                val current = statusOption == status
                DropdownMenuItem(
                    modifier = Modifier.semantics { selected = current }
                        .then(if (current) Modifier.background(colors.primaryContainer) else Modifier),
                    leadingIcon = { StatusDot(statusOption) },
                    text = {
                        Text(
                            statusOption.toUiText().asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (current) colors.onPrimaryContainer else colors.onSurface,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (current) Icon(Icons.Default.Check, null, tint = colors.onPrimaryContainer)
                    },
                    onClick = {
                        expanded = false
                        if (!current) onStatusSelected(statusOption)
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusDot(status: BookStatus) {
    Spacer(Modifier.size(8.dp).background(statusAccent(status), CircleShape))
}

@Composable
fun RegistryRatingInput(rating: Float, onRatingChanged: (Float) -> Unit) {
    var textValue by remember { mutableStateOf(if (rating == 0f) "" else rating.toString()) }
    var focused by remember { mutableStateOf(false) }
    // Keep an unfinished decimal intact while the repository echoes each valid change.
    LaunchedEffect(rating, focused) {
        if (!focused) textValue = if (rating == 0f) "" else rating.toString()
    }

    val color = MaterialTheme.colorScheme.onSurface

    BasicTextField(
        value = textValue,
        onValueChange = { newValue ->
            val clean = newValue.replace(',', '.')
            val validNumber = clean.toFloatOrNull()?.takeIf {
                it in 0f..10f && clean.all { character -> character.isDigit() || character == '.' }
            }
            if (clean.isEmpty() || clean == "." || validNumber != null || clean.length < textValue.length) {
                textValue = clean
                if (clean.isEmpty()) onRatingChanged(0f)
                else validNumber?.let(onRatingChanged)
            }
        },
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).heightIn(min = 48.dp)
            .onFocusChanged { focused = it.isFocused },
        singleLine = true,
        decorationBox = { innerTextField ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp, horizontal = 8.dp)
            ) {
                if (textValue.isEmpty()) {
                    Text("-", style = MaterialTheme.typography.bodyMedium, color = color)
                }
                innerTextField()
            }
        }
    )
}

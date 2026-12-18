package com.juguito.juguitoreader.ui.common.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun wideWindow(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp >= 600 && config.screenWidthDp > config.screenHeightDp
}

@Composable
internal fun editingInLandscape(): Boolean =
    wideWindow() && WindowInsets.ime.getBottom(LocalDensity.current) > 0

/** Related sections share a scroll in portrait. In wide windows each pane scrolls independently. */
@Composable
internal fun AdaptiveSections(
    modifier: Modifier = Modifier,
    spacing: Dp = 20.dp,
    inset: Dp = 20.dp,
    divider: Boolean = false,
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val minimum = if (LocalDensity.current.fontScale > 1.3f) 360.dp else 304.dp
        val arrangement = Arrangement.spacedBy(spacing)
        if (wideWindow() && maxWidth >= minimum * 2) {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(inset),
                    verticalArrangement = arrangement,
                    content = first
                )
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(inset),
                    verticalArrangement = arrangement,
                    content = second
                )
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(inset),
                verticalArrangement = arrangement
            ) {
                first()
                if (divider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                second()
            }
        }
    }
}

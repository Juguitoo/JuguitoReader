package com.juguito.juguitoreader.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppRegistration
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.common.components.wideWindow
import com.juguito.juguitoreader.ui.theme.accentOnSurface
import com.juguito.juguitoreader.ui.theme.chromeNavInactiveColor

internal fun shouldShowNavigationBar(route: String?): Boolean {
    return route != null && (route == "home" ||
            route == "tbr" ||
            route == "registry" ||
            route == "statistics" ||
            route.matchesTopLevel("library"))
}

private fun String?.matchesTopLevel(route: String): Boolean {
    return this != null && (this == route || this.startsWith("$route?"))
}

internal fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.id) {
            inclusive = false
        }
        launchSingleTop = true
    }
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
internal fun JuguitoNavigationBar(
    currentRoute: String?,
    onHomeClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onTbrClick: () -> Unit,
    onRegistryClick: () -> Unit,
    onStatsClick: () -> Unit,
) {
    val tabs = listOf(
        NavTab("home", stringResource(R.string.home_label), Icons.Default.Home, onHomeClick),
        NavTab("library", stringResource(R.string.library_label), Icons.Default.AutoStories, onLibraryClick),
        NavTab("tbr", stringResource(R.string.tbr_label), Icons.Default.Bookmarks, onTbrClick),
        NavTab("registry", stringResource(R.string.registry_label), Icons.Default.AppRegistration, onRegistryClick),
        NavTab("statistics", stringResource(R.string.stats), Icons.Default.BarChart, onStatsClick)
    )
    if (wideWindow()) {
        Column(
            Modifier.fillMaxHeight().safeDrawingPadding().width(64.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute.matchesTopLevel(tab.route)
                JuguitoNavigationBarItem(selected, tab.icon, tab.label, tab.onClick,
                    showLabel = false,
                    modifier = Modifier.fillMaxWidth().background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.background,
                        MaterialTheme.shapes.large
                    )
                )
            }
        }
        return
    }
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            BoxWithConstraints(
                Modifier.fillMaxWidth().windowInsetsPadding(NavigationBarDefaults.windowInsets)
            ) {

                val measurer = rememberTextMeasurer()
                val style = MaterialTheme.typography.labelMedium
                val widths = tabs.map { tab ->
                    val textWidth = measurer.measure(tab.label, style, maxLines = 1).size.width
                    with(LocalDensity.current) { (textWidth.toDp() + 8.dp).coerceAtLeast(48.dp) }
                }
                val required = widths.reduce { total, width -> total + width }
                val compact = required > maxWidth
                val available = maxWidth
                val others = tabs.size - 1
                val activeWidth = (available - 48.dp * others).coerceIn(48.dp, (available * 0.4f).coerceAtLeast(48.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = currentRoute.matchesTopLevel(tab.route)
                        // Leave more room for long labels while keeping all five targets reachable.
                        val width = when {
                            compact && selected -> activeWidth
                            compact -> (available - activeWidth) / others
                            else -> widths[index] + (available - required) / tabs.size
                        }
                        JuguitoNavigationBarItem(selected, tab.icon, tab.label, tab.onClick,
                            showLabel = !compact || selected, modifier = Modifier.weight(width.value.coerceAtLeast(1f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun JuguitoNavigationBarItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    showLabel: Boolean,
    modifier: Modifier,
) {
    val color = if (selected && !showLabel) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else if (selected) {
        accentOnSurface()
    } else {
        chromeNavInactiveColor()
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (showLabel) null else label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        if (showLabel) Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

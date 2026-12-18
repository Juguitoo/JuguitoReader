package com.juguito.juguitoreader.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Row
import com.juguito.juguitoreader.ui.common.components.wideWindow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.ui.common.components.ErrorView
import com.juguito.juguitoreader.ui.common.components.JuguitoTopBar
import com.juguito.juguitoreader.ui.stats.components.FinishedBooksRow
import com.juguito.juguitoreader.ui.stats.components.StatsHeatmap
import com.juguito.juguitoreader.ui.stats.components.StatsInsights
import com.juguito.juguitoreader.ui.stats.components.StatsMetricGrid
import com.juguito.juguitoreader.ui.stats.components.StatsMinutesChart
import com.juguito.juguitoreader.ui.stats.components.StatsPeriodPager
import com.juguito.juguitoreader.ui.stats.components.StatsPeriodSelector
import com.juguito.juguitoreader.ui.theme.LoraFontFamily
import java.time.LocalDate

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    onNavigateToBookDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onViewFinishedBooks: () -> Unit = {},
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    StatsContent(
        modifier = modifier,
        state = state,
        onEvent = viewModel::onEvent,
        onNavigateToBookDetail = onNavigateToBookDetail,
        onNavigateToSettings = onNavigateToSettings,
        onViewFinishedBooks = onViewFinishedBooks
    )
}

@Composable
fun StatsContent(
    modifier: Modifier = Modifier,
    state: StatsUiState,
    onEvent: (StatsEvent) -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onViewFinishedBooks: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            JuguitoTopBar(
                title = {
                    Text(
                        text = stringResource(R.string.stats),
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    IconButton(
                        onClick = { onNavigateToSettings() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings_label)
                        )
                    }
                }
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (state) {
                StatsUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                is StatsUiState.Error -> ErrorView(
                    message = state.message.asString(),
                    onRetry = { onEvent(StatsEvent.OnRetry) },
                )
                StatsUiState.Empty -> ErrorView(
                    message = stringResource(R.string.stats_time_from_reader),
                    onRetry = { onEvent(StatsEvent.OnRetry) },
                    title = stringResource(R.string.stats),
                )
                is StatsUiState.Success -> StatsSuccess(
                    state = state,
                    onEvent = onEvent,
                    onNavigateToBookDetail = onNavigateToBookDetail,
                    onViewFinishedBooks = onViewFinishedBooks,
                )
            }
        }
    }
}

@Composable
private fun StatsSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun StatsSuccess(
    state: StatsUiState.Success,
    onEvent: (StatsEvent) -> Unit,
    onNavigateToBookDetail: (Int) -> Unit,
    onViewFinishedBooks: () -> Unit,
) {
    val summary: LazyListScope.() -> Unit = {
        item {
            StatsPeriodSelector(
                selected = state.selectedPeriod,
                onSelect = { onEvent(StatsEvent.OnSelectPeriod(it)) },
            )
        }
        item {
            StatsPeriodPager(
                period = state.selectedPeriod,
                anchor = state.anchor,
                canGoForward = state.canGoForward,
                onPrevious = { onEvent(StatsEvent.OnPreviousPeriod) },
                onNext = { onEvent(StatsEvent.OnNextPeriod) },
            )
        }
        item { StatsMetricGrid(stats = state.stats) }
    }
    val details: LazyListScope.() -> Unit = {
        item {
            StatsMinutesChart(
                period = state.selectedPeriod,
                buckets = state.stats.readingMinutes,
                totalMinutes = state.stats.readingTimeComparison.currentMinutes,
            )
        }
        item { StatsSectionDivider() }
        item {
            StatsHeatmap(
                month = state.heatmapMonth,
                weights = state.heatmapDays,
                today = LocalDate.now(),
                streak = state.stats.readingStreak,
                bestStreak = state.stats.bestReadingStreak,
            )
        }
        item {
            FinishedBooksRow(
                books = state.stats.finishedInPeriod,
                onBookClick = onNavigateToBookDetail,
                onViewAll = onViewFinishedBooks,
            )
        }
        item {
            StatsInsights(stats = state.stats)
        }
        if (state.stats.readingTimeComparison.currentMinutes == 0) {
            item {
                Text(
                    text = stringResource(R.string.stats_time_from_reader),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (wideWindow() && maxWidth >= 700.dp) {
            Row(Modifier.fillMaxSize()) {
                StatsList(Modifier.weight(0.46f), summary)
                StatsList(Modifier.weight(0.54f), details)
            }
        } else {
            StatsList(Modifier.widthIn(max = 640.dp)) {
                summary()
                item { StatsSectionDivider() }
                details()
            }
        }
    }
}

@Composable
private fun StatsList(modifier: Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

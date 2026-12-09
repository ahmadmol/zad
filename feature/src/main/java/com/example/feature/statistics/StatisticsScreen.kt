package com.example.feature.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.component.IhsanContentCard
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.azkar.domain.model.DailyStat
import com.example.feature.statistics.presentation.StatisticsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    state: StatisticsUiState,
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            IhsanTopBar(
                title = stringResource(R.string.stats_title),
                style = IhsanTopBarStyle.Surface,
                onNavigateBack = onBack
            )
        }
    ) { padding ->
        when {
            state.isLoading -> {
                IhsanLoadingState(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    message = stringResource(R.string.common_loading)
                )
            }
            state.error != null -> {
                IhsanErrorState(
                    title = stringResource(R.string.statistics_load_error),
                    message = null,
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    retryLabel = stringResource(R.string.common_retry),
                    onRetry = onRetry
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(IhsanTheme.dimens.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(IhsanTheme.dimens.sectionSpacing)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(IhsanTheme.dimens.radiusLarge),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(IhsanTheme.spacing.medium)) {
                                Text(
                                    stringResource(R.string.total_daily_count),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(
                                        R.string.statistics_total_count_value,
                                        state.summary.totalDailyCount
                                    ),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = IhsanTheme.colors.accentContent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    item { IhsanContentCard {
                        Text(stringResource(R.string.chart_title), style = MaterialTheme.typography.titleMedium)
                        if (state.last7DaysStats.isNotEmpty()) {
                            DailyProgressChart(stats = state.last7DaysStats)
                        } else {
                            Text(stringResource(R.string.statistics_empty_body),
                                style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                        }
                    } }

                    item {
                        Text(
                            stringResource(R.string.daily_details_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    if (state.isEmpty) {
                        item {
                            Text(stringResource(R.string.statistics_empty_title),
                                style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                        }
                    }

                    items(state.dailyItems, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = IhsanTheme.spacing.small),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(start = IhsanTheme.spacing.small)
                            ) {
                                Text("${item.dailyProgress}", modifier = Modifier.padding(4.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }
}

@Composable
fun DailyProgressChart(stats: List<DailyStat>) {
    val maxCount = (stats.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
    val barColor = IhsanTheme.colors.accentContent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        stats.sortedBy { it.date }.forEach { stat ->
            val fraction = (stat.totalCount.toFloat() / maxCount).coerceIn(0f, 1f)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {
                contentDescription = "${stat.date}، ${stat.totalCount}"
            }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(100.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth(.58f).height((100.dp * fraction).coerceAtLeast(2.dp))
                        .background(if (fraction > 0f) barColor else IhsanTheme.colors.borderSubtle, RoundedCornerShape(6.dp)))
                }
                Text(stat.date.takeLast(2), style = MaterialTheme.typography.labelMedium,
                    color = IhsanTheme.colors.textSecondary)
            }
        }
    }
}

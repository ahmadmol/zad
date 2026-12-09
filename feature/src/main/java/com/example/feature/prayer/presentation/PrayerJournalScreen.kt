package com.example.feature.prayer.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.prayer.domain.model.ManualPrayerStatus
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun PrayerJournalScreen(onBack: () -> Unit, viewModel: ManualPrayerTrackerViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dateText by rememberSaveable { mutableStateOf(state.date.toString()) }
    var dateError by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.date) { dateText = state.date.toString() }
    Scaffold(topBar = { IhsanTopBar(stringResource(R.string.ui_prayer_journal_screen_3d293150), onNavigateBack = onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(stringResource(R.string.ui_prayer_journal_screen_3d3ef94f), color = IhsanTheme.colors.textSecondary) }
            item { IhsanContentCard {
                OutlinedTextField(dateText, { dateText = it; dateError = false }, label = { Text(stringResource(R.string.ui_prayer_journal_screen_ba08beaf)) }, isError = dateError, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (dateError) Text(stringResource(R.string.ui_prayer_journal_screen_c4b67ec4), color = MaterialTheme.colorScheme.error)
                IhsanSecondaryButton(onClick = {
                    val date = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
                    if (date == null || date > LocalDate.now()) dateError = true else viewModel.selectDate(date)
                }, enabled = !state.busy) { Text(stringResource(R.string.ui_prayer_journal_screen_07afa1a7)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { viewModel.selectDate(state.date.minusDays(1)) }, enabled = !state.busy, colors = com.example.designsystem.theme.ihsanTextButtonColors()) { Text(stringResource(R.string.ui_prayer_journal_screen_cb8c2cd8)) }
                    TextButton(onClick = { viewModel.selectDate(state.date.plusDays(1)) }, enabled = state.date < LocalDate.now() && !state.busy, colors = com.example.designsystem.theme.ihsanTextButtonColors()) { Text(stringResource(R.string.ui_prayer_journal_screen_0cfc5f4d)) }
                }
            } }
            if (state.loading) item { IhsanLoadingState() }
            state.error?.let { error -> item { IhsanErrorState(stringResource(R.string.ui_prayer_journal_screen_a210da0d), message = error, retryLabel = "إعادة المحاولة", onRetry = viewModel::retry) } }
            if (!state.loading && state.error == null) item(key = "prayer_journal_table") {
                IhsanContentCard {
                    Text(
                        stringResource(R.string.prayer_journal_progress, state.performedCount, state.trackable.size),
                        style = MaterialTheme.typography.titleMedium
                    )
                    LinearProgressIndicator(progress = { state.performedCount / state.trackable.size.coerceAtLeast(1).toFloat() },
                        modifier = Modifier.fillMaxWidth())
                    state.trackable.forEachIndexed { index, prayer ->
                        if (index > 0) HorizontalDivider()
                        PrayerJournalRow(prayer.arabic, state.logs[prayer], !state.busy) {
                            viewModel.setStatus(prayer, it)
                        }
                    }
                }
            }
            if (!state.loading && state.error == null) item { IhsanContentCard {
                Text(stringResource(R.string.ui_prayer_journal_screen_c0c94db4), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.ui_prayer_journal_screen_45f1a83a, state.stats.performedThisWeek, state.stats.loggedThisWeek))
                Text(stringResource(R.string.ui_prayer_journal_screen_3314e587, state.stats.daysWithAnyLog, state.stats.performedLastWeek), color = IhsanTheme.colors.textSecondary)
                Text(stringResource(R.string.ui_prayer_journal_screen_9d11f269), style = MaterialTheme.typography.bodySmall)
            } }
            if (!state.loading && state.error == null) {
                item { IhsanContentCard {
                    Text(stringResource(R.string.ui_prayer_journal_screen_364208ae, state.date.monthValue, state.date.year), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.ui_prayer_journal_screen_63a0bad1, state.month.performed, state.month.recorded, state.month.unrecorded))
                    Text(stringResource(R.string.ui_prayer_journal_screen_c2fef77a, state.month.explicitlyNotPerformed))
                    IhsanSecondaryButton(onClick = { viewModel.selectDate(state.date.withDayOfMonth(1).minusDays(1)) }, enabled = !state.busy) { Text(stringResource(R.string.ui_prayer_journal_screen_1c63af81)) }
                    val nextMonth = state.date.withDayOfMonth(1).plusMonths(1)
                    IhsanSecondaryButton(onClick = { viewModel.selectDate(minOf(nextMonth, LocalDate.now())) }, enabled = !state.busy && nextMonth <= LocalDate.now()) { Text(stringResource(R.string.ui_prayer_journal_screen_0c6938f8)) }
                } }
                state.month.days.forEach { day -> item(key = "day:${day.date}") { IhsanContentCard {
                    Text(stringResource(R.string.ui_prayer_journal_screen_fa6f276d, day.date, day.loggedCount, day.performedCount, day.unloggedCount))
                    IhsanSecondaryButton(onClick = { viewModel.selectDate(day.date) }, enabled = !state.busy) { Text(stringResource(R.string.ui_prayer_journal_screen_548e7f0a)) }
                } } }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
}

@Composable
private fun PrayerJournalRow(prayer: String, status: ManualPrayerStatus?, enabled: Boolean, onChange: (ManualPrayerStatus?) -> Unit) {
    var showMore by remember { mutableStateOf(false) }
    val label = when (status) {
        ManualPrayerStatus.PERFORMED -> R.string.ui_prayer_journal_screen_d59cdaf1
        ManualPrayerStatus.LATE -> R.string.ui_prayer_journal_screen_1279a72a
        ManualPrayerStatus.NOT_PERFORMED -> R.string.ui_prayer_journal_screen_82012b58
        null -> R.string.ui_prayer_journal_screen_1d62e834
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(prayer, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(label), color = IhsanTheme.colors.textSecondary, style = MaterialTheme.typography.labelMedium)
            Box {
                IconButton(onClick = { showMore = true }, enabled = enabled) {
                    Icon(Icons.Default.MoreVert, stringResource(R.string.ui_prayer_journal_screen_e1d66f4a))
                }
                DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.ui_prayer_journal_screen_1279a72a)) },
                        onClick = { showMore = false; onChange(ManualPrayerStatus.LATE) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.prayer_journal_clear)) },
                        enabled = status != null, onClick = { showMore = false; onChange(null) })
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = status == ManualPrayerStatus.PERFORMED,
                onClick = { onChange(ManualPrayerStatus.PERFORMED) }, enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                label = { Text(stringResource(R.string.ui_prayer_journal_screen_d59cdaf1)) })
            FilterChip(selected = status == ManualPrayerStatus.NOT_PERFORMED,
                onClick = { onChange(ManualPrayerStatus.NOT_PERFORMED) }, enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                label = { Text(stringResource(R.string.ui_prayer_journal_screen_82012b58)) })
        }
    }
}

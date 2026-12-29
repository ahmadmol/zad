package com.example.feature.prayer.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanBentoProgress
import com.example.designsystem.component.IhsanContentCard
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.core.util.rememberCurrentDate
import com.example.feature.prayer.domain.model.ManualPrayerStatus
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.statistics.domain.PrayerMonthStats
import org.koin.androidx.compose.koinViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val JournalLocale = Locale.forLanguageTag("ar")
private val JournalDateFormat = DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", JournalLocale)
private val JournalMonthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", JournalLocale)
private const val MILLIS_IN_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerJournalScreen(onBack: () -> Unit, viewModel: ManualPrayerTrackerViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today by rememberCurrentDate()
    var showMonth by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(showMonth) { listState.scrollToItem(0) }

    Scaffold(topBar = {
        IhsanTopBar(stringResource(R.string.prayer_journal_title), onNavigateBack = onBack)
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = if (showMonth) 1 else 0) {
                Tab(!showMonth, onClick = { showMonth = false }, text = {
                    Text(stringResource(R.string.prayer_journal_day_tab))
                })
                Tab(showMonth, onClick = { showMonth = true }, text = {
                    Text(stringResource(R.string.prayer_journal_month_tab))
                })
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PrayerJournalDateBar(
                        date = state.date,
                        today = today,
                        showMonth = showMonth,
                        enabled = !state.busy,
                        onSelect = viewModel::selectDate,
                        onPick = { showDatePicker = true }
                    )
                }
                state.error?.let { error ->
                    item {
                        IhsanErrorState(
                            stringResource(R.string.ui_prayer_journal_screen_a210da0d),
                            message = error,
                            retryLabel = stringResource(R.string.home_retry),
                            onRetry = viewModel::retry
                        )
                    }
                }
                when {
                    state.loading -> item { IhsanLoadingState() }
                    state.dataReady && showMonth -> {
                        item {
                            PrayerJournalMonth(state.month, state.date, !state.busy) { date ->
                                viewModel.selectDate(date)
                                showMonth = false
                            }
                        }
                        item {
                            IhsanContentCard {
                                val stats = state.stats
                                Text(stringResource(R.string.prayer_journal_week), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.ui_prayer_journal_screen_45f1a83a, stats.performedThisWeek, stats.loggedThisWeek))
                                Text(
                                    stringResource(R.string.ui_prayer_journal_screen_3314e587, stats.daysWithAnyLog, stats.performedLastWeek),
                                    color = IhsanTheme.colors.textSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    state.dataReady -> item {
                        PrayerJournalDay(state, viewModel::setStatus)
                    }
                }
            }
        }
    }
    if (showDatePicker) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = state.date.toEpochDay() * MILLIS_IN_DAY,
            yearRange = minOf(1900, state.date.year)..maxOf(today.year, state.date.year),
            selectableDates = remember(today) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        utcTimeMillis <= today.toEpochDay() * MILLIS_IN_DAY
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { viewModel.selectDate(LocalDate.ofEpochDay(it / MILLIS_IN_DAY)) }
                    showDatePicker = false
                }, enabled = picker.selectedDateMillis != null, colors = ihsanTextButtonColors()) {
                    Text(stringResource(R.string.ui_prayer_journal_screen_07afa1a7))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }, colors = ihsanTextButtonColors()) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        ) {
            DatePicker(
                picker,
                title = {
                    Text(
                        stringResource(R.string.prayer_journal_choose_date),
                        Modifier.padding(start = 24.dp, top = 16.dp),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }
    }
}

@Composable
private fun PrayerJournalDateBar(
    date: LocalDate,
    today: LocalDate,
    showMonth: Boolean,
    enabled: Boolean,
    onSelect: (LocalDate) -> Unit,
    onPick: () -> Unit
) {
    val first = date.withDayOfMonth(1)
    val previous = if (showMonth) first.minusMonths(1) else date.minusDays(1)
    val next = if (showMonth) first.plusMonths(1) else date.plusDays(1)
    IhsanContentCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onSelect(previous) }, enabled = enabled) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    stringResource(if (showMonth) R.string.ui_prayer_journal_screen_1c63af81 else R.string.ui_prayer_journal_screen_cb8c2cd8)
                )
            }
            TextButton(
                onClick = onPick,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                colors = ihsanTextButtonColors()
            ) {
                Icon(Icons.Outlined.CalendarMonth, stringResource(R.string.prayer_journal_choose_date), Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(date.format(if (showMonth) JournalMonthFormat else JournalDateFormat), textAlign = TextAlign.Center)
            }
            IconButton(onClick = { onSelect(next) }, enabled = enabled && next <= today) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    stringResource(if (showMonth) R.string.ui_prayer_journal_screen_0c6938f8 else R.string.ui_prayer_journal_screen_0cfc5f4d)
                )
            }
        }
        if (date != today) {
            TextButton(onClick = { onSelect(today) }, enabled = enabled, modifier = Modifier.align(Alignment.CenterHorizontally),
                colors = ihsanTextButtonColors()) {
                Text(stringResource(R.string.calendar_go_to_today))
            }
        } else if (!showMonth) {
            Text(
                stringResource(R.string.prayer_journal_today),
                Modifier.align(Alignment.CenterHorizontally),
                color = IhsanTheme.colors.textSecondary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun PrayerJournalDay(state: ManualPrayerTrackerUiState, onChange: (PrayerName, ManualPrayerStatus?) -> Unit) {
    IhsanContentCard {
        Text(
            stringResource(R.string.prayer_journal_progress, state.performedCount, state.trackable.size),
            style = MaterialTheme.typography.titleLarge
        )
        IhsanBentoProgress(state.performedCount / state.trackable.size.coerceAtLeast(1).toFloat(), Modifier.fillMaxWidth())
        Column {
            state.trackable.forEachIndexed { index, prayer ->
                if (index > 0) HorizontalDivider(color = IhsanTheme.colors.divider)
                PrayerJournalRow(prayer.arabic, state.logs[prayer], !state.busy) { onChange(prayer, it) }
            }
        }
        Text(
            stringResource(R.string.ui_prayer_journal_screen_3d3ef94f),
            style = MaterialTheme.typography.bodySmall,
            color = IhsanTheme.colors.textSecondary
        )
    }
}

@Composable
private fun PrayerJournalRow(prayer: String, status: ManualPrayerStatus?, enabled: Boolean, onChange: (ManualPrayerStatus?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(onClick = { expanded = true }, enabled = enabled, shape = MaterialTheme.shapes.medium,
            color = IhsanTheme.colors.surfaceElevated) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(prayerStatusIcon(status), null, tint = prayerStatusColor(status))
                Column(Modifier.weight(1f)) {
                    Text(prayer, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(prayerStatusLabel(status)), style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.textSecondary)
                }
                Icon(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.ui_prayer_journal_screen_e1d66f4a),
                    tint = IhsanTheme.colors.accentContent)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ManualPrayerStatus.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(prayerStatusLabel(option))) },
                    leadingIcon = { Icon(prayerStatusIcon(option), null, tint = prayerStatusColor(option)) },
                    modifier = Modifier.semantics { selected = status == option },
                    enabled = enabled,
                    onClick = { expanded = false; onChange(option) }
                )
            }
            if (status != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.prayer_journal_clear)) },
                    enabled = enabled,
                    onClick = { expanded = false; onChange(null) }
                )
            }
        }
    }
}

@Composable
private fun PrayerJournalMonth(month: PrayerMonthStats, selectedDate: LocalDate, enabled: Boolean, onSelect: (LocalDate) -> Unit) {
    IhsanContentCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrayerJournalMetric(month.performed, R.string.ui_prayer_journal_screen_d59cdaf1, Modifier.weight(1f))
            PrayerJournalMetric(month.recorded, R.string.prayer_journal_recorded, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrayerJournalMetric(month.explicitlyNotPerformed, R.string.prayer_journal_not_performed, Modifier.weight(1f))
            PrayerJournalMetric(month.unrecorded, R.string.prayer_journal_unrecorded, Modifier.weight(1f))
        }
        if (month.days.isNotEmpty()) {
            PrayerJournalMonthGrid(month, selectedDate, enabled, onSelect)
            Text(
                stringResource(R.string.prayer_journal_month_day),
                style = MaterialTheme.typography.bodySmall,
                color = IhsanTheme.colors.textSecondary
            )
        }
    }
}

@Composable
private fun PrayerJournalMetric(count: Int, label: Int, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = IhsanTheme.colors.surfaceMint) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), style = MaterialTheme.typography.titleLarge, color = IhsanTheme.colors.textPrimary)
            Text(stringResource(label), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = IhsanTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun PrayerJournalMonthGrid(month: PrayerMonthStats, selectedDate: LocalDate, enabled: Boolean, onSelect: (LocalDate) -> Unit) {
    val first = month.days.first().date
    val start = (first.dayOfWeek.value + 1) % 7
    val cells = (List(start) { null } + month.days).chunked(7)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = if (fontScale > 1.3f) maxOf(maxWidth, 294.dp * fontScale) else maxWidth
        Column(Modifier.horizontalScroll(rememberScrollState()).width(width)) {
            Row(Modifier.fillMaxWidth()) {
                (listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) + DayOfWeek.entries.take(5)).forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.NARROW, JournalLocale),
                        Modifier.weight(1f).padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = IhsanTheme.colors.textSecondary
                    )
                }
            }
            cells.forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val active = day.date == selectedDate
                            val description = stringResource(
                                R.string.prayer_journal_day_description, day.date.format(JournalDateFormat), day.loggedCount, day.performedCount
                            )
                            Surface(
                                onClick = { onSelect(day.date) },
                                enabled = enabled,
                                modifier = Modifier.weight(1f).padding(1.dp).heightIn(min = 48.dp)
                                    .semantics { contentDescription = description; selected = active },
                                color = if (day.loggedCount > 0) IhsanTheme.colors.surfaceMint else IhsanTheme.colors.surfaceElevated,
                                contentColor = IhsanTheme.colors.textPrimary,
                                border = if (active) BorderStroke(1.dp, IhsanTheme.colors.accentContent) else null,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Column(
                                    Modifier.padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        if (day.loggedCount > 0) day.loggedCount.toString() else "·",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IhsanTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

internal fun prayerStatusLabel(status: ManualPrayerStatus?): Int = when (status) {
    ManualPrayerStatus.PERFORMED -> R.string.ui_prayer_journal_screen_d59cdaf1
    ManualPrayerStatus.LATE -> R.string.ui_prayer_journal_screen_1279a72a
    ManualPrayerStatus.NOT_PERFORMED -> R.string.prayer_journal_not_performed
    null -> R.string.ui_prayer_journal_screen_1d62e834
}

internal fun prayerStatusIcon(status: ManualPrayerStatus?) = when (status) {
    ManualPrayerStatus.PERFORMED -> Icons.Outlined.CheckCircle
    ManualPrayerStatus.LATE -> Icons.Outlined.Schedule
    ManualPrayerStatus.NOT_PERFORMED -> Icons.Outlined.HighlightOff
    null -> Icons.Outlined.RadioButtonUnchecked
}

@Composable
internal fun prayerStatusColor(status: ManualPrayerStatus?) = when (status) {
    ManualPrayerStatus.PERFORMED -> IhsanTheme.colors.accentContent
    ManualPrayerStatus.LATE -> IhsanTheme.colors.goldContent
    ManualPrayerStatus.NOT_PERFORMED -> MaterialTheme.colorScheme.error
    null -> IhsanTheme.colors.textSecondary
}

package com.example.feature.ramadan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.feature.R
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.core.util.HijriDateProvider
import com.example.feature.core.util.rememberCurrentDate
import com.example.feature.fasting.domain.FastingStatus
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.presentation.PrayerTimeFormatter
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoField
import java.util.Locale

@Composable
fun RamadanScreen(
    onBack: () -> Unit,
    onPrayer: () -> Unit,
    onQuran: () -> Unit,
    onReadingPlan: () -> Unit,
    onAzkar: () -> Unit,
    onDuas: () -> Unit,
    onFasting: () -> Unit,
    onCalendar: () -> Unit,
    viewModel: RamadanViewModel = koinViewModel(),
    onRetryLocation: (() -> Unit) -> Unit = { it() }
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today by rememberCurrentDate()
    val hijriDate = remember(today, state.preferencesLoading, state.preferencesError, state.offset) {
        if (state.preferencesLoading || state.preferencesError != null) null
        else runCatching { HijriDateProvider().date(today, state.offset) }.getOrNull()
    }
    val prayerZone = state.day?.timeZoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() }
        ?: ZoneId.systemDefault()
    val prayer = RamadanSummary.prayer(state.day, state.location, LocalDate.now(prayerZone), prayerZone)

    Scaffold(topBar = {
        IhsanTopBar(stringResource(R.string.ui_ramadan_screen_e926b39b), onNavigateBack = onBack)
    }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "ramadan_date") {
                IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, contentPadding = 20.dp) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val dateText = hijriDate?.let { HijriDateProvider.format(it) }
                                ?: stringResource(if (state.preferencesLoading) R.string.home_section_loading else R.string.ui_ramadan_screen_e0578dbd)
                            Text(dateText, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                stringResource(
                                    if (hijriDate?.get(ChronoField.MONTH_OF_YEAR) == 9) R.string.ramadan_calculated_date
                                    else R.string.ramadan_official_date
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = IhsanTheme.colors.onBrandMuted
                            )
                        }
                        IhsanIconContainer(Icons.Outlined.NightsStay, color = IhsanTheme.colors.goldOnBrand)
                    }
                    Spacer(Modifier.height(8.dp))
                    IhsanButton(
                        onCalendar,
                        containerColor = IhsanTheme.colors.brandElevated,
                        contentColor = IhsanTheme.colors.onBrand
                    ) { Text(stringResource(R.string.ui_ramadan_screen_a7e3c580)) }
                }
            }
            item(key = "ramadan_times") {
                RamadanTimesCard(prayer, state.prayerBusy, state.prayerError, onPrayer) {
                    onRetryLocation(viewModel::refreshPrayer)
                }
            }
            item(key = "ramadan_fasting") {
                IhsanContentCard {
                    RamadanSectionTitle(R.string.ui_ramadan_screen_8af19705, Icons.Outlined.EventAvailable)
                    val error = state.fastingError
                    when {
                        state.fastingLoading -> IhsanLoadingState()
                        error != null -> IhsanErrorState(
                            stringResource(R.string.ui_ramadan_screen_37b7fcf8),
                            message = error, onRetry = viewModel::reloadData
                        )
                        else -> {
                            val recordedDays = state.fasting.filter { it.date <= today }
                            val fasted = recordedDays.count { it.status == FastingStatus.FASTED }
                            Text(
                                if (recordedDays.isEmpty()) stringResource(R.string.ramadan_fasting_empty)
                                else stringResource(R.string.ramadan_fasting_total, fasted, recordedDays.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = IhsanTheme.colors.textSecondary
                            )
                        }
                    }
                    IhsanPrimaryButton(onFasting, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ramadan_open_fasting))
                    }
                }
            }
            item(key = "ramadan_reading") {
                IhsanContentCard {
                    RamadanSectionTitle(R.string.ui_ramadan_screen_7d0217e2, Icons.AutoMirrored.Outlined.MenuBook)
                    val error = state.readingError
                    val plan = state.plan
                    when {
                        state.readingLoading -> IhsanLoadingState()
                        error != null -> IhsanErrorState(
                            stringResource(R.string.ui_ramadan_screen_042277b0),
                            message = error, onRetry = viewModel::reloadData
                        )
                        plan == null -> Text(
                            stringResource(R.string.ui_ramadan_screen_5d939941),
                            color = IhsanTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        else -> {
                            val confirmed = RamadanSummary.confirmedPages(plan, state.pages)
                            Text(stringResource(R.string.ramadan_reading_progress, confirmed, plan.pageCount))
                            IhsanBentoProgress(confirmed.toFloat() / plan.pageCount)
                            Text(
                                stringResource(
                                    R.string.ui_ramadan_screen_840bee03,
                                    plan.firstPage, plan.lastPage, LocalDate.ofEpochDay(plan.dueEpochDay)
                                ),
                                color = IhsanTheme.colors.textSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    IhsanSecondaryButton(onReadingPlan, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ui_ramadan_screen_1e71c458))
                    }
                }
            }
            item(key = "ramadan_services") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IhsanActionCard(stringResource(R.string.polish_service_quran), "", Icons.AutoMirrored.Outlined.MenuBook, onQuran)
                    IhsanActionCard(stringResource(R.string.polish_service_azkar), "", Icons.Outlined.FavoriteBorder, onAzkar)
                    IhsanActionCard(stringResource(R.string.polish_service_dua), "", Icons.Outlined.BookmarkBorder, onDuas)
                }
            }
            item(key = "ramadan_settings") {
                IhsanContentCard {
                    if (state.preferencesLoading) IhsanLoadingState()
                    state.preferencesError?.let {
                        IhsanErrorState(
                            stringResource(R.string.ui_ramadan_screen_423344fd),
                            message = it, onRetry = viewModel::reloadData
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            state.highlight,
                            role = Role.Switch,
                            enabled = !state.preferencesLoading && !state.preferencesBusy && state.preferencesError == null,
                            onValueChange = viewModel::highlight
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.ramadan_seasonal_setting), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.ramadan_seasonal_setting_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = IhsanTheme.colors.textSecondary
                            )
                        }
                        IhsanSwitch(state.highlight, onCheckedChange = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun RamadanTimesCard(
    prayer: RamadanPrayerSummary,
    refreshing: Boolean,
    error: String?,
    onPrayer: () -> Unit,
    onRetry: () -> Unit
) {
    IhsanContentCard {
        RamadanSectionTitle(R.string.ramadan_fasting_times, Icons.Outlined.Schedule)
        if (prayer.locationName.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, Modifier.size(16.dp), tint = IhsanTheme.colors.accentContent)
                Text(prayer.locationName, style = MaterialTheme.typography.bodyMedium, color = IhsanTheme.colors.textSecondary)
            }
        }
        if (prayer.loading || refreshing) {
            IhsanLoadingState()
        } else {
            val zone = prayer.zoneId?.let(ZoneId::of)
            if (zone != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RamadanTime(PrayerName.FAJR, prayer.fajrMillis, zone, Modifier.weight(1f))
                    RamadanTime(PrayerName.MAGHRIB, prayer.maghribMillis, zone, Modifier.weight(1f))
                }
            }
            (error ?: prayer.message)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
        }
        if (error != null || prayer.message != null) {
            IhsanSecondaryButton(onRetry, Modifier.fillMaxWidth(), enabled = !refreshing) {
                Text(stringResource(R.string.home_retry))
            }
        } else {
            TextButton(onClick = onRetry, enabled = !refreshing && !prayer.loading,
                modifier = Modifier.fillMaxWidth(), colors = ihsanTextButtonColors()) {
                Text(stringResource(R.string.ramadan_refresh_times))
            }
        }
        TextButton(onClick = onPrayer, modifier = Modifier.fillMaxWidth(), colors = ihsanTextButtonColors()) {
            Text(stringResource(R.string.ui_ramadan_screen_ddf65462))
        }
    }
}

@Composable
private fun RamadanTime(prayer: PrayerName, time: Long?, zone: ZoneId, modifier: Modifier = Modifier) {
    val label = time?.let { PrayerTimeFormatter.format(it, zone, Locale.forLanguageTag("ar")) } ?: "—"
    val fajr = prayer == PrayerName.FAJR
    Surface(
        modifier = modifier,
        color = if (fajr) IhsanTheme.colors.surfaceMint else IhsanTheme.colors.surfaceWarm,
        contentColor = IhsanTheme.colors.textPrimary,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                if (fajr) Icons.Outlined.WbTwilight else Icons.Outlined.NightsStay,
                null, Modifier.size(20.dp),
                tint = if (fajr) IhsanTheme.colors.accentContent else IhsanTheme.colors.goldContent
            )
            Text(prayer.arabic, style = MaterialTheme.typography.labelLarge)
            Text(label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RamadanSectionTitle(title: Int, icon: ImageVector) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        IhsanIconContainer(icon)
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun RamadanHomeEntry(onOpen: () -> Unit) {
    val preferences: UserPreferences = koinInject()
    val flow = remember(preferences) {
        combine(preferences.ramadanHighlightEnabled, preferences.hijriDayOffset) { enabled, offset -> enabled to offset }
            .catch { emit(false to 0) }
    }
    val setting by flow.collectAsStateWithLifecycle(initialValue = false to 0)
    val (enabled, offset) = setting
    val today by rememberCurrentDate()
    val month = remember(today, offset) {
        runCatching { HijriDateProvider().date(today, offset).get(ChronoField.MONTH_OF_YEAR) }.getOrNull()
    }
    // Seasonal: outside Ramadan the hub stays in the services list and leaves the home screen alone.
    if (!RamadanSummary.shouldHighlight(enabled, month)) return
    IhsanBentoTile(
        Modifier.fillMaxWidth(),
        tone = IhsanBentoTone.Gold,
        onClick = onOpen
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IhsanIconContainer(Icons.Outlined.NightsStay, color = IhsanTheme.colors.goldContent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.ui_ramadan_screen_e926b39b), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.ramadan_home_subtitle),
                    color = IhsanTheme.colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = IhsanTheme.colors.goldContent)
        }
    }
}

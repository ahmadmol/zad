package com.example.feature.ramadan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.core.util.*
import com.example.feature.fasting.domain.FastingStatus
import com.example.feature.prayer.presentation.PrayerTimeFormatter
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import java.time.ZoneId
import java.time.temporal.ChronoField
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun RamadanScreen(onBack: () -> Unit, onPrayer: () -> Unit, onQuran: () -> Unit,
    onReadingPlan: () -> Unit, onAzkar: () -> Unit, onDuas: () -> Unit, onFasting: () -> Unit,
    onCalendar: () -> Unit, viewModel: RamadanViewModel=koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today by rememberCurrentDate()
    val prayer=RamadanSummary.prayer(state.day,state.location,today,ZoneId.systemDefault())
    val calculatedMonth=if(state.preferencesLoading || state.preferencesError!=null) null else
        runCatching { HijriDateProvider().date(today,state.offset).get(ChronoField.MONTH_OF_YEAR) }.getOrNull()
    Scaffold(topBar={IhsanTopBar(stringResource(R.string.ui_ramadan_screen_e926b39b),onNavigateBack=onBack)}) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item { IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, 22.dp) {
                Icon(Icons.Default.NightsStay, null, tint = IhsanTheme.colors.goldOnBrand)
                Text(stringResource(R.string.ui_ramadan_screen_66440a35), style = MaterialTheme.typography.headlineSmall)
                Text(currentHijriDateText(), style = MaterialTheme.typography.titleMedium)
                Text(if (calculatedMonth == 9) "رمضان حسب التقويم الهجري المحسوب"
                    else "موعد بداية رمضان يتبع إعلان الرؤية الرسمي.", color = IhsanTheme.colors.onBrandMuted,
                    style = MaterialTheme.typography.bodySmall)
                FilledTonalButton(onClick = onCalendar) { Text(stringResource(R.string.ui_ramadan_screen_a7e3c580)) }
            } }
            item { IhsanContentCard {
                Text(stringResource(R.string.ui_ramadan_screen_340d0832),style=MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.ui_ramadan_screen_3c38666d),style=MaterialTheme.typography.bodySmall)
                if(prayer.loading || state.prayerBusy) IhsanLoadingState()
                if(prayer.locationName.isNotBlank()) Text(prayer.locationName)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("الفجر" to prayer.fajrMillis, "المغرب" to prayer.maghribMillis).forEach { (name, time) ->
                        val label = if (time == null || prayer.zoneId == null) "—"
                        else PrayerTimeFormatter.format(time, ZoneId.of(prayer.zoneId), Locale.forLanguageTag("ar"))
                        Surface(Modifier.weight(1f), color = IhsanTheme.colors.surfaceMint, shape = MaterialTheme.shapes.medium) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(name, style = MaterialTheme.typography.labelLarge)
                                Text(label, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                prayer.message?.let { Text(it) }
                state.prayerError?.let { Text(it,color=MaterialTheme.colorScheme.error) }
                IhsanSecondaryButton(onClick=viewModel::refreshPrayer,enabled=!state.prayerBusy) { Text(stringResource(R.string.ui_ramadan_screen_b1415680)) }
                IhsanSecondaryButton(onClick=onPrayer) { Text(stringResource(R.string.ui_ramadan_screen_ddf65462)) }
            } }
            item { IhsanContentCard {
                Text(stringResource(R.string.ui_ramadan_screen_7d0217e2),style=MaterialTheme.typography.titleLarge)
                when {
                    state.readingLoading -> IhsanLoadingState()
                    state.readingError!=null -> IhsanErrorState(stringResource(R.string.ui_ramadan_screen_042277b0),message=state.readingError!!,onRetry=viewModel::reloadData)
                    state.plan==null -> Text(stringResource(R.string.ui_ramadan_screen_5d939941))
                    else -> {
                        val plan=state.plan!!
                        val confirmed=RamadanSummary.confirmedPages(plan,state.pages)
                        Text("$confirmed من ${plan.pageCount} صفحة مؤكدة يدويًا")
                        LinearProgressIndicator(progress={confirmed.toFloat()/plan.pageCount},modifier=Modifier.fillMaxWidth(),
                            color=IhsanTheme.colors.progressActive,trackColor=IhsanTheme.colors.progressTrack)
                        Text(stringResource(R.string.ui_ramadan_screen_840bee03, plan.firstPage, plan.lastPage, java.time.LocalDate.ofEpochDay(plan.dueEpochDay)))
                    }
                }
                IhsanSecondaryButton(onClick=onReadingPlan) { Text(stringResource(R.string.ui_ramadan_screen_1e71c458)) }
            } }
            item { IhsanContentCard {
                Text(stringResource(R.string.ui_ramadan_screen_8af19705),style=MaterialTheme.typography.titleLarge)
                when {
                    state.fastingLoading -> IhsanLoadingState()
                    state.fastingError!=null -> IhsanErrorState(stringResource(R.string.ui_ramadan_screen_37b7fcf8),message=state.fastingError!!,onRetry=viewModel::reloadData)
                    else -> {
                        val past=state.fasting.filter { it.date<=today }
                        if(past.isEmpty()) Text(stringResource(R.string.ui_ramadan_screen_320274dd))
                        else Text(stringResource(R.string.ui_ramadan_screen_6c576dee, past.count {it.status==FastingStatus.FASTED}, past.size))
                    }
                }
                IhsanSecondaryButton(onClick=onFasting) { Text(stringResource(R.string.ui_ramadan_screen_8d31f778)) }
            } }
            item { IhsanActionCard(title="القرآن الكريم",subtitle=stringResource(R.string.ui_ramadan_screen_5a081267),icon=Icons.AutoMirrored.Filled.MenuBook,onClick=onQuran) }
            item { IhsanActionCard(title="الأذكار",subtitle=stringResource(R.string.ui_ramadan_screen_a2d2bcf4),icon=Icons.Default.Favorite,onClick=onAzkar) }
            item { IhsanActionCard(title="الأدعية",subtitle=stringResource(R.string.ui_ramadan_screen_0cce4a04),icon=Icons.Default.Bookmark,onClick=onDuas) }
            item { IhsanContentCard {
                if(state.preferencesLoading) IhsanLoadingState()
                state.preferencesError?.let { IhsanErrorState(stringResource(R.string.ui_ramadan_screen_423344fd),message=it,onRetry=viewModel::reloadData) }
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(state.highlight,role=Role.Switch,
                    enabled=!state.preferencesLoading && !state.preferencesBusy && state.preferencesError==null,
                    onValueChange=viewModel::highlight),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_ramadan_screen_2b052ba3),Modifier.weight(1f))
                    IhsanSwitch(state.highlight,onCheckedChange=null)
                }
                Text(stringResource(R.string.ui_ramadan_screen_34219608),style=MaterialTheme.typography.bodySmall)
            } }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
}

@Composable
fun RamadanHomeEntry(onOpen: () -> Unit) {
    val preferences: com.example.feature.core.preferences.UserPreferences=koinInject()
    val flow=remember(preferences) {
        combine(preferences.ramadanHighlightEnabled,preferences.hijriDayOffset) { enabled,offset -> enabled to offset }
            .catch { e -> if(e is CancellationException) throw e;emit(false to 0) }
    }
    val setting by flow.collectAsStateWithLifecycle(initialValue=false to 0)
    val today=currentCivilDate()
    val month=runCatching { HijriDateProvider().date(today,setting.second).get(ChronoField.MONTH_OF_YEAR) }.getOrNull()
    if(RamadanSummary.shouldHighlight(setting.first,month)) IhsanActionCard(title=stringResource(R.string.ui_ramadan_screen_e926b39b),
        subtitle=stringResource(R.string.ui_ramadan_screen_dade70e8),icon=Icons.Default.Star,onClick=onOpen)
    else IhsanSecondaryButton(onClick=onOpen) { Text(stringResource(R.string.ui_ramadan_screen_f4a7aae3)) }
}

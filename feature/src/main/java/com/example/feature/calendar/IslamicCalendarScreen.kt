package com.example.feature.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.core.util.HijriDateProvider
import com.example.designsystem.theme.IhsanTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.androidx.compose.koinViewModel
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.res.stringResource
import com.example.feature.R

class IslamicCalendarViewModel(private val preferences: UserPreferences) : ViewModel() {
    private val mutable = MutableStateFlow(CalendarPreferenceState())
    val state = mutable.asStateFlow()
    private var observer: Job? = null
    init { reload() }
    fun reload() {
        observer?.cancel()
        mutable.update { it.copy(loading=true,error=null) }
        observer=viewModelScope.launch {
            preferences.hijriDayOffset.catch { e ->
                if(e is CancellationException) throw e
                mutable.update { it.copy(loading=false,error="تعذر قراءة تفضيل التقويم") }
            }.collect { value -> mutable.update { it.copy(offset=value,loading=false) } }
        }
    }
    fun offset(value: Int) {
        if(mutable.value.busy) return
        mutable.update { it.copy(busy=true,error=null) }
        viewModelScope.launch {
            try { preferences.setHijriDayOffset(value) }
            catch(e: Exception) {
                if(e is CancellationException) throw e
                mutable.update { it.copy(error="تعذر حفظ تعديل التاريخ؛ بقي التفضيل السابق") }
            } finally { mutable.update { it.copy(busy=false) } }
        }
    }
}
data class CalendarPreferenceState(val offset: Int=0,val loading: Boolean=true,val busy: Boolean=false,val error: String?=null)

@Composable
fun IslamicCalendarScreen(onBack: () -> Unit, viewModel: IslamicCalendarViewModel=koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val provider=remember { HijriDateProvider() }
    val today by com.example.feature.core.util.rememberCurrentDate()
    val locale = LocalConfiguration.current.locales[0]
    val civilFormatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    var monthAnchor by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val current = if (state.loading) null else runCatching { provider.date(today, state.offset) }.getOrNull()
    val anchor = runCatching { monthAnchor?.let { HijrahDate.from(java.time.LocalDate.ofEpochDay(it)) } ?: current }.getOrNull()
    val days = remember(anchor,state.offset) { runCatching {
        anchor?.let { provider.month(it.get(ChronoField.YEAR),it.get(ChronoField.MONTH_OF_YEAR),state.offset) }.orEmpty()
    }.getOrDefault(emptyList()) }
    val activeEpoch = selectedDay ?: today.toEpochDay()
    val selected = days.firstOrNull { it.civil.toEpochDay() == activeEpoch }
    Scaffold(topBar={IhsanTopBar(stringResource(R.string.ui_islamic_calendar_screen_e7c5ac9a),onNavigateBack=onBack)}) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if (current != null) item {
                IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, 20.dp) {
                    Text(stringResource(R.string.ui_hijri_month_grid_b76444a3), style = MaterialTheme.typography.labelLarge)
                    Text(HijriDateProvider.format(current), style = MaterialTheme.typography.headlineSmall)
                    Text(today.format(civilFormatter), style = MaterialTheme.typography.bodyMedium, color = IhsanTheme.colors.onBrandMuted)
                }
            }
            if (state.loading) item { IhsanLoadingState() }
            state.error?.let { item { IhsanErrorState(stringResource(R.string.ui_islamic_calendar_screen_04a5acd1),message=it,onRetry=viewModel::reload) } }
            if(!state.loading && anchor!=null && days.isNotEmpty()) {
                item { IhsanContentCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { monthAnchor = anchor.minus(1, ChronoUnit.MONTHS).toEpochDay(); selectedDay = null },
                            enabled = anchor.get(ChronoField.YEAR) > 1300 || anchor.get(ChronoField.MONTH_OF_YEAR) > 1) {
                            Icon(Icons.Default.ChevronRight, stringResource(R.string.ui_islamic_calendar_screen_f533ebab))
                        }
                        Text("${HijriDateProvider.months[anchor.get(ChronoField.MONTH_OF_YEAR) - 1]} ${anchor.get(ChronoField.YEAR)}",
                            Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        IconButton(onClick = { monthAnchor = anchor.plus(1, ChronoUnit.MONTHS).toEpochDay(); selectedDay = null },
                            enabled = anchor.get(ChronoField.YEAR) < 1600 || anchor.get(ChronoField.MONTH_OF_YEAR) < 12) {
                            Icon(Icons.Default.ChevronLeft, stringResource(R.string.ui_islamic_calendar_screen_2fa61978))
                        }
                    }
                    HijriMonthGrid(days, today, activeEpoch) { selectedDay = it }
                    selected?.let { day ->
                        HorizontalDivider()
                        Text(HijriDateProvider.format(day.hijri), style = MaterialTheme.typography.titleMedium)
                        Text(day.civil.format(civilFormatter), color = IhsanTheme.colors.textSecondary)
                    }
                    if (activeEpoch != today.toEpochDay() || monthAnchor != null) {
                        TextButton(onClick = { monthAnchor = null; selectedDay = null }) {
                            Text(stringResource(R.string.calendar_go_to_today))
                        }
                    }
                } }
            }
            item { IhsanContentCard {
                Text(stringResource(R.string.calendar_offset_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.calendar_offset_summary, if (state.offset > 0) "+${state.offset}" else state.offset.toString()),
                    color = IhsanTheme.colors.textSecondary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton(colors=com.example.designsystem.theme.ihsanTextButtonColors(), onClick={viewModel.offset(state.offset-1)},enabled=!state.loading && state.error==null && !state.busy && state.offset > -HijriDateProvider.MAX_LOCAL_OFFSET) { Text(stringResource(R.string.ui_islamic_calendar_screen_d5db6228)) }
                    TextButton(colors=com.example.designsystem.theme.ihsanTextButtonColors(), onClick={viewModel.offset(0)},enabled=!state.loading && state.error==null && !state.busy) { Text(stringResource(R.string.ui_islamic_calendar_screen_634cf279)) }
                    TextButton(colors=com.example.designsystem.theme.ihsanTextButtonColors(), onClick={viewModel.offset(state.offset+1)},enabled=!state.loading && state.error==null && !state.busy && state.offset < HijriDateProvider.MAX_LOCAL_OFFSET) { Text(stringResource(R.string.ui_islamic_calendar_screen_9bb69702)) }
                }
            } }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
}

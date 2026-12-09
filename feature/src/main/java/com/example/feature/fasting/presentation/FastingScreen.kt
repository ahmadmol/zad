package com.example.feature.fasting.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.ui.Alignment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.ihsanTextButtonColors
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.calendar.HijriMonthGrid
import com.example.feature.core.util.HijriDateProvider
import com.example.feature.fasting.domain.*
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun FastingScreen(onBack: () -> Unit, onCalendar: () -> Unit,
    viewModel: FastingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val today by com.example.feature.core.util.rememberCurrentDate()
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    val provider = remember { HijriDateProvider() }
    var anchorDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var editDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var draftType by rememberSaveable { mutableStateOf("") }
    var draftStatus by rememberSaveable { mutableStateOf(FastingStatus.FASTED.name) }
    val listState=androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(today) { if(selectedDay>today.toEpochDay()) selectedDay=today.toEpochDay() }
    LaunchedEffect(state.saved) {
        if(state.saved) { dialog=null;viewModel.acknowledgeSaved() }
    }
    LaunchedEffect(state.error) { if(state.error!=null && dialog==null) listState.animateScrollToItem(0) }
    val selectedDate=LocalDate.ofEpochDay(selectedDay)
    val selected=state.records.firstOrNull { it.date==selectedDate }
    val anchor=runCatching { anchorDay?.let { HijrahDate.from(LocalDate.ofEpochDay(it)) }
        ?: provider.date(today,state.offset) }.getOrNull()
    val days=remember(anchor,state.offset) { runCatching {
        anchor?.let { provider.month(it.get(ChronoField.YEAR),it.get(ChronoField.MONTH_OF_YEAR),state.offset) }.orEmpty()
    }.getOrDefault(emptyList()) }
    val canEdit=state.dataReady && !state.busy
    Scaffold(topBar = {
        IhsanTopBar(stringResource(R.string.ui_fasting_screen_d581a16e), onNavigateBack = onBack, actions = {
            IconButton(onClick = onCalendar) {
                Icon(Icons.Default.CalendarMonth, stringResource(R.string.ui_fasting_screen_19fbcf22))
            }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding),state=listState,contentPadding=PaddingValues(16.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(state.loading) item { IhsanLoadingState() }
            state.error?.let { item { IhsanErrorState(stringResource(R.string.ui_fasting_screen_3f1088da),message=it,onRetry=viewModel::reload) } }
            if(!state.loading && state.error==null && days.isNotEmpty() && anchor!=null) {
                item {
                    IhsanBentoTile(Modifier.fillMaxWidth(), IhsanBentoTone.Brand, 20.dp) {
                        Text(selectedDate.format(dateFormat), style = MaterialTheme.typography.titleLarge)
                        Text(runCatching { HijriDateProvider.format(provider.date(selectedDate, state.offset)) }
                            .getOrDefault("التاريخ الهجري غير متاح"), color = IhsanTheme.colors.onBrandMuted)
                        Text(selected?.label ?: "غير مسجل", style = MaterialTheme.typography.titleMedium)
                        selected?.typeLabel?.takeIf { it.isNotBlank() }?.let { Text(it) }
                        FilledTonalButton(
                            onClick = {
                                editDay = selectedDay
                                draftType = selected?.typeLabel.orEmpty()
                                draftStatus = selected?.status?.name ?: FastingStatus.FASTED.name
                                dialog = "edit"
                            }, enabled = canEdit
                        ) {
                            Text(if (selected == null) stringResource(R.string.fasting_log_day) else "تعديل التسجيل")
                        }
                    }
                }
                item { IhsanContentCard {
                    Text("${HijriDateProvider.months[anchor.get(ChronoField.MONTH_OF_YEAR)-1]} ${anchor.get(ChronoField.YEAR)}",style=MaterialTheme.typography.titleLarge)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(colors=ihsanTextButtonColors(),onClick={anchorDay=anchor.minus(1,ChronoUnit.MONTHS).toEpochDay()},
                            enabled=anchor.get(ChronoField.YEAR)>1300 || anchor.get(ChronoField.MONTH_OF_YEAR)>1) { Text(stringResource(R.string.ui_islamic_calendar_screen_f533ebab)) }
                        TextButton(colors=ihsanTextButtonColors(),onClick={anchorDay=null;selectedDay=today.toEpochDay()}) { Text(stringResource(R.string.ui_hijri_month_grid_b76444a3)) }
                        TextButton(colors=ihsanTextButtonColors(),onClick={anchorDay=anchor.plus(1,ChronoUnit.MONTHS).toEpochDay()},
                            enabled=days.last().civil<today) { Text(stringResource(R.string.ui_islamic_calendar_screen_2fa61978)) }
                    }
                    HijriMonthGrid(days,today,selectedDay,
                        annotations=state.records.associate { it.date.toEpochDay() to it.label },
                        dayMarkers=state.records.associate { it.date.toEpochDay() to if (it.status == FastingStatus.FASTED) "✓" else "•" },
                        isDayEnabled={it<=today}) { selectedDay=it }
                    Text(stringResource(R.string.fasting_calendar_legend), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
                } }
                item { IhsanContentCard {
                    val stats=FastingStats.calculate(state.records,days.first().civil,days.last().civil,today)
                    Text(stringResource(R.string.ui_fasting_screen_e52331f7),style=MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FastingCount(stringResource(R.string.fasting_fasted), stats.fasted, Modifier.weight(1f))
                        FastingCount(stringResource(R.string.fasting_not_fasted), stats.notFasted, Modifier.weight(1f))
                        FastingCount(stringResource(R.string.fasting_unrecorded), stats.unrecorded, Modifier.weight(1f))
                    }
                    if(stats.unknown>0) Text(stringResource(R.string.ui_fasting_screen_2ef03a7f, stats.unknown))
                    Text(stringResource(R.string.ui_fasting_screen_a867cdff),style=MaterialTheme.typography.bodySmall)
                } }
            }
            if (!state.loading && state.error == null && state.records.isNotEmpty()) item { IhsanContentCard {
                if (selected != null) TextButton(onClick = { editDay = selectedDay; dialog = "delete" }, enabled = canEdit) {
                    Text(stringResource(R.string.ui_fasting_screen_122f7af6))
                }
                TextButton(onClick = { dialog = "clear" }, enabled = canEdit) {
                    Text(stringResource(R.string.ui_fasting_screen_5eee8567))
                }
            } }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
    dialog?.let { mode -> AlertDialog(onDismissRequest={if(!state.busy) dialog=null},
        title={Text(when(mode){"edit"->"تأكيد تسجيل ${LocalDate.ofEpochDay(editDay)}";"delete"->"حذف تسجيل اليوم";else->stringResource(R.string.ui_fasting_screen_5eee8567)})},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            when(mode) {
                "edit" -> {
                    Text(stringResource(R.string.ui_fasting_screen_384df462, LocalDate.ofEpochDay(editDay)))
                    FastingStatus.entries.forEach { status ->
                        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(
                            selected=draftStatus==status.name,role=Role.RadioButton,enabled=!state.busy,
                            onClick={draftStatus=status.name}),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected=draftStatus==status.name,onClick=null)
                            Text(status.label,Modifier.padding(start=8.dp))
                        }
                    }
                    OutlinedTextField(draftType,{draftType=it},label={Text(stringResource(R.string.ui_fasting_screen_001e7dea))},
                        supportingText={Text(stringResource(R.string.ui_fasting_screen_98d0eccd))},isError=draftType.length>80,
                        enabled=!state.busy,modifier=Modifier.fillMaxWidth())
                    Text(stringResource(R.string.ui_fasting_screen_ae679111),style=MaterialTheme.typography.bodySmall)
                }
                "delete" -> Text(stringResource(R.string.ui_fasting_screen_10a24c8c, LocalDate.ofEpochDay(editDay)))
                else -> Text(stringResource(R.string.ui_fasting_screen_299b9ae2, state.records.size))
            }
            state.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
            if(state.busy) CircularProgressIndicator(Modifier.size(24.dp))
        }},
        confirmButton={TextButton(colors=ihsanTextButtonColors(),enabled=state.dataReady && !state.busy && (mode!="edit" || draftType.length<=80),onClick={
            when(mode) {
                "edit" -> viewModel.save(LocalDate.ofEpochDay(editDay),FastingStatus.valueOf(draftStatus),draftType)
                "delete" -> viewModel.delete(LocalDate.ofEpochDay(editDay))
                else -> viewModel.clearFastingOnly()
            }
        }) {Text(if(mode=="edit") stringResource(R.string.ui_fasting_screen_822230a3) else if(mode=="clear") stringResource(R.string.ui_fasting_screen_f3bb66db) else "تأكيد الحذف")}},
        dismissButton={TextButton(colors=ihsanTextButtonColors(),onClick={dialog=null},enabled=!state.busy){Text(stringResource(R.string.common_cancel))}})
    }
}

@Composable
private fun FastingCount(label: String, count: Int, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = IhsanTheme.colors.surfaceMuted) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), style = MaterialTheme.typography.titleLarge, color = IhsanTheme.colors.accentContent)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

package com.example.feature.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.feature.core.util.HijriDateProvider
import com.example.designsystem.theme.IhsanTheme
import java.time.temporal.ChronoField
import androidx.compose.ui.res.stringResource
import com.example.feature.R

/** Keeps an entire week visible on phones. Large text can scroll to preserve readable day labels. */
@Composable
fun HijriMonthGrid(days: List<com.example.feature.core.util.HijriCalendarDay>, today: java.time.LocalDate,
    selectedDay: Long?, annotations: Map<Long, String> = emptyMap(),
    dayMarkers: Map<Long, String> = annotations,
    isDayEnabled: (java.time.LocalDate) -> Boolean = { true }, onSelect: (Long) -> Unit) {
    if (days.isEmpty()) return
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availableWidth=maxWidth
        val gridWidth = if (fontScale > 1.3f) maxOf(availableWidth, 294.dp * fontScale) else availableWidth
        Column {
            if(gridWidth>availableWidth) Text(stringResource(R.string.ui_hijri_month_grid_4696ee25),style=MaterialTheme.typography.labelSmall)
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Column(Modifier.width(gridWidth)) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("سبت", "أحد", "إثن", "ثلا", "أرب", "خمي", "جمع").forEach {
                            Text(it, modifier = Modifier.weight(1f).padding(bottom = 8.dp),
                                style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                                color = IhsanTheme.colors.textSecondary)
                        }
                    }
                    val blanks=(days.first().civil.dayOfWeek.value+1)%7
                    val cells=List<com.example.feature.core.util.HijriCalendarDay?>(blanks){null}+days
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                Box(Modifier.weight(1f)) {
                                    if (day != null) {
                                        val epoch = day.civil.toEpochDay()
                                        val chosen = epoch == selectedDay
                                        val annotation = annotations[epoch]
                                        val todayCell = day.civil == today
                                        Surface(
                                            onClick = { onSelect(epoch) }, enabled = isDayEnabled(day.civil),
                                            modifier = Modifier.fillMaxWidth().padding(1.dp).heightIn(min = 48.dp)
                                                .semantics(mergeDescendants = true) { describeCalendarDay(day, today, selectedDay, annotation) },
                                            color = when {
                                                chosen -> IhsanTheme.colors.selectedContainer
                                                todayCell -> IhsanTheme.colors.surfaceMint
                                                else -> IhsanTheme.colors.surfaceElevated
                                            },
                                            contentColor = if (chosen) IhsanTheme.colors.selectedContent else IhsanTheme.colors.textPrimary,
                                            shape = MaterialTheme.shapes.medium
                                        ) {
                                            Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.Center,
                                                horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("${day.hijri.get(ChronoField.DAY_OF_MONTH)}", style = MaterialTheme.typography.titleSmall)
                                                dayMarkers[epoch]?.let { Text(it, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(7-week.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                }
            }
        }
    }
}

/** Semantics receivers expose write-only properties; compose the full label before setting it. */
internal fun androidx.compose.ui.semantics.SemanticsPropertyReceiver.describeCalendarDay(
    day: com.example.feature.core.util.HijriCalendarDay, today: java.time.LocalDate, selectedDay: Long?, annotation: String?) {
    contentDescription="${HijriDateProvider.format(day.hijri)}، ${day.civil} ميلادي${if(day.civil==today) "، اليوم" else ""}${annotation?.let { "، $it" }.orEmpty()}"
    selected=day.civil.toEpochDay()==selectedDay
}

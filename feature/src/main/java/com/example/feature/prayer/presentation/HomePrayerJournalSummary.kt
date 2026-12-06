package com.example.feature.prayer.presentation

import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.feature.prayer.domain.repository.ManualPrayerLogRepository
import com.example.feature.prayer.domain.model.ManualPrayerDaySummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import org.koin.compose.koinInject
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@androidx.compose.runtime.Immutable
private data class HomePrayerSummary(val day: ManualPrayerDaySummary?=null,val error: Boolean=false)

@Composable
fun HomePrayerJournalSummary(onOpen: () -> Unit) {
    val repository: ManualPrayerLogRepository = koinInject()
    val today by com.example.feature.core.util.rememberCurrentDate()
    val flow = remember(today,repository) {
        repository.observeDay(today).map { HomePrayerSummary(day=it) }.catch { e ->
            if(e is CancellationException) throw e
            emit(HomePrayerSummary(error=true))
        }
    }
    val state by flow.collectAsStateWithLifecycle(initialValue=HomePrayerSummary())
    IhsanContentCard {
        Text(stringResource(R.string.ui_home_prayer_journal_summary_7cd8dba9),style=MaterialTheme.typography.titleMedium)
        when {
            state.error -> Text(stringResource(R.string.ui_home_prayer_journal_summary_14b68186))
            state.day==null || state.day?.date!=today -> Text(stringResource(R.string.ui_home_prayer_journal_summary_3fd57105))
            else -> Text("${state.day?.performedCount} أديتها بتسجيلك • ${state.day?.unloggedCount} غير مسجلة")
        }
        IhsanSecondaryButton(onClick=onOpen) { Text(stringResource(R.string.ui_home_prayer_journal_summary_8fd7e013)) }
    }
}

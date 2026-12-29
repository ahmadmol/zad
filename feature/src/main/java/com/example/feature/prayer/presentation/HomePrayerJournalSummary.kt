package com.example.feature.prayer.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanBentoTile
import com.example.designsystem.component.IhsanIconContainer
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.util.rememberCurrentDate
import com.example.feature.prayer.domain.model.ManualPrayerDaySummary
import com.example.feature.prayer.domain.model.TrackablePrayers
import com.example.feature.prayer.domain.repository.ManualPrayerLogRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

@Immutable
internal data class HomePrayerJournalState(
    val day: ManualPrayerDaySummary? = null,
    val error: Boolean = false
)

@Composable
internal fun rememberHomePrayerJournal(date: java.time.LocalDate? = null): HomePrayerJournalState {
    val repository: ManualPrayerLogRepository = koinInject()
    val deviceDate by rememberCurrentDate()
    // The prayer day follows the chosen city, which can be a day ahead of or behind the phone.
    val today = date ?: deviceDate
    val flow = remember(today, repository) {
        repository.observeDay(today)
            .map { HomePrayerJournalState(day = it) }
            .catch { emit(HomePrayerJournalState(error = true)) }
    }
    val state by flow.collectAsStateWithLifecycle(initialValue = HomePrayerJournalState())
    return if (state.day == null || state.day?.date == today) state else HomePrayerJournalState()
}

@Composable
internal fun HomePrayerJournalSummary(state: HomePrayerJournalState, onOpen: () -> Unit) {
    val day = state.day
    IhsanBentoTile(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IhsanIconContainer(Icons.AutoMirrored.Outlined.FactCheck)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.ui_home_prayer_journal_summary_7cd8dba9),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    when {
                        state.error -> stringResource(R.string.ui_home_prayer_journal_summary_14b68186)
                        day == null -> stringResource(R.string.ui_home_prayer_journal_summary_3fd57105)
                        else -> stringResource(R.string.prayer_journal_progress, day.performedCount, TrackablePrayers.all.size)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary
                )
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = IhsanTheme.colors.accentContent)
        }
        if (day != null) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TrackablePrayers.all.forEach { prayer ->
                    val status = day.logs[prayer]
                    val statusLabel = stringResource(prayerStatusLabel(status))
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${prayer.arabic}، $statusLabel" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(shape = CircleShape, color = prayerStatusColor(status).copy(alpha = .12f)) {
                            Icon(
                                prayerStatusIcon(status),
                                null,
                                Modifier.padding(6.dp).size(16.dp),
                                tint = prayerStatusColor(status)
                            )
                        }
                        Text(prayer.arabic, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.prayer.PrayerTime

/**
 * The single answer to "how long until the next adhan": a large live countdown, the next prayer
 * and its time, progress since the previous prayer, and today's five prayers at a glance.
 */
@Composable
fun HomeNextPrayerCard(
    nextPrayerName: String,
    nextPrayerTime: String,
    countdown: String,
    progress: Float,
    prayers: List<PrayerTime>,
    nextPrayerEpochMillis: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    val ready = nextPrayerName.isNotBlank() && nextPrayerName != "—" && countdown.isNotBlank() && countdown != "—"
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceMint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.NotificationsActive, null, tint = colors.accentContent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (ready) stringResource(R.string.home_next_adhan_format, nextPrayerName)
                            else stringResource(R.string.home_prayer_times_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (ready && nextPrayerTime.isNotBlank()) stringResource(R.string.home_next_adhan_time_format, nextPrayerTime)
                            else stringResource(R.string.home_prayer_pick_city),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (ready) {
                val countdownDescription = stringResource(R.string.home_next_adhan_countdown_cd, nextPrayerName, countdown)
                Column(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        contentDescription = countdownDescription
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.home_time_remaining_label), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            textDirection = TextDirection.Ltr
                        ),
                        color = colors.accentContent,
                        textAlign = TextAlign.Center
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = colors.progressActive,
                    trackColor = colors.progressTrack
                )
            }

            val daily = prayers.filter { it.nameEn != "Sunrise" }
            if (daily.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    daily.forEach { prayer ->
                        val isNext = nextPrayerEpochMillis != null && prayer.timestamp == nextPrayerEpochMillis
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNext) colors.selectedContainer else colors.surfaceMuted)
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val content = when {
                                isNext -> colors.selectedContent
                                prayer.isPast -> colors.textSecondary
                                else -> colors.textPrimary
                            }
                            Text(prayer.nameAr, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = content, maxLines = 1)
                            Text(prayer.time, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

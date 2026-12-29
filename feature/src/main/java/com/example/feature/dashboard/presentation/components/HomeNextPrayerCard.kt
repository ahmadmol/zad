package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.prayer.PrayerTime

/** Use a vertical timetable when five columns cannot fit at the user's text scale. */
@Composable
fun HomeNextPrayerCard(
    progress: Float,
    prayers: List<PrayerTime>,
    nextPrayerEpochMillis: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors
    val daily = prayers.filter { it.nameEn != "Sunrise" }
    if (daily.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        if (maxWidth < (310 * scale).dp) {
            com.example.designsystem.component.IhsanPrayerTimeline(daily.map {
                com.example.designsystem.component.IhsanPrayerTimelineItem(it.nameEn, it.nameAr, it.time,
                    it.timestamp == nextPrayerEpochMillis, it.isPast)
            }, onClick)
            return@BoxWithConstraints
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.home_prayer_times_title), style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary)
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = colors.progressActive,
                    trackColor = colors.progressTrack
                )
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

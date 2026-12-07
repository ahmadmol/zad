package com.example.feature.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.DailyProgressSummary
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.preferences.DailyActivityIds
import com.example.feature.core.util.HijriDateFormatter
import com.example.feature.dashboard.domain.model.HomeDailyActivityItem
import com.example.feature.dashboard.domain.model.HomeDailyActivitySummary
import com.example.feature.dashboard.domain.model.HomeSectionState

@Composable
internal fun DailySummaryAndStreakCard(summary: DailyProgressSummary) {
    val colors = IhsanTheme.colors
    val progress by animateFloatAsState(summary.overallProgress, tween(PROGRESS_ANIMATION_MILLIS), label = "daily-summary-progress")
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceMint)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.daily_activities_summary_title), style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.correction_journey_subtitle), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxSize(),
                    color = IhsanTheme.colors.accentContent, trackColor = colors.borderSubtle,
                    strokeWidth = 4.dp, strokeCap = StrokeCap.Round)
                Text("${summary.doneCount}/${summary.totalCount}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
        }
    }
}

@Composable
internal fun DailyActivityGridCard(
    activity: HomeDailyActivityItem,
    onClick: () -> Unit,
    onToggleComplete: (String) -> Unit = {}
) {
    val colors = IhsanTheme.colors
    val progress by animateFloatAsState(activityProgress(activity), tween(PROGRESS_ANIMATION_MILLIS), label = "${activity.id}-progress")
    val status = when {
        activity.isCompleted -> stringResource(R.string.daily_activities_completed)
        activity.currentCount > 0 -> "${activity.currentCount} / ${activity.targetCount}"
        else -> stringResource(R.string.daily_activities_not_completed)
    }
    val semanticLabel = stringResource(R.string.daily_activities_item_semantics, activity.title, status,
        if (activity.isCompleted) stringResource(R.string.daily_activities_completed) else stringResource(R.string.daily_activities_not_completed))
    var lastClickMillis by remember { mutableLongStateOf(0L) }
    Card(modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = onClick)
        .clearAndSetSemantics { contentDescription = semanticLabel; role = Role.Button; onClick { onClick(); true } },
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.borderSubtle),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(activityIcon(activity.id), null, Modifier.size(24.dp), MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(activity.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(status, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
            IconButton(
                onClick = {
                    val now = System.currentTimeMillis()
                    if ((now - lastClickMillis) > 400L) {
                        lastClickMillis = now
                        onToggleComplete(activity.id)
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                if (activity.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.ui_daily_activities_cards_95c8587f),
                        modifier = Modifier.size(24.dp),
                        tint = colors.success
                    )
                } else {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = IhsanTheme.colors.accentContent,
                            trackColor = colors.borderSubtle,
                            strokeWidth = 2.dp
                        )
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.ui_daily_activities_cards_b81f2b03),
                            modifier = Modifier.size(12.dp),
                            tint = colors.textSecondary.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

internal fun activityProgress(activity: HomeDailyActivityItem): Float =
    if (activity.targetCount > 0) {
        activity.currentCount.coerceAtMost(activity.targetCount).toFloat() /
            activity.targetCount.toFloat()
    } else {
        0f
    }

internal fun activityIcon(activityId: String): ImageVector = when (activityId) {
    DailyActivityIds.QURAN_READING -> Icons.AutoMirrored.Filled.MenuBook
    DailyActivityIds.MORNING_AZKAR -> Icons.Default.WbSunny
    DailyActivityIds.EVENING_AZKAR -> Icons.Default.NightsStay
    DailyActivityIds.TASBEEH -> Icons.Default.BrightnessLow
    DailyActivityIds.DAILY_DUA -> Icons.Default.VolunteerActivism
    DailyActivityIds.DAILY_NAME -> Icons.Default.Description
    else -> Icons.Default.Today
}

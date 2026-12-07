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

internal const val PROGRESS_ANIMATION_MILLIS = 200

@Composable
fun DailyActivitiesScreen(
    activityState: HomeSectionState<HomeDailyActivitySummary>,
    onActivityOpenRoute: (String) -> Unit,
    onBack: () -> Unit = {},
    onRetry: () -> Unit = {},
    onNavigateToCourse: (String) -> Unit = onActivityOpenRoute,
    onToggleComplete: (String) -> Unit = {}
) {
    val colors = IhsanTheme.colors

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = colors.surfaceBase,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                DailyActivitiesHero(
                    onBack = onBack,
                    onSearchClick = { onActivityOpenRoute("global_search") },
                    onNotificationClick = { onActivityOpenRoute("reminders_screen") }
                )

                when (activityState) {
                    HomeSectionState.Loading -> DailyActivitiesSkeletonLoading()

                    is HomeSectionState.Error -> IhsanErrorState(
                        title = stringResource(R.string.daily_activities_error_title),
                        message = stringResource(R.string.daily_activities_error_body),
                        retryLabel = if (activityState.canRetry) {
                            stringResource(R.string.common_retry)
                        } else {
                            null
                        },
                        onRetry = if (activityState.canRetry) onRetry else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    )

                    is HomeSectionState.Empty -> DailyActivitiesEmpty()

                    is HomeSectionState.Content -> {
                        val activities = activityState.value.items
                        val completedDates = activityState.value.completedDates
                        if (activities.isEmpty()) {
                            DailyActivitiesEmpty()
                        } else {
                            DailyActivitiesContent(
                                activities = activities,
                                completedDates = completedDates,
                                onActivityOpenRoute = onActivityOpenRoute,
                                onNavigateToCourse = onNavigateToCourse,
                                onToggleComplete = onToggleComplete
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyActivitiesHero(onBack: () -> Unit, onSearchClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}) {
    com.example.designsystem.component.IhsanTopBar(title = stringResource(R.string.correction_daily_title),
        style = com.example.designsystem.component.IhsanTopBarStyle.Hero, backgroundImageRes = com.example.feature.R.drawable.ihsan_home_hero_background, onNavigateBack = onBack,
        actions = {
            IconButton(onSearchClick) { Icon(Icons.Default.Search, stringResource(R.string.common_search)) }
            IconButton(onNotificationClick) { Icon(Icons.Default.Notifications, stringResource(R.string.cd_notifications)) }
        })
}

@Composable
private fun DailyActivitiesContent(
    activities: List<HomeDailyActivityItem>,
    completedDates: Set<String> = emptySet(),
    onActivityOpenRoute: (String) -> Unit,
    onNavigateToCourse: (String) -> Unit,
    onToggleComplete: (String) -> Unit = {}
) {
    val summary = DailyProgressSummary(
        totalCount = activities.size,
        doneCount = activities.count { it.isCompleted }
    )

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isNarrow = configuration.screenWidthDp < 600

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Today Summary & Continuity Card
            item {
                DailySummaryAndStreakCard(summary = summary)
            }

            // 2. Activities Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.daily_activities_list_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = IhsanTheme.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.ui_daily_activities_screen_3594952c),
                            style = MaterialTheme.typography.bodySmall,
                            color = IhsanTheme.colors.textSecondary
                        )
                    }

                    Text(
                        text = "عرض الكل  ›",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = if (IhsanTheme.isDark) IhsanTheme.colors.textBody else IhsanTheme.colors.accentContent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onActivityOpenRoute("services") }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .clearAndSetSemantics {
                                role = Role.Button
                                contentDescription = "عرض كافة الخدمات والأعمال"
                                onClick { onActivityOpenRoute("services"); true }
                            }
                    )
                }
            }

            // 3. Grid / List of Activity Cards (6 Cards: Quran, Morning, Tasbeeh, Evening, Name, Dua)
            if (isNarrow) {
                items(
                    count = activities.size,
                    key = { index -> activities[index].id }
                ) { index ->
                    val activity = activities[index]
                    DailyActivityGridCard(
                        activity = activity,
                        onClick = { onActivityOpenRoute(activity.route) },
                        onToggleComplete = onToggleComplete
                    )
                }
            } else {
                val chunks = activities.chunked(2)
                items(
                    count = chunks.size,
                    key = { index -> chunks[index].first().id }
                ) { rowIndex ->
                    val rowItems = chunks[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { activity ->
                            Box(modifier = Modifier.weight(1f)) {
                                DailyActivityGridCard(
                                    activity = activity,
                                    onClick = { onActivityOpenRoute(activity.route) },
                                    onToggleComplete = onToggleComplete
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 4. Weekly Activity Card ("نشاطي هذا الأسبوع")
            item {
                WeeklyActivityCard(
                    todayDoneCount = summary.doneCount,
                    completedDates = completedDates
                )
            }

            // 5. Educational Journey Card ("رحلتي التعليمية")
            item {
                EducationalJourneyCard(onNavigateToCourse = onNavigateToCourse)
            }

            // 6. Hadith / Quote Banner
            item {
                HadithQuoteCard()
            }
        }
    }
}

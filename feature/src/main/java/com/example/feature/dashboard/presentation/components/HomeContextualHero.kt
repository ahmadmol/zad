package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun HomeContextualHero(
    location: String,
    hijriDate: String,
    currentPrayerName: String,
    countdownText: String,
    nextPrayerName: String,
    nextPrayerTime: String,
    @Suppress("UNUSED_PARAMETER") dailyVerseText: String,
    @Suppress("UNUSED_PARAMETER") dailyVerseSource: String,
    onNotificationClick: () -> Unit,
    onSearchClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onQiblaClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPrayerClick: () -> Unit = {},
    onLocationClick: () -> Unit = {},
    userName: String = "",
    showGreeting: Boolean = true
) {
    val colors = IhsanTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (showGreeting) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Row: Brand Logo + Greeting at Start (Right), Actions at End (Left)
        if (showGreeting) Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IhsanTextWithKaabaIcon("إحسان", colors.accentContent, logoHeight = 36.dp)
                Text(
                    text = if (userName.isBlank() || userName == "مستخدم إحسان") stringResource(R.string.ui_home_contextual_hero_89a2e384) else "أهلًا ${userName.substringBefore(' ').take(24)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IhsanHeaderAction(
                    icon = Icons.Outlined.Search,
                    contentDescription = "بحث",
                    onClick = onSearchClick,
                    containerColor = colors.surfaceElevated,
                    tint = colors.textPrimary
                )
                IhsanHeaderAction(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = stringResource(R.string.reminders_redesign_title),
                    onClick = onNotificationClick,
                    containerColor = colors.surfaceElevated,
                    tint = colors.textPrimary
                )
            }
        }

        // Secondary Metadata Row: Hijri Date at Start (Right) + Location at End (Left)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = hijriDate.ifBlank { "التاريخ الهجري غير متاح" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(onClick = onLocationClick)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.accentContent
                )
                Text(
                    text = location.ifBlank { "الموقع غير محدد" },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.accentContent
                )
            }
        }

        // Prayer details are a secondary section below the dashboard tiles.
        Surface(
            onClick = onPrayerClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.brand,
            contentColor = colors.onBrand
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 14.dp, start = 18.dp, end = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Main Prayer Content: Right = Info/Countdown, Left = Dome of the Rock
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val hasValidCountdown = countdownText.isNotBlank() && countdownText != "—" &&
                                nextPrayerName.isNotBlank() && nextPrayerName != "—"
                            Text(
                                text = if (hasValidCountdown) "الأذان القادم" else "مواقيت الصلاة",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldOnBrand
                            )
                            Text(
                                text = if (hasValidCountdown) nextPrayerName else stringResource(R.string.ui_home_contextual_hero_cdd7b53e),
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBrand
                            )
                            val statusLabel = when {
                                hasValidCountdown && nextPrayerTime.isNotBlank() && nextPrayerTime != "—" -> stringResource(R.string.ui_home_contextual_hero_3f92d392, nextPrayerTime)
                                location.contains("غير متاح") || location.contains("غير متوفر") || location == "الموقع غير محدد" -> "حدّد موقعك لعرض المواقيت"
                                location.contains("جاري") || location.contains("جارٍ") -> stringResource(R.string.ui_home_contextual_hero_7a0445d0)
                                else -> "مواقيت الصلاة والإعدادات"
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onBrandMuted
                            )
                            if (hasValidCountdown) {
                                val description = stringResource(R.string.home_next_adhan_countdown_cd, nextPrayerName, countdownText)
                                Text(countdownText, modifier = Modifier.semantics { contentDescription = description },
                                    style = MaterialTheme.typography.headlineMedium.copy(textDirection = TextDirection.Ltr),
                                    fontWeight = FontWeight.Bold, color = colors.goldOnBrand)
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        // Stylized Dome of the Rock Vector Artwork - responsive sizing
                        val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                        val illustrationWidth = (130f / fontScale.coerceAtLeast(1f)).coerceIn(85f, 130f).dp
                        val illustrationHeight = (145f / fontScale.coerceAtLeast(1f)).coerceIn(95f, 145f).dp
                        if (fontScale < 1.4f) Box(
                            modifier = Modifier.size(width = illustrationWidth, height = illustrationHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            IhsanIllustration(
                                scene = IhsanScene.AQSA,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (currentPrayerName.isNotBlank() && currentPrayerName != "—")
                                "وقت $currentPrayerName · تفاصيل الصلاة" else "عرض تفاصيل الصلاة",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = colors.onBrandMuted
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.goldOnBrand,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

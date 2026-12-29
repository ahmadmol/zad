package com.example.feature.prayer.presentation

import com.example.feature.core.util.withArabicDigits
import com.example.feature.prayer.shortTime
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.prayer.PrayerTime
import org.koin.compose.koinInject
import java.time.format.DateTimeFormatter
import java.util.*
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerDetailsBottomSheet(
    selectedPrayer: PrayerTime,
    allPrayers: List<PrayerTime>,
    location: String,
    countdown: String,
    nextPrayerEpochMillis: Long?,
    prayerDate: java.time.LocalDate?,
    onDismiss: () -> Unit,
    onNavigateToFullPrayer: () -> Unit,
    onSettingsClick: () -> Unit = {},
    onUpdatePrePrayer: (Int) -> Unit = {},
    onUpdateIqamah: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    settingsManager: SettingsManager = koinInject()
) {
    var retry by remember { mutableIntStateOf(0) }
    val state by remember(settingsManager,retry) { settingsManager.observePrayerSheetState() }
        .collectAsStateWithLifecycle(initialValue=PrayerSheetState())
    val prePrayerMins=state.prePrayerMins
    val iqamahMins=state.iqamahMins

    val colors = IhsanTheme.colors
    val isNext = selectedPrayer.timestamp == nextPrayerEpochMillis

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.borderSubtle)
        },
        containerColor = colors.surfaceElevated
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = selectedPrayer.nameAr,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = IhsanTheme.colors.accentContent
                        )
                        Text(
                            text = when {
                                isNext -> "الصلاة القادمة"
                                selectedPrayer.nameEn == "Sunrise" -> "وقت الشروق"
                                selectedPrayer.isActive -> "الصلاة الحالية"
                                else -> "وقت الصلاة"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedPrayer.isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                colors.textSecondary
                            }
                        )
                    }
                    Text(
                        text = selectedPrayer.time.shortTime(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = IhsanTheme.colors.accentContent
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (isNext) {
                    CountdownSection(countdown)
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Info Section
                InfoRow(Icons.Default.LocationOn, location)
                val civil = prayerDate ?: com.example.feature.core.util.currentCivilDate()
                val dateLabel = civil.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ar")))
                InfoRow(Icons.Default.CalendarMonth, "$dateLabel · ${com.example.feature.core.util.currentHijriDateText(civil)}".withArabicDigits())

                Spacer(modifier = Modifier.height(24.dp))

                // Full Schedule
                Text(
                    text = stringResource(R.string.ui_ramadan_screen_340d0832),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Surface(
                    color = colors.surfaceMuted,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        allPrayers.forEachIndexed { index, prayer ->
                            PrayerItemRow(prayer, isNext = prayer.timestamp == nextPrayerEpochMillis)
                            if (index < allPrayers.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                                    color = colors.divider
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Notifications Section
                Text(
                    text = stringResource(R.string.reminders_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                
                if (state.ready) NotificationSettings(
                    prePrayerMins = prePrayerMins,
                    iqamahMins = iqamahMins,
                    onUpdatePrePrayer = onUpdatePrePrayer,
                    onUpdateIqamah = onUpdateIqamah
                ) else if (state.error != null) com.example.designsystem.component.IhsanErrorState(
                    title=stringResource(R.string.ui_prayer_details_bottom_sheet_ee7802c8),message=state.error,onRetry={retry++})
                else com.example.designsystem.component.IhsanLoadingState()

                Spacer(modifier = Modifier.height(32.dp))

                IhsanButton(
                    onClick = onNavigateToFullPrayer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.ui_prayer_details_bottom_sheet_b3bfb35e), fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                TextButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.fillMaxWidth()
                , colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                    Text(stringResource(R.string.ui_prayer_details_bottom_sheet_6dcd25a0), color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
fun CountdownSection(countdown: String) {
    val colors = IhsanTheme.colors

    Surface(
        color = IhsanTheme.colors.accentContent.copy(alpha = 0.05f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.ui_prayer_details_bottom_sheet_84a18b6f), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(
                text = countdown.withArabicDigits(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = IhsanTheme.colors.accentContent
            )
        }
    }
}

@Composable
fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val colors = IhsanTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
fun PrayerItemRow(prayer: PrayerTime, isNext: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isNext) {
                Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = prayer.nameAr,
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                color = if (isNext) IhsanTheme.colors.accentContent else MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = prayer.time.shortTime(),
            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
            color = if (isNext) IhsanTheme.colors.accentContent else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettings(
    prePrayerMins: Int,
    iqamahMins: Int,
    onUpdatePrePrayer: (Int) -> Unit,
    onUpdateIqamah: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ui_prayer_details_bottom_sheet_05242ad7), style = MaterialTheme.typography.labelSmall, color = IhsanTheme.colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 5, 10, 15, 30).forEach { minutes ->
                com.example.designsystem.component.IhsanFilterChip(
                    if (minutes == 0) stringResource(R.string.common_disable) else stringResource(R.string.ui_prayer_details_bottom_sheet_abee648f, minutes).withArabicDigits(), prePrayerMins == minutes,
                    { onUpdatePrePrayer(minutes) })
            }
        }
        Text(stringResource(R.string.ui_prayer_details_bottom_sheet_06a6852a), style = MaterialTheme.typography.labelSmall, color = IhsanTheme.colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 5, 10, 15, 20).forEach { minutes ->
                com.example.designsystem.component.IhsanFilterChip(
                    if (minutes == 0) stringResource(R.string.common_disable) else stringResource(R.string.ui_prayer_details_bottom_sheet_abee648f, minutes).withArabicDigits(), iqamahMins == minutes,
                    { onUpdateIqamah(minutes) })
            }
        }
    }
}

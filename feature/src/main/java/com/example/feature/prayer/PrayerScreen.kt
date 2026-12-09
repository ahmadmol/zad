package com.example.feature.prayer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.prayer.presentation.PrayerAction
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.prayer.presentation.PrayerDetailsBottomSheet
import com.example.feature.prayer.presentation.PrayerSettingsBottomSheet
import com.example.feature.prayer.presentation.PrayerUiState
import com.example.feature.prayer.presentation.PrayerViewModel
import org.koin.androidx.compose.koinViewModel

data class PrayerTime(
    val nameAr: String,
    val nameEn: String,
    val time: String,
    val timestamp: Long = 0,
    val isPast: Boolean = false,
    val isActive: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(
    viewModel: PrayerViewModel = koinViewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateToQibla: () -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenCalendar: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IhsanTheme.colors
    var showCitySelection by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (IhsanTheme.isDark) colors.surfaceBase else colors.surfaceMuted)
        ) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "prayer_header") {
                    com.example.designsystem.component.IhsanTopBar("الصلاة", onNavigateBack = onNavigateBack,
                        subtitle = uiState.locationName, actions = {
                            IconButton({ viewModel.onAction(PrayerAction.OnToggleSettingsSheet(true)) }) {
                                Icon(Icons.Default.Settings, stringResource(R.string.settings_prayer_title), tint = colors.accentContent)
                            }
                        })
                    Text(com.example.feature.core.util.currentHijriDateText(), Modifier.padding(horizontal = 20.dp),
                        style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Text(
                        listOfNotNull(uiState.calculationMethodName, uiState.madhhabName, uiState.locationSourceLabel)
                            .joinToString(" • "),
                        Modifier.padding(horizontal = 20.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Box(Modifier.padding(20.dp)) {
                        PrayerHeroSection(uiState.nextPrayerName, uiState.nextPrayerCountdown, onNavigateToQibla)
                    }
                }
                item { Box(Modifier.padding(horizontal = 16.dp)) { QuranVerseCard() } }
                uiState.error?.let { message -> item {
                    com.example.designsystem.component.IhsanErrorState(
                        title = stringResource(R.string.ui_prayer_screen_cad288d8), message = message,
                        onRetry = { viewModel.onAction(PrayerAction.OnRefresh) },
                        modifier = Modifier.padding(horizontal = 16.dp))
                } }
                if (uiState.isLoading || uiState.isUpdating) item {
                    com.example.designsystem.component.IhsanLoadingState()
                }
                uiState.scheduleWarning?.let { message -> item {
                    Text(message, color=IhsanTheme.colors.textSecondary, modifier=Modifier.padding(horizontal=16.dp))
                } }
                if (uiState.locationUnavailable) item {
                    com.example.designsystem.component.IhsanCapabilityState(
                        title = stringResource(R.string.ui_prayer_screen_a3b81a24), body = uiState.locationUnavailableMessage ?: "حدد موقعك أو اختر مدينة لعرض المواقيت",
                        primaryActionLabel = stringResource(R.string.ui_prayer_screen_c37ac6f2), onPrimaryAction = { showCitySelection = true },
                        secondaryActionLabel = "إعادة المحاولة", onSecondaryAction = { viewModel.onAction(PrayerAction.OnRefresh) })
                }
                item { com.example.designsystem.component.IhsanSecondaryButton(onClick = onOpenJournal,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text(stringResource(R.string.ui_prayer_screen_89e546ad)) } }
                item { Box(Modifier.padding(horizontal = 16.dp)) {
                    PrayerTimesHeader(onOpenCalendar)
                } }
                items(uiState.prayerTimes, key = { it.nameEn }) { prayer ->
                    val isNext = prayer.timestamp == uiState.nextPrayerEpochMillis && prayer.nameAr == uiState.nextPrayerName
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        PrayerTimeRow(prayer, isNext) {
                            viewModel.onAction(PrayerAction.OnSelectPrayer(prayer))
                        }
                    }
                }
                item { Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    PrayerSettingsSection(uiState, viewModel::onAction)
                } }
            }

            // Settings Bottom Sheet
            if (uiState.showSettingsBottomSheet) {
                PrayerSettingsBottomSheet(
                    onDismiss = { viewModel.onAction(PrayerAction.OnToggleSettingsSheet(false)) },
                    onUpdateMethod = { methodStr ->
                        viewModel.onAction(PrayerAction.OnUpdateCalculationMethod(methodStr))
                    },
                    onUpdateMadhab = { viewModel.onAction(PrayerAction.OnUpdateMadhhab(it)) },
                    onUpdateLocationMode = { viewModel.onAction(PrayerAction.OnUpdateLocationMode(it)) },
                    onUpdateSound = { viewModel.onAction(PrayerAction.OnUpdateSound(it)) },
                    onUpdatePrePrayer = { viewModel.onAction(PrayerAction.OnUpdatePrePrayerMinutes(it)) },
                    onSelectCityClick = {
                        viewModel.onAction(PrayerAction.OnToggleSettingsSheet(false))
                        showCitySelection = true
                    }
                )
            }

            if (showCitySelection) {
                CitySelectionBottomSheet(
                    onDismiss = { showCitySelection = false },
                    onCitySelected = { city ->
                        viewModel.onAction(PrayerAction.OnUpdateManualLocation(city.name, city.lat, city.lng))
                        showCitySelection = false
                    }
                )
            }

            // Prayer Details Bottom Sheet
            uiState.selectedPrayer?.let { selected ->
                PrayerDetailsBottomSheet(
                    selectedPrayer = selected,
                    allPrayers = uiState.prayerTimes,
                    location = uiState.locationName,
                    countdown = uiState.nextPrayerCountdown,
                    onDismiss = { viewModel.onAction(PrayerAction.OnSelectPrayer(null)) },
                    onNavigateToFullPrayer = { viewModel.onAction(PrayerAction.OnSelectPrayer(null)) },
                    onSettingsClick = {
                        viewModel.onAction(PrayerAction.OnSelectPrayer(null))
                        viewModel.onAction(PrayerAction.OnToggleSettingsSheet(true))
                    },
                    onUpdateIqamah = { viewModel.onAction(PrayerAction.OnUpdateIqamahMinutes(it)) },
                    onUpdatePrePrayer = { mins ->
                        viewModel.onAction(PrayerAction.OnUpdatePrePrayerMinutes(mins))
                    }
                )
            }
        }
    }
}

@Composable
fun PrayerTopBar(
    locationName: String,
    hijriDate: String,
    gregorianDate: String,
    onNavigateBack: () -> Unit
) {
    val foreground = if (IhsanTheme.isDark) IhsanTheme.colors.onBrand else IhsanTheme.colors.brand
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, Modifier.size(16.dp), tint = foreground)
                Spacer(Modifier.width(4.dp))
                Text(locationName, style = MaterialTheme.typography.bodySmall, color = foreground)
            }
            Text(hijriDate, style = MaterialTheme.typography.labelSmall, color = foreground)
            Text(gregorianDate, style = MaterialTheme.typography.labelSmall, color = foreground)
        }
        Text(stringResource(R.string.polish_service_prayer), Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall, color = foreground, textAlign = TextAlign.Center)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            IconButton(onNavigateBack, Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = foreground)
            }
        }
    }
}

@Composable
fun PrayerHeroSection(
    nextPrayerName: String,
    countdown: String,
    onQiblaClick: () -> Unit
) {
    com.example.designsystem.component.IhsanGlassCard(Modifier.fillMaxWidth()) {
        com.example.designsystem.component.IhsanIllustration(com.example.designsystem.component.IhsanScene.PRAYER,
            Modifier.fillMaxWidth().height(160.dp))
        val title = if (nextPrayerName == "الشروق") R.string.prayer_upcoming_sunrise else R.string.home_hero_next_prayer
        Text(stringResource(title), style = MaterialTheme.typography.labelLarge, color = IhsanTheme.colors.accentContent)
        Text(nextPrayerName.ifBlank { "حدد موقعك أولًا" }, style = MaterialTheme.typography.headlineLarge)
        Text(countdown.ifBlank { "المواقيت غير متاحة" }, style = MaterialTheme.typography.headlineMedium,
            color = IhsanTheme.colors.textPrimary)
        com.example.designsystem.component.IhsanSecondaryButton(onQiblaClick, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Explore, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.home_hero_qibla_btn))
        }
    }
}

@Composable
fun PrayerArcCanvas(
    modifier: Modifier = Modifier,
    arcColor: Color = Color.White.copy(alpha = 0.9f),
    strokeWidth: Dp = 2.dp,
    dotRadius: Dp = 3.5.dp
) {
    val strokeWidthPx = with(LocalDensity.current) { strokeWidth.toPx() }
    val dotRadiusPx = with(LocalDensity.current) { dotRadius.toPx() }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val startAngle = 195f
        val sweepAngle = 150f

        val rect = Rect(
            left = 0f,
            top = 0f,
            right = width,
            bottom = height * 2f
        )

        drawArc(
            color = arcColor,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
        )

        val startRad = Math.toRadians(startAngle.toDouble())
        val endRad = Math.toRadians((startAngle + sweepAngle).toDouble())
        val rx = width / 2f
        val ry = height

        val startX = rx + rx * Math.cos(startRad).toFloat()
        val startY = ry + ry * Math.sin(startRad).toFloat()

        val endX = rx + rx * Math.cos(endRad).toFloat()
        val endY = ry + ry * Math.sin(endRad).toFloat()

        drawCircle(color = arcColor, radius = dotRadiusPx, center = Offset(startX, startY))
        drawCircle(color = arcColor, radius = dotRadiusPx, center = Offset(endX, endY))
    }
}

@Composable
fun QuranVerseCard() {
    val isDark = IhsanTheme.isDark
    val cardBg = if (isDark) IhsanTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surface
    val titleText = IhsanTheme.colors.textPrimary
    val bodyText = IhsanTheme.colors.textBody
    val subText = IhsanTheme.colors.textSecondary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, IhsanTheme.colors.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 116.dp), contentAlignment = Alignment.Center) {
            run {
                Image(
                    painter = painterResource(id = R.drawable.ihsan_quran_card_background),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }

            if (isDark) Box(Modifier.matchParentSize().background(
                Brush.horizontalGradient(0f to IhsanTheme.colors.surfaceElevated.copy(alpha = .28f),
                    .34f to IhsanTheme.colors.surfaceElevated.copy(alpha = .86f),
                    1f to IhsanTheme.colors.surfaceElevated.copy(alpha = .86f))))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.ui_prayer_screen_b350df0d),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = titleText,
                        fontSize = 15.sp
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ui_prayer_screen_207c7b05),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = bodyText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.ui_prayer_screen_af2df628),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = subText,
                        fontSize = 12.sp
                    )
                )
            }
        }
    }
}

@Composable
fun PrayerTimesHeader(onShowCalendar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.home_prayer_times_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onShowCalendar() }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = IhsanTheme.colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.ui_prayer_screen_767230f7),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = IhsanTheme.colors.textSecondary,
                    fontSize = 13.sp
                )
            )
        }
    }
}

@Composable
fun PrayerTimeRow(
    prayer: PrayerTime,
    isNext: Boolean,
    onClick: () -> Unit
) {
    val isDark = IhsanTheme.isDark
    val colors = IhsanTheme.colors

    val containerColor = if (isNext) (if (isDark) colors.selectedContainer else colors.surfaceMint) else colors.surfaceElevated
    val borderColor = if (isNext) colors.accentContent.copy(alpha = 0.4f) else colors.borderSubtle
    val contentColor = if (isNext) (if (isDark) colors.selectedContent else colors.brand) else MaterialTheme.colorScheme.onSurface
    val badgeBg = if (prayer.isActive) colors.surfaceMuted else if (isDark) colors.selectedContent.copy(alpha = 0.2f) else colors.brand
    val badgeFg = if (prayer.isActive) colors.textSecondary else if (isDark) colors.selectedContent else colors.onBrand

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isNext) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(badgeBg, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ihsan_icon_prayer),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = prayerIconVector(prayer.nameAr),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = prayer.nameAr,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 16.sp,
                                color = contentColor
                            )
                        )
                        if (isNext || prayer.isActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = stringResource(when {
                                        prayer.isActive -> R.string.prayer_current
                                        prayer.nameAr == "الشروق" -> R.string.prayer_upcoming_sunrise
                                        else -> R.string.ui_prayer_screen_cb3adff8
                                    }),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = badgeFg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isNext) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = prayer.time,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = contentColor
                    )
                )
            }
        }
    }
}

private fun prayerIconVector(prayerNameAr: String): ImageVector = when (prayerNameAr) {
    "الفجر" -> Icons.Default.WbTwilight
    "الشروق" -> Icons.Default.WbSunny
    "الظهر" -> Icons.Default.LightMode
    "العصر" -> Icons.Default.Mosque
    "المغرب" -> Icons.Default.NightsStay
    "العشاء" -> Icons.Default.Bedtime
    else -> Icons.Default.AccessTime
}

@Composable
fun PrayerSettingsSection(
    uiState: PrayerUiState,
    onAction: (PrayerAction) -> Unit
) {
    val colors = IhsanTheme.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_prayer_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tile 1: Calculation Method
            Surface(
                onClick = { onAction(PrayerAction.OnToggleSettingsSheet(true)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight().heightIn(min = 96.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.ui_prayer_screen_7358ee1c),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${uiState.calculationMethodName} >",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            ),
                            maxLines = 3,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            // Tile 2: Pre-prayer notification
            Surface(
                onClick = { onAction(PrayerAction.OnToggleSettingsSheet(true)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight().heightIn(min = 96.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.ui_prayer_screen_403990bc),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val reminderText = if (uiState.prePrayerReminderMinutes > 0) {
                            "${uiState.prePrayerReminderMinutes} دقائق >"
                        } else {
                            "إيقاف >"
                        }
                        Text(
                            text = reminderText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            }

            // Tile 3: Adhan Switch
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight().heightIn(min = 96.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The whole tile is the switch: a large target, and TalkBack reads "الأذان, switch, on/off".
                        .toggleable(
                            value = uiState.adhanEnabled,
                            role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = { onAction(PrayerAction.OnToggleAdhan(it)) }
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = IhsanTheme.colors.accentContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "الأذان",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        com.example.designsystem.component.IhsanSwitch(
                            checked = uiState.adhanEnabled,
                            onCheckedChange = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivePrayerCard(prayer: PrayerTime, countdown: String, location: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${prayer.nameAr}، الوقت المتبقي $countdown، $location"
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = prayer.nameAr,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "الوقت المتبقي: $countdown",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onPrimary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = location,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
            )
        }
    }
}

@Composable
fun StandardPrayerCard(prayer: PrayerTime) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = IhsanTheme.colors.surfaceElevated)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prayer.nameAr,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = prayer.time,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

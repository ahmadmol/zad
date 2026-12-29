package com.example.feature.prayer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanCapabilityState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanGroupedCard
import com.example.designsystem.component.IhsanIconButton
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanMessageHost
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.rememberIhsanMessages
import com.example.designsystem.theme.rememberIhsanMotionEnabled
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.util.arabic
import com.example.feature.core.util.arabicTimeLeft
import com.example.feature.core.util.currentHijriDateText
import com.example.feature.core.util.withArabicDigits
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.domain.model.TrackablePrayers
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.prayer.presentation.PrayerAction
import com.example.feature.prayer.presentation.PrayerDetailsBottomSheet
import com.example.feature.prayer.presentation.PrayerLogCircle
import com.example.feature.prayer.presentation.PrayerSettingsBottomSheet
import com.example.feature.prayer.presentation.PrayerSunArc
import com.example.feature.prayer.presentation.PrayerUiState
import com.example.feature.prayer.presentation.PrayerViewModel
import com.example.feature.prayer.presentation.isPrayed
import com.example.feature.prayer.presentation.rememberHomePrayerJournal
import com.example.feature.prayer.presentation.rememberPrayerLogActions
import com.example.feature.prayer.presentation.statusOf
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import org.koin.androidx.compose.koinViewModel
import com.example.designsystem.R as DesignR

data class PrayerTime(
    val nameAr: String,
    val nameEn: String,
    val time: String,
    val timestamp: Long = 0,
    val isPast: Boolean = false,
    val isActive: Boolean = false
)

@Composable
fun PrayerScreen(
    viewModel: PrayerViewModel = koinViewModel(),
    onNavigateToQibla: () -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onRetryLocation: (() -> Unit) -> Unit = { it() }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IhsanTheme.colors
    val retry = { viewModel.onAction(PrayerAction.OnRefresh) }
    var showCitySelection by remember { mutableStateOf(false) }
    val messages = rememberIhsanMessages()
    val prayerLog = rememberPrayerLogActions(messages)
    val journal = rememberHomePrayerJournal(uiState.prayerDate)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "title") {
                    IhsanScreenTitle(stringResource(R.string.prayer_tab_title), Modifier.statusBarsPadding()) {
                        IhsanPill(stringResource(R.string.home_hero_qibla_btn), onNavigateToQibla, icon = DesignR.drawable.ihsan_icon_compass)
                        IhsanIconButton(DesignR.drawable.ihsan_icon_gear, stringResource(R.string.settings_prayer_title), {
                            viewModel.onAction(PrayerAction.OnToggleSettingsSheet(true))
                        })
                    }
                }
                if (uiState.prayerTimes.isNotEmpty()) item(key = "hero") {
                    PrayerHero(uiState, onCityClick = { showCitySelection = true })
                }
                if (uiState.showAleppoPreset) item(key = "preset") {
                    TextButton(
                        onClick = { viewModel.onAction(PrayerAction.OnApplyAleppoPreset) },
                        enabled = !uiState.isUpdating,
                        colors = com.example.designsystem.theme.ihsanTextButtonColors()
                    ) { Text("استخدام إعدادات حلب (أم القرى والعصر عند الجمهور)") }
                }
                uiState.error?.let { message -> item(key = "error") {
                    IhsanErrorState(
                        title = stringResource(R.string.ui_prayer_screen_cad288d8), message = message,
                        onRetry = { if (uiState.locationUnavailable) onRetryLocation(retry) else retry() })
                } }
                if (uiState.isLoading && uiState.prayerTimes.isEmpty()) item(key = "loading") { IhsanLoadingState() }
                uiState.scheduleWarning?.let { message -> item(key = "warning") {
                    Text(message, color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                } }
                if (uiState.locationUnavailable) item(key = "location") {
                    IhsanCapabilityState(
                        title = stringResource(R.string.ui_prayer_screen_a3b81a24), body = uiState.locationUnavailableMessage ?: "حدد موقعك أو اختر مدينة لعرض المواقيت",
                        primaryActionLabel = stringResource(R.string.ui_prayer_screen_c37ac6f2), onPrimaryAction = { showCitySelection = true },
                        secondaryActionLabel = stringResource(R.string.home_retry), onSecondaryAction = { onRetryLocation(retry) })
                }
                if (uiState.prayerTimes.isNotEmpty()) item(key = "day") {
                    PrayerDayBrowser(uiState, onShowDay = { viewModel.onAction(PrayerAction.OnShowDay(it)) }) { row, name ->
                        val status = journal.day.statusOf(name)
                        val isToday = uiState.dayOffset == 0
                        val silent = name in uiState.silentPrayers
                        PrayerRow(
                            row = row,
                            isNext = isToday && row.timestamp == uiState.nextPrayerEpochMillis,
                            silent = silent,
                            onOpen = if (isToday) ({ viewModel.onAction(PrayerAction.OnSelectPrayer(row)) }) else null,
                            onBell = {
                                viewModel.onAction(PrayerAction.OnToggleBell(name))
                                messages.show(if (silent) "تنبيه صلاة ${name.arabic} يعمل" else "أذان ${name.arabic} صامت",
                                    actionLabel = "تراجع") { viewModel.onAction(PrayerAction.OnToggleBell(name)) }
                            }
                        ) {
                            if (isToday) PrayerLogCircle(name.arabic, status.isPrayed(),
                                enabled = row.timestamp <= System.currentTimeMillis() && journal.day != null,
                                onToggle = { journal.day?.date?.let { prayerLog.toggle(it, name, status) } })
                            else Spacer(Modifier.size(48.dp))
                        }
                    }
                }
                if (uiState.prayerTimes.isNotEmpty() && uiState.dayOffset == 0) item(key = "summary") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        journal.day?.let { day ->
                            Text(
                                stringResource(R.string.prayer_logged_today, day.performedCount.arabic(), TrackablePrayers.all.size.arabic()),
                                style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center
                            )
                        }
                        TextButton(onOpenJournal, colors = com.example.designsystem.theme.ihsanTextButtonColors()) {
                            Text(stringResource(R.string.ui_prayer_screen_89e546ad))
                        }
                    }
                }
            }
            IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter))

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
                    nextPrayerEpochMillis = uiState.nextPrayerEpochMillis,
                    prayerDate = uiState.prayerDate,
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

/** Next prayer, minutes left, city, and where the day stands on the sun's path. */
@Composable
internal fun PrayerHero(uiState: PrayerUiState, onCityClick: () -> Unit) {
    val colors = IhsanTheme.colors
    val now = System.currentTimeMillis()
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), color = colors.brand, contentColor = colors.onBrand) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 4.dp).semantics(mergeDescendants = true) { }) {
                    Text(
                        "${uiState.nextPrayerName} ${uiState.nextPrayerTime.shortTime()}",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
                    )
                    uiState.nextPrayerEpochMillis?.let {
                        Text(arabicTimeLeft(it - now), style = MaterialTheme.typography.titleMedium, color = colors.goldOnBrand)
                    }
                }
                Row(
                    Modifier.widthIn(max = 160.dp).heightIn(min = 48.dp).clickable(onClickLabel = "تغيير المدينة", onClick = onCityClick)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(painterResource(DesignR.drawable.ihsan_icon_pin), null, Modifier.size(16.dp), tint = colors.onBrandMuted)
                    Text(uiState.locationName, style = MaterialTheme.typography.labelLarge, color = colors.onBrandMuted, maxLines = 2)
                }
            }
            PrayerSunArc(
                points = uiState.prayerTimes.filter { it.nameEn != PrayerName.SUNRISE.english }.map { it.nameAr to it.timestamp },
                sunrise = uiState.prayerTimes.firstOrNull { it.nameEn == PrayerName.SUNRISE.english }?.timestamp,
                now = now,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Seven days back and forward, by arrows or by swiping the timetable. */
@Composable
private fun PrayerDayBrowser(
    uiState: PrayerUiState,
    onShowDay: (Int) -> Unit,
    row: @Composable (PrayerTime, PrayerName) -> Unit
) {
    val colors = IhsanTheme.colors
    val offset = uiState.dayOffset
    val show by rememberUpdatedState(onShowDay)
    val current by rememberUpdatedState(offset)
    val motion = rememberIhsanMotionEnabled()
    Column(
        Modifier.pointerInput(Unit) {
            var travelled = 0f
            detectHorizontalDragGestures(
                onDragStart = { travelled = 0f },
                onDragEnd = {
                    // Right-to-left reading: the next day comes in from the left.
                    if (abs(travelled) > 56.dp.toPx()) show((current + if (travelled > 0) 1 else -1).coerceIn(-7, 7))
                }
            ) { change, amount -> change.consume(); travelled += amount }
        },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IhsanIconButton(DesignR.drawable.ihsan_icon_chevron, stringResource(R.string.prayer_previous_day), { onShowDay(offset - 1) },
                Modifier.scale(scaleX = -1f, scaleY = 1f), enabled = offset > -7)
            Column(
                Modifier.weight(1f).clickable(enabled = offset != 0) { onShowDay(0) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(dayTitle(offset, uiState.shownDate), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                val hijri = currentHijriDateText(uiState.shownDate).withArabicDigits()
                Text(if (offset == 0) hijri else "$hijri · ${stringResource(R.string.prayer_back_to_today)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (offset == 0) colors.textSecondary else colors.accentContent, textAlign = TextAlign.Center)
            }
            IhsanIconButton(DesignR.drawable.ihsan_icon_chevron, stringResource(R.string.prayer_next_day), { onShowDay(offset + 1) },
                enabled = offset < 7)
        }
        AnimatedContent(
            targetState = offset to uiState.shownTimes,
            contentKey = { it.first },
            transitionSpec = {
                if (!motion) fadeIn() togetherWith fadeOut()
                else {
                    val direction = if (targetState.first > initialState.first) -1 else 1
                    (slideInHorizontally { it / 4 * direction } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 * direction } + fadeOut())
                }
            },
            label = "prayer_day"
        ) { (_, times) ->
            IhsanGroupedCard {
                times.forEachIndexed { index, time ->
                    if (index > 0) HorizontalDivider(color = colors.borderSubtle)
                    val name = PrayerName.entries.first { it.english == time.nameEn }
                    if (name.isNotifiable) row(time, name) else SunriseRow(time)
                }
            }
        }
    }
}

@Composable
private fun PrayerRow(
    row: PrayerTime,
    isNext: Boolean,
    silent: Boolean,
    onOpen: (() -> Unit)?,
    onBell: () -> Unit,
    leading: @Composable () -> Unit
) {
    val colors = IhsanTheme.colors
    Row(
        Modifier.fillMaxWidth().background(if (isNext) colors.surfaceMint else colors.surfaceElevated)
            .heightIn(min = 58.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Row(
            Modifier.weight(1f).heightIn(min = 58.dp)
                .then(if (onOpen == null) Modifier else Modifier.clickable(onClickLabel = "تفاصيل صلاة ${row.nameAr}", onClick = onOpen))
                .semantics(mergeDescendants = true) { if (isNext) stateDescription = "الصلاة القادمة" }
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(row.nameAr, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(row.time.shortTime(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        }
        IhsanIconButton(
            if (silent) DesignR.drawable.ihsan_icon_bell_off else DesignR.drawable.ihsan_icon_bell,
            "تنبيه ${row.nameAr}", onBell,
            Modifier.semantics { stateDescription = if (silent) "صامت" else "يعمل" },
            tint = if (silent) colors.textSecondary else colors.accentContent
        )
    }
}

@Composable
private fun SunriseRow(row: PrayerTime) {
    val colors = IhsanTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 38.dp).padding(start = 6.dp, end = 54.dp).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(width = 48.dp, height = 24.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(DesignR.drawable.ihsan_icon_sunrise), null, Modifier.size(18.dp), tint = colors.textSecondary)
        }
        Text(row.nameAr, Modifier.weight(1f).padding(horizontal = 6.dp), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Text(row.time.shortTime(), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
    }
}

private fun dayTitle(offset: Int, date: LocalDate?): String {
    val weekday = (date ?: LocalDate.now()).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("ar"))
    return when (offset) {
        0 -> "اليوم، $weekday"
        1 -> "غدًا، $weekday"
        -1 -> "أمس، $weekday"
        else -> weekday
    }
}

/** "04:21 م" → "٤:٢١ م"; keeps a leading "غدًا". */
internal fun String.shortTime(): String = replace(Regex("(^|\\s)[0٠](?=[0-9٠-٩])"), "$1").withArabicDigits()

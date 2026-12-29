package com.example.feature.dashboard

import com.example.feature.dashboard.presentation.components.HomeAzkarProgress
import com.example.feature.dashboard.presentation.components.HomeDayCard
import com.example.feature.dashboard.presentation.components.HomeAzkarNow
import com.example.feature.dashboard.presentation.components.HomeResumeQuran
import com.example.feature.dashboard.presentation.components.HomePrayerPrompt
import com.example.feature.dashboard.presentation.components.HomePrayerHero
import com.example.feature.dashboard.presentation.components.HomeTodayHeader
import com.example.feature.dashboard.presentation.components.HomePrayerCell
import java.time.ZoneId
import java.time.LocalTime
import java.time.LocalDate
import java.time.Instant
import com.example.designsystem.R as DesignR
import com.example.feature.quran.presentation.rememberPageAnchors
import com.example.feature.quran.presentation.pageNumberFor
import com.example.feature.prayer.presentation.statusOf
import com.example.feature.prayer.presentation.rememberPrayerLogActions
import com.example.feature.prayer.presentation.isPrayed
import com.example.feature.prayer.presentation.PrayerLogCircle
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.core.util.withArabicDigits
import com.example.feature.core.util.arabicTimeLeft
import com.example.feature.core.util.arabic
import com.example.feature.azkar.domain.model.AzkarPeriod
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import com.example.designsystem.component.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.dashboard.presentation.HomeDashboardAction
import com.example.feature.dashboard.presentation.HomeDashboardViewModel
import com.example.feature.dashboard.presentation.components.HomeDiscoverServicesGrid
import com.example.feature.dashboard.presentation.components.HomeRefreshErrorNotice
import com.example.feature.dashboard.presentation.components.HomeSectionStateNotice
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.prayer.presentation.HomePrayerJournalSummary
import com.example.feature.prayer.presentation.PrayerDetailsBottomSheet
import com.example.feature.prayer.presentation.PrayerSettingsBottomSheet
import com.example.feature.prayer.presentation.rememberHomePrayerJournal
import com.example.feature.ui.hasForegroundLocationPermission
import com.example.feature.live.LiveMosqueChoiceCard
import com.example.feature.live.LiveSourceType
import org.koin.androidx.compose.koinViewModel

@androidx.compose.runtime.Immutable
data class HomeIslamicAction(
    val title: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun HomeDashboardScreen(
    viewModel: HomeDashboardViewModel = koinViewModel(),
    onNavigateToServices: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onNavigateToVisit: () -> Unit = {},
    onNavigateToQuran: () -> Unit = {},
    onNavigateToAzkar: () -> Unit = {},
    onNavigateToAzkarPeriod: (AzkarPeriod) -> Unit = { onNavigateToAzkar() },
    onNavigateToHadith: () -> Unit = {},
    onNavigateToDua: () -> Unit = {},
    onNavigateToDonations: () -> Unit = {},
    onNavigateToQibla: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToPrayer: () -> Unit = {},
    onNavigateToAsma: () -> Unit = {},
    onNavigateToDailyActivities: () -> Unit = {},
    onNavigateToTasbih: () -> Unit = {},
    onNavigateToHaramLive: () -> Unit = {},
    onNavigateToNabawiLive: () -> Unit = {},
    onNavigateToRamadan: () -> Unit = {},
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToPrayerJournal: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToSanhya: () -> Unit = {},
    onNavigateToNabiIhsan: () -> Unit = {},
    onNavigateToFahm: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onNavigateToIhsanPlusDaily: (() -> Unit)? = null,
    onContinueLastRead: (surahId: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    onRetryLocation: (() -> Unit) -> Unit = { it() },
    onOpenService: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLiveChooser by remember { mutableStateOf(false) }

    val onActionClick: (String) -> Unit = remember(
        onNavigateToQibla, onNavigateToQuran, onNavigateToAzkar,
        onNavigateToDua, onNavigateToHadith, onNavigateToAsma,
        onNavigateToTasbih, onNavigateToHaramLive, onNavigateToNabawiLive,
        onNavigateToPrayer, onNavigateToSearch, onNavigateToDailyActivities,
        onNavigateToReminders, onNavigateToStatistics, onNavigateToDonations,
        onNavigateToSanhya, onNavigateToNabiIhsan, onNavigateToFahm, onNavigateToCalendar, onOpenService
    ) {
        { route ->
            when (route) {
                "calendar" -> onNavigateToCalendar()
                "fahm" -> onNavigateToFahm()
                "nabi_ihsan" -> onNavigateToNabiIhsan()
                "sanhya" -> onNavigateToSanhya()
                "qibla" -> onNavigateToQibla()
                "quran" -> onNavigateToQuran()
                "azkar" -> onNavigateToAzkar()
                "dua" -> onNavigateToDua()
                "hadith" -> onNavigateToHadith()
                "asma" -> onNavigateToAsma()
                "tasbih" -> onNavigateToTasbih()
                "haram" -> onNavigateToHaramLive()
                "nabawi" -> onNavigateToNabawiLive()
                "prayer" -> onNavigateToPrayer()
                "search" -> onNavigateToSearch()
                "daily" -> onNavigateToDailyActivities()
                "reminders" -> onNavigateToReminders()
                "statistics" -> onNavigateToStatistics()
                "donations" -> onNavigateToDonations()
                "live_chooser" -> showLiveChooser = true
                else -> onOpenService(route)
            }
        }
    }

    val data = uiState.data
    val prayerJournal = rememberHomePrayerJournal(data.prayerDate)
    val messages = rememberIhsanMessages()
    val prayerLog = rememberPrayerLogActions(messages)
    val pageAnchors = rememberPageAnchors()
    val now = System.currentTimeMillis()
    val cells = data.allPrayers.filter { it.nameEn != PrayerName.SUNRISE.english }.map { prayer ->
        HomePrayerCell(
            name = prayer.nameAr,
            time = prayer.time.shortClock(withPeriod = false),
            isNext = prayer.timestamp == data.nextPrayerEpochMillis,
            isDue = prayer.timestamp <= now,
            isLogged = prayerJournal.day.statusOf(prayerNamed(prayer.nameAr)).isPrayed()
        )
    }
    val logDate = prayerJournal.day?.date
    val logPrayer: (String) -> Unit = { name ->
        if (logDate != null) prayerNamed(name).let { prayerLog.toggle(logDate, it, prayerJournal.day.statusOf(it)) }
    }
    val pending = cells.lastOrNull { it.isDue && prayerJournal.day.statusOf(prayerNamed(it.name)) == null }
    val period = currentAzkarPeriod(data.allPrayers.firstOrNull { it.nameEn == PrayerName.ASR.english }?.timestamp)
    val azkar = (uiState.dhikr as? HomeSectionState.Content)?.value?.periods.orEmpty()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 640.dp).fillMaxSize(),
            state = rememberLazyListState(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "home_header") {
                Box(Modifier.statusBarsPadding()) {
                    HomeTodayHeader(
                        // Same source as the other screens so the user's ±day adjustment applies here too.
                        date = weekdayName(data.prayerDate) + "، " +
                            com.example.feature.core.util.currentHijriDateText(data.prayerDate).withArabicDigits(),
                        city = data.location.substringBefore(" ("),
                        onCityClick = { viewModel.onAction(HomeDashboardAction.OnShowCitySelection) },
                        onSearchClick = onNavigateToServices
                    )
                }
            }
            item(key = "home_prayer") {
                HomePrayerHero(
                    nextPrayer = if (data.nextPrayerName.isBlank()) "" else
                        "${data.nextPrayerName} ${data.nextPrayerTimeLabel.shortClock()}",
                    countdown = data.nextPrayerEpochMillis?.let { arabicTimeLeft(it - now) }.orEmpty(),
                    prayers = cells,
                    onOpenPrayer = onNavigateToPrayer,
                    onPrayerClick = { name ->
                        viewModel.onAction(HomeDashboardAction.OnPrayerClick(data.allPrayers.indexOfFirst { it.nameAr == name }))
                    }
                )
            }
            val prayerState = uiState.prayer
            if (uiState.refreshErrorMessage != null || prayerState is HomeSectionState.Error) item(key = "home_notices") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.refreshErrorMessage?.let { HomeRefreshErrorNotice(it, onRetry = { viewModel.onAction(HomeDashboardAction.OnRefresh) }) }
                    val retryPrayer = { onRetryLocation { viewModel.onAction(HomeDashboardAction.OnRetryPrayer) } }
                    if (prayerState is HomeSectionState.Error && !hasForegroundLocationPermission(context)) {
                        IhsanContentCard {
                            Text(stringResource(R.string.prayer_location_required), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.prayer_location_required_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = IhsanTheme.colors.textSecondary
                            )
                            IhsanPrimaryButton(retryPrayer, Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.home_retry))
                            }
                            TextButton(
                                onClick = { viewModel.onAction(HomeDashboardAction.OnShowCitySelection) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.ui_location_permission_screen_21b38df6)) }
                        }
                    } else {
                        HomeSectionStateNotice(prayerState, onRetry = retryPrayer)
                    }
                }
            }
            if (cells.isNotEmpty() && prayerJournal.day != null) item(key = "home_prayer_prompt") {
                HomePrayerPrompt(pending?.name, anyDue = cells.any { it.isDue }) { pending?.let { logPrayer(it.name) } }
            }
            item(key = "home_quran") {
                val surah = data.lastReadSurahId
                val ayah = data.lastReadAyahNumber
                when {
                    surah != null && ayah != null -> HomeResumeQuran(
                        stringResource(R.string.home_resume_surah, data.lastReadSurahName.orEmpty().removePrefix("سورة ")),
                        pageAnchors?.let { stringResource(R.string.home_resume_detail, ayah.arabic(), it.pageNumberFor(surah, ayah).arabic()) }
                            ?: stringResource(R.string.home_quran_ayah_format, ayah.arabic()),
                        onClick = { onContinueLastRead(surah, ayah) }
                    )
                    uiState.quran is HomeSectionState.Error -> HomeResumeQuran(
                        stringResource(R.string.home_quran_position_error), stringResource(R.string.common_retry),
                        onClick = { viewModel.onAction(HomeDashboardAction.OnRefresh) })
                    uiState.quran is HomeSectionState.Loading -> HomeResumeQuran(
                        stringResource(R.string.polish_service_quran), stringResource(R.string.home_quran_position_loading), onClick = onNavigateToQuran)
                    else -> HomeResumeQuran(
                        stringResource(R.string.home_quran_start_title), stringResource(R.string.home_quran_browse_surahs), onClick = onNavigateToQuran)
                }
            }
            item(key = "home_azkar") {
                val progress = azkar[period.category]
                HomeAzkarNow(period.category, progress?.done ?: 0, progress?.total ?: 0, period.icon()) {
                    onNavigateToAzkarPeriod(period)
                }
            }
            item(key = "home_ramadan") { com.example.feature.ramadan.RamadanHomeEntry(onOpen = onNavigateToRamadan) }
            item(key = "home_services") {
                HomeDiscoverServicesGrid(onActionClick, onViewAll = onNavigateToServices)
            }
            item(key = "home_day") {
                HomeDayCard(
                    prayers = cells,
                    azkar = listOf(AzkarPeriod.MORNING, AzkarPeriod.EVENING).mapNotNull { row ->
                        azkar[row.category]?.let { HomeAzkarProgress(row.name, row.category, it.done, it.total) }
                    },
                    onOpenLog = onNavigateToPrayerJournal,
                    onOpenAzkar = { key -> AzkarPeriod.from(key)?.let(onNavigateToAzkarPeriod) }
                ) { cell ->
                    PrayerLogCircle(cell.name, cell.isLogged, enabled = cell.isDue && logDate != null, onToggle = { logPrayer(cell.name) })
                }
            }
        }
        IhsanMessageHost(messages, Modifier.align(Alignment.BottomCenter))
    }

    if (showLiveChooser) {
        AlertDialog(
            onDismissRequest = { showLiveChooser = false },
            title = { Text(stringResource(R.string.home_live_chooser_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.home_live_chooser_body))
                    LiveMosqueChoiceCard(LiveSourceType.HARAM) {
                        showLiveChooser = false
                        onNavigateToHaramLive()
                    }
                    LiveMosqueChoiceCard(LiveSourceType.NABAWI) {
                        showLiveChooser = false
                        onNavigateToNabawiLive()
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLiveChooser = false },
                    colors = com.example.designsystem.theme.ihsanTextButtonColors()
                ) { Text(stringResource(R.string.common_close)) }
            }
        )
    }

    uiState.data.selectedPrayerIndex?.let { index ->
        val selectedPrayer = uiState.data.allPrayers.getOrNull(index)
        if (selectedPrayer != null) {
            PrayerDetailsBottomSheet(
                selectedPrayer = selectedPrayer,
                allPrayers = uiState.data.allPrayers,
                location = uiState.data.location,
                countdown = uiState.data.nextPrayerTimeLeft,
                nextPrayerEpochMillis = data.nextPrayerEpochMillis,
                prayerDate = data.prayerDate,
                onDismiss = { viewModel.onAction(HomeDashboardAction.OnDismissPrayerDetails) },
                onNavigateToFullPrayer = {
                    viewModel.onAction(HomeDashboardAction.OnDismissPrayerDetails)
                    onNavigateToPrayer()
                },
                onSettingsClick = {
                    viewModel.onAction(HomeDashboardAction.OnDismissPrayerDetails)
                    viewModel.onAction(HomeDashboardAction.OnShowPrayerSettings)
                },
                onUpdatePrePrayer = { mins ->
                    viewModel.onAction(HomeDashboardAction.OnUpdatePrePrayerNotification(mins))
                },
                onUpdateIqamah = { mins ->
                    viewModel.onAction(HomeDashboardAction.OnUpdateIqamahNotification(mins))
                }
            )
        }
    }

    if (uiState.data.isPrayerSettingsVisible) {
        PrayerSettingsBottomSheet(
            onDismiss = { viewModel.onAction(HomeDashboardAction.OnDismissPrayerSettings) },
            onUpdateMethod = { viewModel.onAction(HomeDashboardAction.OnUpdateCalculationMethod(it)) },
            onUpdateMadhab = { viewModel.onAction(HomeDashboardAction.OnUpdateMadhab(it)) },
            onUpdateLocationMode = { viewModel.onAction(HomeDashboardAction.OnUpdateLocationMode(it)) },
            onUpdateSound = { viewModel.onAction(HomeDashboardAction.OnUpdateNotificationSound(it)) },
            onUpdatePrePrayer = { viewModel.onAction(HomeDashboardAction.OnUpdatePrePrayerNotification(it)) },
            onSelectCityClick = {
                viewModel.onAction(HomeDashboardAction.OnDismissPrayerSettings)
                viewModel.onAction(HomeDashboardAction.OnShowCitySelection)
            }
        )
    }

    if (uiState.data.isCitySelectionVisible) {
        CitySelectionBottomSheet(
            onDismiss = { viewModel.onAction(HomeDashboardAction.OnDismissCitySelection) },
            onCitySelected = { city ->
                viewModel.onAction(HomeDashboardAction.OnSelectCity(city.name, city.lat, city.lng))
            }
        )
    }
}

private fun prayerNamed(arabic: String): PrayerName = PrayerName.entries.first { it.arabic == arabic }

/** "04:21 م" → "٤:٢١ م". */
private fun String.shortClock(withPeriod: Boolean = true): String =
    (if (withPeriod) this else substringBefore(' ')).removePrefix("0").withArabicDigits()

private fun weekdayName(date: LocalDate?): String = (date ?: LocalDate.now())
    .dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("ar"))

private fun currentAzkarPeriod(asrEpochMillis: Long?): AzkarPeriod {
    val clock = LocalTime.now()
    val asr = asrEpochMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
    return AzkarPeriod.current(clock.hour * 60 + clock.minute, asr?.let { it.hour * 60 + it.minute })
}

internal fun AzkarPeriod.icon(): Int = when (this) {
    AzkarPeriod.MORNING -> DesignR.drawable.ihsan_icon_sunrise
    AzkarPeriod.EVENING -> DesignR.drawable.ihsan_icon_sunset
    AzkarPeriod.AFTER_PRAYER -> DesignR.drawable.ihsan_icon_beads
    AzkarPeriod.SLEEP -> DesignR.drawable.ihsan_icon_moon
}

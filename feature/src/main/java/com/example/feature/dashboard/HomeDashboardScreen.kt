package com.example.feature.dashboard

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.notification.UserMessageNotifier
import com.example.feature.dashboard.presentation.HomeDashboardAction
import com.example.feature.dashboard.presentation.HomeDashboardViewModel
import com.example.feature.dashboard.presentation.components.HomeContextualHero
import com.example.feature.dashboard.presentation.components.HomeBento
import com.example.feature.dashboard.presentation.components.HomeDailyJourneyCard
import com.example.feature.dashboard.presentation.components.HomeDiscoverServicesGrid
import com.example.feature.dashboard.presentation.components.HomeEhsanCommunityCard
import com.example.feature.dashboard.presentation.components.HomeQuranContinueCard
import com.example.feature.dashboard.presentation.components.HomeRefreshErrorNotice
import com.example.feature.dashboard.presentation.components.HomeSectionStateNotice
import com.example.feature.dashboard.presentation.components.HomeLiveStreamCard
import com.example.feature.dashboard.presentation.components.HomeNextPrayerCard
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.prayer.presentation.PrayerDetailsBottomSheet
import com.example.feature.prayer.presentation.PrayerSettingsBottomSheet
import com.example.feature.prayer.domain.repository.ManualPrayerLogRepository
import com.example.feature.live.LiveMosqueChoiceCard
import com.example.feature.live.LiveSourceType
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.LocalDate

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
    onContinueLastRead: (surahId: Int, ayahNumber: Int) -> Unit = { _, _ -> }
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
        onNavigateToSanhya, onNavigateToNabiIhsan, onNavigateToFahm, onNavigateToCalendar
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
                else -> UserMessageNotifier.notify(
                    context,
                    context.getString(R.string.ui_home_dashboard_screen_74f9a170)
                )
            }
        }
    }

    val prayerLogRepo: ManualPrayerLogRepository = koinInject()
    val today by com.example.feature.core.util.rememberCurrentDate()
    val todayPrayerSummary by remember(today, prayerLogRepo) {
        prayerLogRepo.observeDay(today)
    }.collectAsStateWithLifecycle(initialValue = null)

    val data = uiState.data
    val activePrayer = data.allPrayers.firstOrNull { it.isActive }
    val listState = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), state = listState,
        contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "home_bento") {
            HomeBento(uiState, onNavigateToSearch, onNavigateToReminders, onNavigateToQuran,
                onContinueLastRead, onNavigateToAzkar, onNavigateToTasbih, onNavigateToHadith,
                onNavigateToDonations, onRetry = { viewModel.onAction(HomeDashboardAction.OnRefresh) })
        }
        item(key = "home_community") {
            HomeEhsanCommunityCard(
                onNavigateToDonations = onNavigateToDonations,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                offersCount = data.communityOffersCount,
                requestsCount = data.communityRequestsCount,
                userOffersCount = data.userOffersCount,
                userRequestsCount = data.userRequestsCount,
                demoOffersCount = data.demoOffersCount,
                demoRequestsCount = data.demoRequestsCount
            )
        }
        item(key = "home_header_prayer") { Box(Modifier.ihsanStaggeredEntrance(0)) {
            HomeContextualHero(
                location = data.location,
                // Same source as the other screens so the user's ±day adjustment applies here too.
                hijriDate = com.example.feature.core.util.currentHijriDateText(),
                currentPrayerName = activePrayer?.nameAr.orEmpty(),
                countdownText = data.nextPrayerTimeLeft,
                nextPrayerName = data.nextPrayerName,
                nextPrayerTime = data.nextPrayerTimeLabel,
                dailyVerseText = data.dailyVerse,
                dailyVerseSource = data.dailyVerseSource,
                onNotificationClick = onNavigateToReminders,
                onSearchClick = onNavigateToSearch,
                onQiblaClick = onNavigateToQibla,
                onPrayerClick = {
                    val prayerIdx = data.allPrayers.indexOfFirst { it.timestamp == data.nextPrayerEpochMillis }.takeIf { it >= 0 }
                        ?: data.allPrayers.indexOfFirst { it.nameAr == data.nextPrayerName }.takeIf { it >= 0 }
                        ?: data.allPrayers.indexOfFirst { it.isActive }.takeIf { it >= 0 }
                        ?: 0
                    if (data.allPrayers.isNotEmpty()) {
                        viewModel.onAction(HomeDashboardAction.OnPrayerClick(prayerIdx))
                    } else {
                        onNavigateToPrayer()
                    }
                },
                onLocationClick = { viewModel.onAction(HomeDashboardAction.OnShowCitySelection) },
                userName = data.userName,
                showGreeting = false
            )
        } }
        item(key = "home_next_prayer") { Box(Modifier.ihsanStaggeredEntrance(1)) {
            HomeNextPrayerCard(
                nextPrayerName = data.nextPrayerName,
                nextPrayerTime = data.nextPrayerTimeLabel,
                countdown = data.nextPrayerTimeLeft,
                progress = data.prayerProgress,
                prayers = data.allPrayers,
                nextPrayerEpochMillis = data.nextPrayerEpochMillis,
                onClick = onNavigateToPrayer,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        } }
        item(key = "home_notices") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                uiState.refreshErrorMessage?.let { HomeRefreshErrorNotice(it, onRetry = { viewModel.onAction(HomeDashboardAction.OnRefresh) }) }
                HomeSectionStateNotice(uiState.prayer, onRetry = { viewModel.onAction(HomeDashboardAction.OnRetryPrayer) })
            }
        }
        item(key = "home_services") { Box(Modifier.ihsanStaggeredEntrance(2)) {
            HomeDiscoverServicesGrid(onActionClick, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), onNavigateToServices)
        } }
        item(key = "home_journey") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                HomeDailyJourneyCard(
                    onGoToChecklist = onNavigateToDailyActivities,
                    activities = data.dailyActivities,
                    onPrayerClick = onNavigateToPrayerJournal,
                    onQuranClick = onNavigateToQuran,
                    onAzkarClick = onNavigateToAzkar,
                    prayerCurrent = todayPrayerSummary?.performedCount,
                    prayerTarget = 5
                )
            }
        }
        item(key = "home_goals") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                com.example.feature.goals.GoalsHomeSummary(onNavigateToGoals)
            }
        }
        item(key = "home_qibla") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                IhsanActionCard(stringResource(R.string.home_hero_qibla_btn), stringResource(R.string.ui_home_dashboard_screen_170da7a1), Icons.Outlined.Explore, onNavigateToQibla)
            }
        }
        if (data.allPrayers.isNotEmpty()) item(key = "home_timeline") {
            IhsanPrayerTimeline(data.allPrayers.filter { it.nameEn != "Sunrise" }.map {
                IhsanPrayerTimelineItem(it.nameEn, it.nameAr, it.time, it.timestamp == data.nextPrayerEpochMillis, it.isPast)
            }, onNavigateToPrayer, Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        }
        item(key = "home_journals") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                com.example.feature.prayer.presentation.HomePrayerJournalSummary(onOpen = onNavigateToPrayerJournal)
                com.example.feature.ramadan.RamadanHomeEntry(onOpen = onNavigateToRamadan)
            }
        }
        item(key = "home_discover") {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HomeLiveStreamCard(onLiveClick = { showLiveChooser = true })
                IhsanActionCard(stringResource(R.string.ui_home_dashboard_screen_f1219908), stringResource(R.string.ui_home_dashboard_screen_25d27aa7), Icons.Outlined.Map,
                    { com.example.feature.core.util.openNearbyMosques(context) })
                IhsanActionCard(stringResource(R.string.ui_home_dashboard_screen_931a1138), stringResource(R.string.ui_home_dashboard_screen_6810b1d7), Icons.Outlined.TravelExplore, onNavigateToVisit)
            }
        }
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

@Preview(name = "Home Screen Light", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun HomeDashboardPreviewLight() {
    IhsanTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                HomeContextualHero(
                    location = "المدينة المنورة",
                    hijriDate = "14 رمضان 1447 هـ",
                    currentPrayerName = "الظهر",
                    countdownText = "00:45:12",
                    nextPrayerName = "العصر",
                    nextPrayerTime = "03:10 م",
                    dailyVerseText = "",
                    dailyVerseSource = "",
                    onNotificationClick = {},
                    onSearchClick = {},
                    onQiblaClick = {}
                )
                HomeDiscoverServicesGrid(
                    onServiceClick = {},
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HomeQuranContinueCard(
                        surahName = "البقرة",
                        surahId = 2,
                        ayahNumber = 20,
                        onContinueClick = { _, _ -> },
                        onStartQuranClick = {}
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HomeDailyJourneyCard(
                        onGoToChecklist = {},
                        activities = listOf(
                            DailyActivityItemData("quran", "الورد القرآني", 0, 1, "جزء", false, "quran_list"),
                            DailyActivityItemData("azkar", "الأذكار", 0, 2, "مرة", false, "azkar_screen")
                        )
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    IhsanDailyGoalCard(
                        title = "أهدافك اليومية",
                        count = 0,
                        target = 1,
                        onOpen = {}
                    )
                }
            }
            IhsanBottomNavigation(
                destinations = listOf(
                    IhsanBottomNavDestination("الرئيسية", Icons.Outlined.Home, Icons.Outlined.Home),
                    IhsanBottomNavDestination("إحسان", Icons.Outlined.FavoriteBorder, Icons.Outlined.Favorite),
                    IhsanBottomNavDestination("الملف الشخصي", Icons.Outlined.Person, Icons.Outlined.Person)
                ),
                selectedIndex = 0,
                onDestinationSelected = {}
            )
        }
    }
}

@Preview(name = "Home Screen 393dp", locale = "ar", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun HomeDashboardPreview393() {
    HomeDashboardPreviewLight()
}

@Preview(name = "Home Screen 412dp", locale = "ar", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun HomeDashboardPreview412() {
    HomeDashboardPreviewLight()
}

@Preview(name = "Home Screen Dark", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun HomeDashboardPreviewDark() {
    IhsanTheme(darkTheme = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                HomeContextualHero(
                    location = "حلب",
                    hijriDate = "23 جمادى الأولى 1448",
                    currentPrayerName = "—",
                    countdownText = "01:04:07",
                    nextPrayerName = "العصر",
                    nextPrayerTime = "03:10 م",
                    dailyVerseText = "",
                    dailyVerseSource = "",
                    onNotificationClick = {},
                    onSearchClick = {},
                    onQiblaClick = {}
                )
                HomeDiscoverServicesGrid(
                    onServiceClick = {},
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HomeQuranContinueCard(
                        surahName = "البقرة",
                        surahId = 2,
                        ayahNumber = 20,
                        onContinueClick = { _, _ -> },
                        onStartQuranClick = {}
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HomeDailyJourneyCard(
                        onGoToChecklist = {},
                        activities = listOf(
                            DailyActivityItemData("quran", "الورد القرآني", 0, 1, "جزء", false, "quran_list"),
                            DailyActivityItemData("azkar", "الأذكار", 0, 2, "مرة", false, "azkar_screen")
                        )
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    IhsanDailyGoalCard(
                        title = "أهدافك اليومية",
                        count = 0,
                        target = 1,
                        onOpen = {}
                    )
                }
            }
            IhsanBottomNavigation(
                destinations = listOf(
                    IhsanBottomNavDestination("الرئيسية", Icons.Outlined.Home, Icons.Outlined.Home),
                    IhsanBottomNavDestination("إحسان", Icons.Outlined.FavoriteBorder, Icons.Outlined.Favorite),
                    IhsanBottomNavDestination("الملف الشخصي", Icons.Outlined.Person, Icons.Outlined.Person)
                ),
                selectedIndex = 0,
                onDestinationSelected = {}
            )
        }
    }
}

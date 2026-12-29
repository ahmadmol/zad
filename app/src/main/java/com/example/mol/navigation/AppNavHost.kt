package com.example.mol.navigation

import com.example.feature.ehsan.presentation.ContributionsScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.feature.asma.presentation.AsmaScreen
import com.example.feature.azkar.AzkarScreen
import com.example.feature.azkar.presentation.AzkarViewModel
import com.example.feature.dashboard.DailyActivitiesScreen
import com.example.feature.dashboard.GlobalSearchScreen
import com.example.feature.dashboard.HomeDashboardScreen
import com.example.feature.duas.DuaDetailScreen
import com.example.feature.duas.DuaScreen
import com.example.feature.duas.presentation.DuaAction
import com.example.feature.duas.presentation.DuaViewModel
import com.example.feature.hadith.presentation.HadithScreen
import com.example.feature.hadith.presentation.HadithViewModel
import com.example.feature.ehsan.presentation.AddEhsanScreen
import com.example.feature.ehsan.presentation.IhsanDetailsScreen
import com.example.feature.ehsan.presentation.RequestHelpScreen
import com.example.feature.settings.presentation.SettingsViewModel
import com.example.feature.statistics.presentation.StatisticsViewModel
import com.example.feature.prayer.PrayerScreen
import com.example.feature.profile.DonationHistoryScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.presentation.EditProfileScreen
import com.example.feature.qibla.presentation.QiblaScreen
import com.example.feature.tasbih.presentation.TasbihScreen
import com.example.feature.live.LiveStreamScreen
import com.example.feature.live.LiveStreamSources
import com.example.feature.live.LiveSourceType
import com.example.feature.quran.presentation.QuranAction
import com.example.feature.quran.presentation.QuranListScreen
import com.example.feature.quran.presentation.ReadingJourneyScreen
import com.example.feature.quran.presentation.QuranReaderScreen
import com.example.feature.quran.presentation.QuranViewModel
import com.example.feature.reminders.RemindersScreen
import androidx.compose.runtime.LaunchedEffect
import com.example.feature.settings.SettingsScreen
import com.example.feature.dashboard.presentation.HomeDashboardAction
import com.example.feature.dashboard.presentation.HomeDashboardViewModel
import com.example.feature.statistics.StatisticsScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.splashScreen.SplashScreen
import com.example.feature.ui.LocationPermissionScreen
import com.example.feature.ui.hasForegroundLocationPermission
import com.example.feature.ihsanplus.integration.flags.IhsanPlusFeatureFlags
import com.example.feature.ihsanplus.integration.presentation.ControlledDailyExperienceScreen
import com.example.feature.sanhya.presentation.SanhyaEpisodesScreen
import com.example.feature.sanhya.presentation.SanhyaFavoritesScreen
import com.example.feature.sanhya.presentation.SanhyaMainScreen
import com.example.feature.sanhya.presentation.SanhyaQuranVersesScreen
import com.example.feature.sanhya.presentation.SanhyaSearchResultsScreen
import com.example.feature.sanhya.presentation.SanhyaSettingsScreen
import com.example.feature.sanhya.presentation.SanhyaStoryDetailScreen
import com.example.feature.sanhya.presentation.SanhyaViewModel
import com.example.feature.sanhya.presentation.SanhyaWatchLaterScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanEpisodeDetailScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanEpisodesScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanFavoritesScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanMainScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanRecipeDetailScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanRecipesScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanSearchScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanSettingsScreen
import com.example.feature.nabiihsan.presentation.NabiIhsanViewModel
import com.example.feature.nabiihsan.presentation.NabiIhsanWatchLaterScreen
import com.example.feature.fahmanallah.presentation.FahmAboutScreen
import com.example.feature.fahmanallah.presentation.FahmCompletionScreen
import com.example.feature.fahmanallah.presentation.FahmEpisodeDetailScreen
import com.example.feature.fahmanallah.presentation.FahmEpisodesScreen
import com.example.feature.fahmanallah.presentation.FahmJourneyScreen
import com.example.feature.fahmanallah.presentation.FahmMainScreen
import com.example.feature.fahmanallah.presentation.FahmSavedScreen
import com.example.feature.fahmanallah.presentation.FahmSearchScreen
import com.example.feature.fahmanallah.presentation.FahmSettingsScreen
import com.example.feature.fahmanallah.presentation.FahmStationsScreen
import com.example.feature.fahmanallah.presentation.FahmViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier,
    onStartupResolved: () -> Unit = {},
    onLocationSetupCompleted: () -> Unit = {},
    skipLocationSetup: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val locationOptional = androidx.compose.runtime.rememberUpdatedState(skipLocationSetup)
    val openService: (String) -> Unit = { key ->
        if (key == "mosques") com.example.feature.core.util.openNearbyMosques(context)
        else serviceDestinationRoute(key)?.let { destination ->
            navController.navigateRespectingTabs(destination)
        }
    }
    val retryLocation: (() -> Unit) -> Unit = { retry ->
        if (hasForegroundLocationPermission(context)) {
            retry()
        } else {
            navController.navigate(Screen.LocationPermission.retryRoute) { launchSingleTop = true }
        }
    }
    // Motion rules §4: forward host transitions are None (each PageSurface draws its own entrance);
    // back and predictive back slide toward End with a fade and never scale the previous screen.
    NavHost(
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None },
        popEnterTransition = { pagePopEnter() },
        popExitTransition = { pagePopExit() },
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(
            route = Screen.Splash.route,
            // The root bottom bar becomes visible as soon as Home is selected.
            // Remove Splash immediately instead of fading it above that bar.
            exitTransition = { androidx.compose.animation.ExitTransition.None },
            popExitTransition = { androidx.compose.animation.ExitTransition.None }
        ) {
            SplashScreen(
                onStartupResolved = onStartupResolved,
                onNavigateToOnboarding = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToMain = {
                    val route = if (locationOptional.value || hasForegroundLocationPermission(context)) {
                        Screen.Home.route
                    } else Screen.LocationPermission.route
                    navController.navigate(route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        ihsanComposable(route = Screen.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(Screen.LocationPermission.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        ihsanComposable(
            route = Screen.LocationPermission.pattern,
            arguments = listOf(navArgument(Screen.LocationPermission.retryArgument) {
                type = NavType.BoolType
                defaultValue = false
            })
        ) { entry ->
            val isRetry = entry.arguments?.getBoolean(Screen.LocationPermission.retryArgument) == true
            LocationPermissionScreen(
                onBack = if (isRetry) ({ navController.popBackStack() }) else null,
                onContinue = {
                    onLocationSetupCompleted()
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.LocationPermission.pattern) { inclusive = true }
                        }
                    }
                }
            )
        }

        ihsanComposable(route = Screen.DailyGoals.route) {
            com.example.feature.goals.DailyGoalsScreen(onBack = { navController.popBackStack() })
        }
        ihsanComposable(route = Screen.Support.route) {
            com.example.feature.support.SupportScreen(onBack = { navController.popBackStack() })
        }
        ihsanComposable(route = Screen.HaramainVisit.route) {
            com.example.feature.visit.HaramainVisitScreen(onBack = { navController.popBackStack() })
        }
        ihsanComposable(route = Screen.Services.route) {
            com.example.feature.dashboard.presentation.components.AllServicesScreen(
                onBack = { navController.popBackStack() },
                onServiceClick = openService)
        }
        ihsanComposable(route = Screen.Home.route) {
            HomeDashboardScreen(
                onOpenService = openService,
                onNavigateToServices = { navController.navigate(Screen.Services.route) { launchSingleTop = true } },
                onNavigateToGoals = { navController.navigate(Screen.DailyGoals.route) { launchSingleTop = true } },
                onNavigateToVisit = { navController.navigate(Screen.HaramainVisit.route) { launchSingleTop = true } },
                onNavigateToQuran = { navController.navigateRespectingTabs(Screen.Quran.route) },
                onNavigateToAzkar = { navController.navigateRespectingTabs(Screen.Azkar.route) },
                onNavigateToAzkarPeriod = { navController.navigateRespectingTabs(Screen.Azkar.period(it)) },
                onNavigateToHadith = { navController.navigate(Screen.Hadith.route) },
                onNavigateToDua = { navController.navigate(Screen.Dua.route) },
                onNavigateToDonations = { navController.navigate(Screen.Donations.route) { launchSingleTop = true } },
                onNavigateToQibla = { navController.navigate(Screen.Qibla.route) },
                onNavigateToSearch = { navController.navigate(Screen.GlobalSearch.route) },
                onNavigateToReminders = { navController.navigate(Screen.Reminders.route) },
                onNavigateToPrayer = { navController.navigateRespectingTabs(Screen.Prayer.route) },
                onNavigateToAsma = { navController.navigate(Screen.Asma.route) },
                onNavigateToDailyActivities = { navController.navigate(Screen.DailyActivities.route) },
                onNavigateToTasbih = { navController.navigate(Screen.Tasbih.route) },
                onNavigateToHaramLive = { navController.navigate(Screen.HaramLive.route) },
                onNavigateToNabawiLive = { navController.navigate(Screen.NabawiLive.route) },
                onNavigateToRamadan = { navController.navigate(Screen.RamadanHub.route) },
                onNavigateToCalendar = { navController.navigate(Screen.IslamicCalendar.route) },
                onNavigateToPrayerJournal = { navController.navigate(Screen.PrayerJournal.route) },
                onRetryLocation = retryLocation,
                onNavigateToStatistics = { navController.navigate(Screen.Statistics.route) },
                onNavigateToSanhya = { navController.navigate(Screen.SanhyaMain.route) },
                onNavigateToNabiIhsan = { navController.navigate(Screen.NabiIhsanMain.route) },
                onNavigateToFahm = { navController.navigate(Screen.FahmMain.route) },
                onNavigateToIhsanPlusDaily = if (IhsanPlusFeatureFlags.dailyEnabled) {
                    { navController.navigate(Screen.IhsanPlusDaily.route) }
                } else {
                    null
                },
                onContinueLastRead = { surahId, ayahNumber ->
                    navController.navigate(Screen.QuranReader.createRoute(surahId, ayahNumber))
                }
            )
        }

        if (IhsanPlusFeatureFlags.dailyEnabled) {
            ihsanComposable(route = Screen.IhsanPlusDaily.route) {
                ControlledDailyExperienceScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        ihsanComposable(route = Screen.HaramLive.route) {
            LiveStreamScreen(
                title = Screen.HaramLive.title,
                hlsUrl = LiveStreamSources.HARAM_HLS,
                youtubeChannelId = LiveStreamSources.HARAM_YOUTUBE_CHANNEL_ID,
                onBack = { navController.popBackStack() },
                onSelectSource = { source ->
                    if (source == LiveSourceType.NABAWI) {
                        navController.navigate(Screen.NabawiLive.route) {
                            popUpTo(Screen.HaramLive.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        ihsanComposable(route = Screen.NabawiLive.route) {
            LiveStreamScreen(
                title = Screen.NabawiLive.title,
                hlsUrl = LiveStreamSources.NABAWI_HLS,
                youtubeChannelId = LiveStreamSources.NABAWI_YOUTUBE_CHANNEL_ID,
                onBack = { navController.popBackStack() },
                onSelectSource = { source ->
                    if (source == LiveSourceType.HARAM) {
                        navController.navigate(Screen.HaramLive.route) {
                            popUpTo(Screen.NabawiLive.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        ihsanComposable(route = Screen.Tasbih.route) {
            TasbihScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToStatistics = {
                    navController.navigate(Screen.Statistics.route)
                }
            )
        }

        ihsanComposable(route = Screen.GlobalSearch.route) {
            GlobalSearchScreen(
                onOpenService = openService,
                onBack = { navController.popBackStack() },
                onNavigateToQuran = { surahId, ayah -> 
                    navController.navigate(Screen.QuranReader.createRoute(surahId, ayah))
                },
                onNavigateToDuaLibrary = { navController.navigate(Screen.Dua.route) },
                onNavigateToDua = { duaId -> 
                    navController.navigate(Screen.DuaDetail.createRoute(duaId))
                },
                onNavigateToAzkar = { navController.navigateRespectingTabs(Screen.Azkar.route) },
                onNavigateToHadith = { navController.navigate(Screen.Hadith.route) },
                onNavigateToAsma = { navController.navigate(Screen.Asma.route) },
                onNavigateToPrayer = { navController.navigateRespectingTabs(Screen.Prayer.route) },
                onNavigateToQibla = { navController.navigate(Screen.Qibla.route) },
                onNavigateToDonations = { navController.navigate(Screen.Donations.route) { launchSingleTop = true } },
                onOpenResult = { kind, id ->
                    val target = when (kind) {
                        com.example.feature.dashboard.presentation.SearchResultKind.HADITH -> "${Screen.Hadith.route}?hadithId=$id"
                        com.example.feature.dashboard.presentation.SearchResultKind.ASMA -> "${Screen.Asma.route}?nameId=$id"
                        com.example.feature.dashboard.presentation.SearchResultKind.ZIKR -> "${Screen.Azkar.route}?zikrId=$id"
                        com.example.feature.dashboard.presentation.SearchResultKind.COMMUNITY -> Screen.IhsanDetails.createRoute(id.toLong())
                        com.example.feature.dashboard.presentation.SearchResultKind.SANHYA -> Screen.SanhyaStoryDetail.createRoute(id)
                        com.example.feature.dashboard.presentation.SearchResultKind.NABI -> Screen.NabiIhsanEpisodeDetails.createRoute(id)
                        com.example.feature.dashboard.presentation.SearchResultKind.FAHM -> Screen.FahmEpisodeDetail.createRoute(id)
                        com.example.feature.dashboard.presentation.SearchResultKind.TASBIH -> Screen.Tasbih.route
                    }
                    navController.navigateRespectingTabs(target)
                },
                onNavigateToLive = { navController.navigate(Screen.HaramLive.route) }
            )
        }

        ihsanComposable(route = Screen.DailyActivities.route) { backStackEntry ->
            val dailyActivitiesEntry = backStackEntry
            val sharedOwner = remember(dailyActivitiesEntry) {
                runCatching { navController.getBackStackEntry(Screen.Home.route) }
                    .getOrDefault(dailyActivitiesEntry)
            }
            val viewModel: HomeDashboardViewModel = koinViewModel(viewModelStoreOwner = sharedOwner)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            DailyActivitiesScreen(
                activityState = uiState.dailyActivities,
                onActivityOpenRoute = { route ->
                    val destination = dailyActivityDestination(route)
                    if (destination != null) navController.navigateRespectingTabs(destination)
                    else runCatching { navController.navigate(route) }
                },
                onRetry = { viewModel.onAction(HomeDashboardAction.OnRefresh) },
                onBack = { navController.popBackStack() },
                onToggleComplete = { activityId ->
                    viewModel.onAction(HomeDashboardAction.OnToggleActivityComplete(activityId))
                }
            )
        }

        ihsanComposable(route = Screen.Qibla.route) {
            QiblaScreen(onNavigateBack = { navController.popBackStack() })
        }

        ihsanComposable(route = Screen.Asma.route + "?nameId={nameId}", arguments = listOf(navArgument("nameId") { type = NavType.IntType; defaultValue = -1 })) { entry ->
            AsmaScreen(
                initialNameId = entry.arguments?.getInt("nameId")?.takeIf { it > 0 },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.Prayer.route) {
            PrayerScreen(
                onNavigateToQibla = { navController.navigate(Screen.Qibla.route) },
                onOpenJournal = { navController.navigate(Screen.PrayerJournal.route) },
                onRetryLocation = retryLocation
            )
        }
        ihsanComposable(route = Screen.PrayerSettings.route) {
            com.example.feature.prayer.presentation.PrayerSettingsDestination(onBack = { navController.popBackStack() })
        }
        ihsanComposable(Screen.FastingJournal.route) {
            com.example.feature.fasting.presentation.FastingScreen(onBack = { navController.popBackStack() },
                onCalendar = { navController.navigate(Screen.IslamicCalendar.route) })
        }
        ihsanComposable(Screen.RamadanHub.route) {
            com.example.feature.ramadan.RamadanScreen(onBack = { navController.popBackStack() },
                onPrayer = { navController.navigateRespectingTabs(Screen.Prayer.route) },
                onQuran = { navController.navigateRespectingTabs(Screen.Quran.route) },
                onReadingPlan = { navController.navigate(Screen.ReadingJourney.createRoute()) },
                onAzkar = { navController.navigateRespectingTabs(Screen.Azkar.route) },
                onDuas = { navController.navigate(Screen.Dua.route) },
                onFasting = { navController.navigate(Screen.FastingJournal.route) },
                onCalendar = { navController.navigate(Screen.IslamicCalendar.route) },
                onRetryLocation = retryLocation)
        }
        ihsanComposable(Screen.IslamicCalendar.route) {
            com.example.feature.calendar.IslamicCalendarScreen(onBack = { navController.popBackStack() })
        }
        ihsanComposable(Screen.Memorization.route) {
            com.example.feature.quran.presentation.MemorizationScreen(onBack = { navController.popBackStack() },
                onRead = { surah, ayah -> navController.navigate(Screen.QuranReader.createRoute(surah, ayah)) })
        }
        ihsanComposable(Screen.PrayerJournal.route) {
            com.example.feature.prayer.presentation.PrayerJournalScreen(onBack = { navController.popBackStack() })
        }

        ihsanComposable(route = Screen.Quran.route) {
            val viewModel: QuranViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            QuranListScreen(
                state = uiState,
                onSurahClick = { surahId, ayahNumber ->
                    navController.navigate(Screen.QuranReader.createRoute(surahId, ayahNumber))
                },
                onSearch = { query ->
                    viewModel.onAction(QuranAction.Search(query))
                },
                onClearSearch = {
                    viewModel.onAction(QuranAction.ClearSearch)
                },
                onMemorization = { navController.navigate(Screen.Memorization.route) },
                onReadingJourney = { navController.navigate(Screen.ReadingJourney.createRoute()) },
                onRetry = { viewModel.onAction(QuranAction.Retry) },
                onResumeRecitation = { viewModel.onAction(QuranAction.ResumeRecitation) }
            )
        }

        ihsanComposable(
            route = Screen.QuranReader.route,
            arguments = listOf(
                navArgument("surahId") { type = NavType.IntType },
                navArgument("ayahNumber") { 
                    type = NavType.IntType
                    defaultValue = -1 
                }
            )
        ) { backStackEntry ->
            val surahIdArg = backStackEntry.arguments?.getInt("surahId") ?: -1
            val surahId = if (surahIdArg <= 0) null else surahIdArg
            val ayahNumberArg = backStackEntry.arguments?.getInt("ayahNumber") ?: -1
            val ayahNumber = if (ayahNumberArg <= 0) null else ayahNumberArg
            
            val viewModel: QuranViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            
            LaunchedEffect(surahId, ayahNumber) {
                viewModel.onAction(QuranAction.InitializeReaderTarget(surahId, ayahNumber))
            }
            
            QuranReaderScreen(
                state = uiState,
                onBack = { navController.popBackStack() },
                onRetry = { viewModel.onAction(QuranAction.InitializeReaderTarget(surahId, ayahNumber)) },
                onSaveLastRead = { sId, aNum ->
                    viewModel.onAction(QuranAction.SaveLastRead(sId, aNum))
                },
                onUpdateActivePosition = { sId, aNum ->
                    viewModel.onAction(QuranAction.UpdateActivePosition(sId, aNum))
                },
                onSetReadingMode = { mode ->
                    viewModel.onAction(QuranAction.SetReadingMode(mode))
                },
                onToggleBookmark = { sId, vNum ->
                    viewModel.onAction(QuranAction.ToggleBookmark(sId, vNum))
                },
                onTogglePlay = { viewModel.onAction(QuranAction.TogglePlay) },
                onPlayNext = { viewModel.onAction(QuranAction.PlayNext) },
                onPlayPrevious = { viewModel.onAction(QuranAction.PlayPrevious) },
                onPlayAyah = { surah, ayah -> viewModel.onAction(QuranAction.PlayAyah(ayah, surah)) },
                onSelectReader = { reader -> viewModel.onAction(QuranAction.SelectReader(reader)) },
                onDownloadSurah = { viewModel.onAction(QuranAction.DownloadSurah) },
                onSeekTo = { viewModel.onAction(QuranAction.SeekTo(it)) },
                onUpdateFontSize = { viewModel.onAction(QuranAction.UpdateFontSize(it)) },
                onPrivateNote = { id, verse -> navController.navigate(Screen.ReadingJourney.createRoute(id, verse, 1)) }
            )
        }

        ihsanComposable(Screen.ReadingJourney.route, arguments = listOf(
            navArgument("surah") { type = NavType.IntType; defaultValue = 0 },
            navArgument("ayah") { type = NavType.IntType; defaultValue = 0 },
            navArgument("tab") { type = NavType.IntType; defaultValue = 0 }
        )) { entry ->
            ReadingJourneyScreen(onBack = { navController.popBackStack() },
                onRead = { surah, ayah -> navController.navigate(Screen.QuranReader.createRoute(surah, ayah)) },
                initialSurah = entry.arguments?.getInt("surah") ?: 0,
                initialAyah = entry.arguments?.getInt("ayah") ?: 0,
                initialTab = entry.arguments?.getInt("tab") ?: 0)
        }

        ihsanComposable(
            route = Screen.Azkar.route + "?zikrId={zikrId}&period={period}",
            arguments = listOf(
                navArgument("zikrId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("period") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { entry ->
            val viewModel: AzkarViewModel = koinViewModel()
            AzkarScreen(
                initialZikrId = entry.arguments?.getLong("zikrId")?.takeIf { it > 0 },
                viewModel = viewModel,
                onOpenSebha = { navController.navigate(Screen.Tasbih.route) }
            )
        }

        ihsanComposable(route = Screen.Hadith.route + "?hadithId={hadithId}", arguments = listOf(navArgument("hadithId") { type = NavType.LongType; defaultValue = -1L })) { entry ->
            val viewModel: HadithViewModel = koinViewModel()
            HadithScreen(
                initialHadithId = entry.arguments?.getLong("hadithId")?.takeIf { it > 0 },
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.Dua.route + "?categoryEntry={categoryEntry}",
            arguments = listOf(navArgument("categoryEntry") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            val viewModel: DuaViewModel = koinViewModel()
            DuaScreen(
                viewModel = viewModel,
                openedAtSection = entry.arguments?.getString("categoryEntry") != null,
                onBack = { navController.popBackStack() },
                onDuaClick = { duaId ->
                    navController.navigate(Screen.DuaDetail.createRoute(duaId))
                }
            )
        }

        ihsanComposable(
            route = Screen.DuaDetail.route,
            arguments = listOf(navArgument("duaId") { type = NavType.LongType })
        ) { backStackEntry ->
            val duaId = backStackEntry.arguments?.getLong("duaId") ?: 0L
            val viewModel: DuaViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val dua = uiState.allDuas.find { it.id == duaId }

            LaunchedEffect(duaId) {
                if (duaId > 0L) {
                    viewModel.onAction(DuaAction.OnDuaOpened(duaId))
                }
            }
            
            DuaDetailScreen(
                dua = dua,
                onBack = { navController.popBackStack() },
                isLoading = uiState.isLoading,
                loadError = uiState.errorMessage,
                onRetry = { viewModel.onAction(DuaAction.Refresh) },
                onToggleFavorite = { id, isFav ->
                    viewModel.onAction(DuaAction.OnToggleFavorite(id, isFav))
                }
            )
        }

        ihsanComposable(route = Screen.Settings.route) {
            val viewModel: SettingsViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                onReminders = { navController.navigate(Screen.Reminders.route) },
                onSupport = { navController.navigate(Screen.Support.route) },
                onPrayerSettings = { navController.navigate(Screen.PrayerSettings.route) },
                uiState = uiState,
                onAction = viewModel::onAction,
                onBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.Statistics.route) {
            val viewModel: StatisticsViewModel = koinViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            StatisticsScreen(state = uiState, onBack = { navController.popBackStack() }, onRetry = viewModel::retry)
        }

        ihsanComposable(route = Screen.Reminders.route) {
            RemindersScreen(
                onBack = { navController.popBackStack() },
                onPrayerSettings = { navController.navigate(Screen.PrayerSettings.route) }
            )
        }

        ihsanComposable(route = Screen.Donations.route) {
            ContributionsScreen(
                onBack = { navController.popBackStack() },
                // Listings written with earlier versions keep their own editing screen.
                onOpenListing = { item ->
                    navController.navigate(
                        if (item.origin == "USER") Screen.ManageListings.createRoute(item.type) else Screen.IhsanDetails.createRoute(item.id)
                    )
                }
            )
        }

        ihsanComposable(
            route = Screen.AddDonation.route,
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("type") ?: "OFFER"
            if (type == "REQUEST") RequestHelpScreen(onNavigateBack = { navController.popBackStack() })
            else AddEhsanScreen(
                onNavigateBack = { navController.popBackStack() },
                initialType = type
            )
        }

        ihsanComposable(route = Screen.RequestHelp.route) {
            RequestHelpScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        @Suppress("DEPRECATION")
        ihsanComposable(
            route = Screen.LegacyDonationDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val donationId = backStackEntry.arguments?.getLong("id") ?: 0L
            // Compatibility redirect: never render the obsolete DonationDetailScreen.
            LaunchedEffect(donationId) {
                navController.navigate(Screen.IhsanDetails.createRoute(donationId)) {
                    popUpTo(backStackEntry.destination.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        ihsanComposable(
            route = Screen.IhsanDetails.route,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: 0L
            IhsanDetailsScreen(
                id = id,
                onBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.Profile.route) {
            ProfileScreen(
                onEditProfile = { navController.navigate(Screen.EditProfile.route) },
                onOpenContributions = { navController.navigate(Screen.Donations.route) { launchSingleTop = true } },
                onOpenReminders = { navController.navigate(Screen.Reminders.route) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                onOpenSupport = { navController.navigate(Screen.Support.route) }
            )
        }

        ihsanComposable(route = Screen.DonationHistory.route) {
            DonationHistoryScreen(
                onBack = { navController.popBackStack() },
                onItemClick = { id ->
                    navController.navigate(Screen.IhsanDetails.createRoute(id))
                }
            )
        }

        ihsanComposable(route = Screen.ManageListings.route) { entry ->
            com.example.feature.profile.ManageListingsScreen(
                type = entry.arguments?.getString("type") ?: "OFFER",
                onBack = { navController.popBackStack() },
                onItemClick = { navController.navigate(Screen.IhsanDetails.createRoute(it)) }
            )
        }

        ihsanComposable(route = Screen.EditProfile.route) {
            EditProfileScreen(
                onBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.SanhyaMain.route) {
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaMainScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.SanhyaStoryDetail.createRoute(storyId))
                },
                onNavigateToFavorites = {
                    navController.navigate(Screen.SanhyaFavorites.route)
                },
                onNavigateToWatchLater = {
                    navController.navigate(Screen.SanhyaWatchLater.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.SanhyaSettings.route)
                }
            )
        }

        ihsanComposable(
            route = Screen.SanhyaStoryDetail.route,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storyId = backStackEntry.arguments?.getString("storyId") ?: ""
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaStoryDetailScreen(
                storyId = storyId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToQuranVerses = { id ->
                    navController.navigate(Screen.SanhyaQuranVerses.createRoute(id))
                },
                onNavigateToEpisodes = { id ->
                    navController.navigate(Screen.SanhyaEpisodes.createRoute(id))
                }
            )
        }

        ihsanComposable(
            route = Screen.SanhyaEpisodes.route,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storyId = backStackEntry.arguments?.getString("storyId") ?: ""
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaEpisodesScreen(
                storyId = storyId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.SanhyaQuranVerses.route,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storyId = backStackEntry.arguments?.getString("storyId") ?: ""
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaQuranVersesScreen(
                storyId = storyId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenInQuranReader = { surahId, ayahNumber ->
                    navController.navigate(Screen.QuranReader.createRoute(surahId, ayahNumber))
                }
            )
        }

        ihsanComposable(route = Screen.SanhyaFavorites.route) {
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaFavoritesScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.SanhyaStoryDetail.createRoute(storyId))
                }
            )
        }

        ihsanComposable(route = Screen.SanhyaWatchLater.route) {
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaWatchLaterScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.SanhyaStoryDetail.createRoute(storyId))
                }
            )
        }

        ihsanComposable(
            route = Screen.SanhyaSearch.route,
            arguments = listOf(navArgument("query") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val query = backStackEntry.arguments?.getString("query") ?: ""
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaSearchResultsScreen(
                initialQuery = query,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onStoryClick = { storyId ->
                    navController.navigate(Screen.SanhyaStoryDetail.createRoute(storyId))
                }
            )
        }

        ihsanComposable(route = Screen.SanhyaSettings.route) {
            val viewModel: SanhyaViewModel = koinViewModel()
            SanhyaSettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToGeneralSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanMain.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanMainScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                },
                onNavigateToEpisodes = {
                    navController.navigate(Screen.NabiIhsanEpisodes.route)
                },
                onNavigateToRecipes = {
                    navController.navigate(Screen.NabiIhsanRecipes.route)
                },
                onNavigateToFavorites = {
                    navController.navigate(Screen.NabiIhsanFavorites.route)
                },
                onNavigateToWatchLater = {
                    navController.navigate(Screen.NabiIhsanWatchLater.route)
                },
                onNavigateToSearch = { query ->
                    navController.navigate(Screen.NabiIhsanSearch.createRoute(query))
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.NabiIhsanSettings.route)
                }
            )
        }

        ihsanComposable(
            route = Screen.NabiIhsanEpisodeDetails.route,
            arguments = listOf(navArgument("episodeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val episodeId = backStackEntry.arguments?.getString("episodeId") ?: ""
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanEpisodeDetailScreen(
                episodeId = episodeId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.NabiIhsanRecipeDetails.createRoute(recipeId))
                },
                onOpenEpisode = { newEpId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(newEpId)) {
                        popUpTo(Screen.NabiIhsanEpisodeDetails.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanEpisodes.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanEpisodesScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanRecipes.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanRecipesScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.NabiIhsanRecipeDetails.createRoute(recipeId))
                }
            )
        }

        ihsanComposable(
            route = Screen.NabiIhsanRecipeDetails.route,
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanRecipeDetailScreen(
                recipeId = recipeId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanFavorites.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanFavoritesScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                },
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.NabiIhsanRecipeDetails.createRoute(recipeId))
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanWatchLater.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanWatchLaterScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                }
            )
        }

        ihsanComposable(
            route = Screen.NabiIhsanSearch.route,
            arguments = listOf(navArgument("query") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val query = backStackEntry.arguments?.getString("query") ?: ""
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanSearchScreen(
                initialQuery = query,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEpisodeClick = { episodeId ->
                    navController.navigate(Screen.NabiIhsanEpisodeDetails.createRoute(episodeId))
                },
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.NabiIhsanRecipeDetails.createRoute(recipeId))
                }
            )
        }

        ihsanComposable(route = Screen.NabiIhsanSettings.route) {
            val viewModel: NabiIhsanViewModel = koinViewModel()
            NabiIhsanSettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // الفهم عن الله - شاشات الميزة 1-10
        ihsanComposable(route = Screen.FahmMain.route) {
            val viewModel: FahmViewModel = koinViewModel()
            FahmMainScreen(
                viewModel = viewModel,
                onNavigateToEpisodes = { navController.navigate(Screen.FahmEpisodes.route) },
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onNavigateToStations = { navController.navigate(Screen.FahmStations.route) },
                onNavigateToJourney = { navController.navigate(Screen.FahmJourney.route) },
                onNavigateToSearch = { navController.navigate(Screen.FahmSearch.createRoute("")) },
                onNavigateToSaved = { navController.navigate(Screen.FahmSaved.createRoute(0)) },
                onNavigateToSettings = { navController.navigate(Screen.FahmSettings.route) },
                onNavigateToAbout = { navController.navigate(Screen.FahmAbout.route) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.FahmEpisodes.route) {
            val viewModel: FahmViewModel = koinViewModel()
            FahmEpisodesScreen(
                viewModel = viewModel,
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onNavigateToStations = { navController.navigate(Screen.FahmStations.route) },
                onNavigateToSearch = { navController.navigate(Screen.FahmSearch.createRoute("")) },
                onNavigateToSaved = { navController.navigate(Screen.FahmSaved.createRoute(0)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.FahmEpisodeDetail.route,
            arguments = listOf(navArgument("episodeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val episodeId = backStackEntry.arguments?.getString("episodeId") ?: ""
            val viewModel: FahmViewModel = koinViewModel()
            FahmEpisodeDetailScreen(
                episodeId = episodeId,
                viewModel = viewModel,
                onNavigateToDetail = { newEpId ->
                    navController.navigate(Screen.FahmEpisodeDetail.createRoute(newEpId)) {
                        popUpTo(Screen.FahmEpisodeDetail.route) { inclusive = true }
                    }
                },
                onNavigateToCompletion = { epId -> navController.navigate(Screen.FahmCompletion.createRoute(epId)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.FahmStations.route) {
            val viewModel: FahmViewModel = koinViewModel()
            FahmStationsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.FahmJourney.route) {
            val viewModel: FahmViewModel = koinViewModel()
            FahmJourneyScreen(
                viewModel = viewModel,
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.FahmSearch.route,
            arguments = listOf(navArgument("query") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { backStackEntry ->
            val query = backStackEntry.arguments?.getString("query") ?: ""
            val viewModel: FahmViewModel = koinViewModel()
            FahmSearchScreen(
                initialQuery = query,
                viewModel = viewModel,
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.FahmSaved.route,
            arguments = listOf(navArgument("tab") {
                type = NavType.IntType
                defaultValue = 0
            })
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getInt("tab") ?: 0
            val viewModel: FahmViewModel = koinViewModel()
            FahmSavedScreen(
                initialTab = tab,
                viewModel = viewModel,
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(
            route = Screen.FahmCompletion.route,
            arguments = listOf(navArgument("episodeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val episodeId = backStackEntry.arguments?.getString("episodeId") ?: ""
            val viewModel: FahmViewModel = koinViewModel()
            FahmCompletionScreen(
                episodeId = episodeId,
                viewModel = viewModel,
                onNavigateToDetail = { epId -> navController.navigate(Screen.FahmEpisodeDetail.createRoute(epId)) },
                onNavigateToJourney = { navController.navigate(Screen.FahmJourney.route) },
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.FahmAbout.route) {
            FahmAboutScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        ihsanComposable(route = Screen.FahmSettings.route) {
            val viewModel: FahmViewModel = koinViewModel()
            FahmSettingsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

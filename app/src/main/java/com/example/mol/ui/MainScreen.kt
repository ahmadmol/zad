package com.example.mol.ui

import kotlinx.coroutines.flow.first
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanBottomNavDestination
import com.example.designsystem.component.IhsanBottomNavigation
import com.example.designsystem.component.IhsanNavigationRail
import com.example.mol.navigation.AppNavHost
import com.example.mol.navigation.Screen
import com.example.mol.navigation.navigateRespectingTabs
import com.example.mol.navigation.resolveBottomBarDestination
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.ui.hasForegroundLocationPermission
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import com.example.designsystem.R as DesignR

@Composable
fun MainScreen(
    widgetRequest: com.example.mol.widget.WidgetOpenRequest? = null,
    onWidgetConsumed: () -> Unit = {},
    onStartupResolved: () -> Unit = {},
    reminderRequest: com.example.mol.navigation.ReminderOpenRequest? = null,
    onReminderConsumed: () -> Unit = {}
) {
    val preferences: com.example.feature.core.preferences.UserPreferences = org.koin.compose.koinInject()
    val quran: com.example.feature.quran.domain.repository.QuranRepository = org.koin.compose.koinInject()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val locationSettings: SettingsManager = org.koin.compose.koinInject()
    val manualConfigured by remember(locationSettings) {
        locationSettings.configuredManualCityFlow.map { it != null }.catch { emit(false) }
    }.collectAsStateWithLifecycle(initialValue = null)
    var locationGranted by remember { mutableStateOf(hasForegroundLocationPermission(context)) }
    var locationSetupCompleted by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) locationGranted = hasForegroundLocationPermission(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val pastSetup = currentRoute != null && currentRoute !in listOf(
        Screen.Splash.route, Screen.Onboarding.route, Screen.LocationPermission.pattern
    )
    val requiresSetup = pastSetup && !locationGranted && !locationSetupCompleted &&
        manualConfigured == false && reminderRequest == null

    androidx.compose.runtime.LaunchedEffect(reminderRequest?.sequence, currentRoute) {
        val request = reminderRequest ?: return@LaunchedEffect
        if (currentRoute == Screen.LocationPermission.pattern) {
            locationSetupCompleted = true
            if (navController.previousBackStackEntry != null) navController.popBackStack()
            else navController.navigate(Screen.Home.route) {
                popUpTo(Screen.LocationPermission.pattern) { inclusive = true }
            }
            return@LaunchedEffect
        }
        if (!pastSetup) return@LaunchedEffect
        locationSetupCompleted = true
        if (resolveBottomBarDestination(request.route) != null) navController.navigateRespectingTabs(request.route)
        else navController.navigate(request.route)
        onReminderConsumed()
    }

    androidx.compose.runtime.LaunchedEffect(requiresSetup) {
        if (requiresSetup) navController.navigate(Screen.LocationPermission.route) { launchSingleTop = true }
    }

    androidx.compose.runtime.LaunchedEffect(currentRoute) {
        if (com.example.mol.navigation.isStartupResolvedRoute(currentRoute)) onStartupResolved()
    }

    androidx.compose.runtime.LaunchedEffect(widgetRequest?.sequence, currentRoute, requiresSetup, manualConfigured) {
        val request = widgetRequest ?: return@LaunchedEffect
        if (!pastSetup || requiresSetup || manualConfigured == null) return@LaunchedEffect
        val route = if (request.action == com.example.mol.widget.WIDGET_OPEN_PRAYER) Screen.Prayer.route else {
            try {
                val position = preferences.lastReadPosition.first()
                val surah = position?.let { quran.getSurahById(it.first) }
                com.example.mol.widget.widgetReadingRoute(position, surah?.totalVerses)
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) { Screen.Quran.route }
        }
        // The widget can open a tab root (Prayer, or Quran when there is no saved position):
        // route it like a tab tap so it does not land inside the current tab's history.
        navController.navigateRespectingTabs(route)
        onWidgetConsumed()
    }

    val mainItems = listOf(
        NavigationItem(Screen.Home, stringResource(com.example.feature.R.string.polish_nav_home), DesignR.drawable.ihsan_icon_home),
        NavigationItem(Screen.Quran, stringResource(com.example.feature.R.string.polish_service_quran), DesignR.drawable.ihsan_icon_quran),
        NavigationItem(Screen.Prayer, stringResource(com.example.feature.R.string.polish_service_prayer), DesignR.drawable.ihsan_icon_clock),
        NavigationItem(Screen.Azkar, stringResource(com.example.feature.R.string.polish_service_azkar), DesignR.drawable.ihsan_icon_beads),
        NavigationItem(Screen.Profile, stringResource(com.example.feature.R.string.polish_nav_profile), DesignR.drawable.ihsan_icon_user)
    )
    val destinations = mainItems.map {
        val icon = ImageVector.vectorResource(it.icon)
        IhsanBottomNavDestination(it.label, icon, icon)
    }

    // Visibility + selection derive only from the route resolver (no Home fallback).
    val resolved = resolveBottomBarDestination(currentRoute)
    val selectedIndex = resolved?.let { dest ->
        mainItems.indexOfFirst { it.screen.route == dest.route }
    } ?: -1
    val showBottomBar = (selectedIndex >= 0) && (currentRoute != Screen.Splash.route) && (currentRoute != Screen.Onboarding.route)
    val selectDestination: (Int) -> Unit = { index ->
        val item = mainItems[index]
        navController.navigate(item.screen.route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openServices: (() -> Unit)? = if (pastSetup && currentRoute !in listOf(
            Screen.Services.route, Screen.QuranReader.route, Screen.HaramLive.route, Screen.NabawiLive.route
        )) {
        { navController.navigate(Screen.Services.route) { launchSingleTop = true } }
    } else null
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
        com.example.designsystem.component.LocalOpenServices provides openServices) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val useRail = showBottomBar && maxWidth >= IhsanTheme.dimens.tabletBreakpoint
            Row {
                if (useRail) IhsanNavigationRail(destinations, selectedIndex, selectDestination)
                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showBottomBar && !useRail) {
                            Surface(color = IhsanTheme.colors.navigationSurface) {
                                Box(Modifier.fillMaxWidth().navigationBarsPadding()) {
                                    IhsanBottomNavigation(
                                        destinations = destinations,
                                        selectedIndex = selectedIndex,
                                        onDestinationSelected = selectDestination,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box {
                        AppNavHost(
                            navController = navController,
                            onStartupResolved = onStartupResolved,
                            skipLocationSetup = reminderRequest != null || manualConfigured == true || locationSetupCompleted,
                            onLocationSetupCompleted = {
                                locationGranted = hasForegroundLocationPermission(context)
                                locationSetupCompleted = true
                            },
                            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                        )
                        val isImmersiveScreen = currentRoute in listOf(
                            Screen.QuranReader.route,
                            Screen.HaramLive.route,
                            Screen.NabawiLive.route,
                            Screen.Splash.route
                        )
                        if (!isImmersiveScreen) {
                            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(IhsanTheme.colors.surfaceBase))
                            if (pastSetup && currentRoute?.startsWith(Screen.Azkar.route) != true) {
                                com.example.feature.reminders.QuietReminderBanner { message ->
                                    com.example.mol.navigation.reminderRoute(message.target.name, message.duaId ?: -1L)
                                        ?.let { navController.navigateRespectingTabs(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class NavigationItem(
    val screen: Screen,
    val label: String,
    val icon: Int
)

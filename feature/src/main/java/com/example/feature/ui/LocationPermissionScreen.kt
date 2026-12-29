package com.example.feature.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.util.openExternalActivity
import com.example.feature.prayer.presentation.CitySelectionBottomSheet
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.example.feature.R

fun hasForegroundLocationPermission(context: Context): Boolean =
    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

private val locationPermissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
fun LocationPermissionScreen(onBack: (() -> Unit)? = null, onContinue: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val settings: SettingsManager = org.koin.compose.koinInject()
    val locationRepository: PrayerLocationRepository = org.koin.compose.koinInject()
    val scope = rememberCoroutineScope()
    fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    fun providerEnabled() = context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) == true
    fun notificationGranted() = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS))
    var location by remember { mutableStateOf(hasForegroundLocationPermission(context)) }
    var provider by remember { mutableStateOf(providerEnabled()) }
    var notifications by remember { mutableStateOf(notificationGranted()) }
    var locationAsked by rememberSaveable { mutableStateOf(false) }
    var manualConfirmed by rememberSaveable { mutableStateOf(location || onBack != null) }
    var switchToAutomatic by rememberSaveable { mutableStateOf(false) }
    var notificationDenied by rememberSaveable { mutableStateOf(false) }
    var citySheet by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    var fixLabel by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<String?>(null) }
    val city by remember(settings) { settings.configuredManualCityFlow.catch { emit(null) } }
        .collectAsStateWithLifecycle(initialValue = null)
    val activity = remember(context) {
        generateSequence(context) { current ->
            (current as? ContextWrapper)?.baseContext?.takeUnless { it === current }
        }.filterIsInstance<Activity>().firstOrNull()
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        location = hasForegroundLocationPermission(context)
        if (location) switchToAutomatic = true
        provider = providerEnabled()
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifications = notificationGranted(); notificationDenied = !notifications
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) {
            val nowGranted = hasForegroundLocationPermission(context)
            if (nowGranted && !location && locationAsked) switchToAutomatic = true
            location = nowGranted
            provider = providerEnabled()
            notifications = notificationGranted()
        } }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val lookupFailed = stringResource(R.string.location_setup_unavailable)
    val manualReady = city != null && manualConfirmed && !switchToAutomatic
    LaunchedEffect(location, provider, city, switchToAutomatic, retry) {
        fixLabel = null
        if (!location || !provider || (city != null && !switchToAutomatic)) return@LaunchedEffect
        locating = true
        failure = null
        try {
            settings.setUseAutoLocation(true)
            val fix = locationRepository.refreshLocation().getOrThrow()
            fixLabel = fix.displayName
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failure = lookupFailed
        } finally {
            locating = false
        }
    }
    val canContinue = !busy && (manualReady || (location && fixLabel != null))
    val locationDenied = locationAsked && !location
    val needsSettings = locationDenied && activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) != true
    BackHandler {
        if (!busy) {
            if (onBack != null) onBack() else if (canContinue) onContinue()
        }
    }
    fun openSettings() { openExternalActivity(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null))) }
    Column(Modifier.fillMaxSize().background(IhsanTheme.colors.surfaceBase).windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (onBack != null) {
            TextButton(onClick = onBack, enabled = !busy) { Text(stringResource(R.string.cd_back)) }
        }
        IhsanTextWithKaabaIcon("إحسان", IhsanTheme.colors.accentContent, logoHeight = 44.dp)
        Text(stringResource(R.string.ui_location_permission_screen_9ce82919), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.ui_location_permission_screen_f5d30393), style = MaterialTheme.typography.bodyLarge,
            color = IhsanTheme.colors.textSecondary)
        IhsanContentCard {
            IhsanIconContainer(Icons.Outlined.LocationOn)
            Text(stringResource(R.string.ui_location_permission_screen_db15fbf4), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.ui_location_permission_screen_88afca45), style = MaterialTheme.typography.bodyMedium)
            if (city != null) Text("المدينة المختارة: $city", color = IhsanTheme.colors.accentContent)
            fixLabel?.let { Text(stringResource(R.string.location_setup_saved, it), color = IhsanTheme.colors.accentContent) }
            if (locating) Text(stringResource(R.string.location_setup_searching), style = MaterialTheme.typography.bodyMedium)
            if (locationDenied) Text(stringResource(R.string.ui_location_permission_screen_a26c2d3d), style = MaterialTheme.typography.bodySmall)
            IhsanPrimaryButton(onClick = {
                when {
                    needsSettings -> openSettings()
                    !location -> { locationAsked = true; locationLauncher.launch(locationPermissions) }
                    !provider -> openExternalActivity(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    else -> retry++
                }
            }, enabled = !locating && !busy && (fixLabel == null || !location), modifier = Modifier.fillMaxWidth()) {
                Text(when {
                    needsSettings -> "إعدادات الموقع"
                    !location -> "تفعيل الموقع"
                    !provider -> stringResource(R.string.location_setup_enable_provider)
                    fixLabel != null -> stringResource(R.string.location_setup_device_ready)
                    else -> stringResource(R.string.location_setup_retry)
                })
            }
            IhsanSecondaryButton({ citySheet = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ui_location_permission_screen_21b38df6)) }
            if (city != null && !manualReady && !locating) {
                TextButton(onClick = { manualConfirmed = true; switchToAutomatic = false }) {
                    Text(stringResource(R.string.location_setup_use_saved_city, city.orEmpty()))
                }
            }
        }
        IhsanContentCard {
            IhsanIconContainer(Icons.Outlined.Notifications)
            Text(stringResource(R.string.ui_location_permission_screen_f8d82822), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.ui_location_permission_screen_401ebc9a), style = MaterialTheme.typography.bodyMedium)
            if (notificationDenied) Text(stringResource(R.string.ui_location_permission_screen_8122056f), style = MaterialTheme.typography.bodySmall)
            IhsanSecondaryButton({
                if (notificationDenied || Build.VERSION.SDK_INT < 33) openSettings()
                else notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }, enabled = !notifications, modifier = Modifier.fillMaxWidth()) {
                Text(if (notifications) "إذن الإشعارات متاح" else if (notificationDenied) "إعدادات الإشعارات" else "السماح بالإشعارات")
            }
        }
        failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!canContinue && onBack == null) {
            TextButton(onClick = onContinue, enabled = !busy) { Text(stringResource(R.string.notice_skip_location)) }
        }
        IhsanPrimaryButton(onContinue, enabled = canContinue, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ui_location_permission_screen_7369b804)) }
        Text(stringResource(R.string.ui_location_permission_screen_89c88bab), style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
    }
    if (citySheet) CitySelectionBottomSheet(onDismiss = { citySheet = false }, onCitySelected = { selected ->
        if (!busy) scope.launch {
            busy = true
            try {
                settings.setManualLocation(selected.name, selected.lat, selected.lng)
                manualConfirmed = true
                switchToAutomatic = false
                citySheet = false
                failure = null
            }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { failure = "تعذر حفظ المدينة؛ أعد المحاولة" }
            finally { busy = false }
        }
    })
}

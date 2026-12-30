package com.example.feature.qibla.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanPill
import com.example.designsystem.component.IhsanScreenTitle
import com.example.designsystem.component.QiblaCompass
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.core.util.arabic
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import com.example.designsystem.R as DesignR

private const val WEAK_SENSOR_SHEET_DELAY_MS = 1_500L

/** Tells the person which way to turn, in words first; the compass illustrates it. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: QiblaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val colors = IhsanTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setCompassActive(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setCompassActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.setCompassActive(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); viewModel.setCompassActive(false) }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) viewModel.updateLocationAndCalculateQibla()
    }
    val refreshLocation = {
        val permissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        if (permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
            viewModel.updateLocationAndCalculateQibla()
        } else locationPermissionLauncher.launch(permissions)
    }
    LaunchedEffect(uiState.isAligned) {
        if (uiState.isAligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    LaunchedEffect(Unit) { viewModel.updateLocationAndCalculateQibla() }

    val weak = uiState.hasCompassSensors && uiState.calibrationMessage != null
    var calibrating by rememberSaveable { mutableStateOf(false) }
    var offered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(weak) { if (!weak) calibrating = false }
    val blocked = weak && !uiState.hasFreshHeading
    LaunchedEffect(blocked) {
        if (blocked && !offered) {
            // Interrupt only when no direction can be shown at all; an approximate one explains itself on screen.
            delay(WEAK_SENSOR_SHEET_DELAY_MS)
            offered = true
            calibrating = true
        }
    }

    Surface(Modifier.fillMaxSize(), color = colors.surfaceBase, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.widthIn(max = 560.dp)) { IhsanScreenTitle(stringResource(R.string.qibla_title), onBack = onNavigateBack) }
            when {
                uiState.isLoading && !uiState.hasCalculatedBearing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accentContent)
                }
                uiState.error != null && !uiState.hasCalculatedBearing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IhsanErrorState(title = stringResource(R.string.qibla_no_location), message = uiState.error.orEmpty(), onRetry = refreshLocation)
                }
                else -> Column(
                    Modifier.widthIn(max = 560.dp).fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                ) {
                    val degrees = uiState.qiblaAngle.roundToInt().arabic()
                    QiblaStatus(
                        guidance = when {
                            uiState.hasFreshHeading -> qiblaGuidance(qiblaTurn(uiState.compassRotation, uiState.qiblaAngle), uiState.isAligned, uiState.isApproximate)
                            else -> QiblaGuidance(
                                stringResource(R.string.qibla_from_north, degrees),
                                when {
                                    uiState.isFieldDisturbed -> stringResource(R.string.qibla_field_disturbed)
                                    uiState.locationUnavailable -> stringResource(R.string.qibla_last_location)
                                    !uiState.hasCompassSensors -> stringResource(R.string.ui_qibla_screen_73867b94)
                                    else -> uiState.calibrationMessage ?: stringResource(R.string.qibla_waiting)
                                }
                            )
                        },
                        aligned = uiState.isAligned
                    )
                    if (uiState.isApproximate) Text(
                        stringResource(if (weak) R.string.qibla_approximate else R.string.qibla_last_location),
                        style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center
                    )
                    // With no reading, or a disturbed one, the dial would point anywhere, so it is not shown.
                    if (uiState.hasFreshHeading) QiblaCompass(
                        bearing = uiState.compassRotation,
                        qiblaDirection = uiState.qiblaAngle,
                        isAligned = uiState.isAligned,
                        modifier = Modifier.fillMaxWidth(.94f).widthIn(max = 420.dp).aspectRatio(1f)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val refreshLabel = stringResource(R.string.ui_qibla_screen_996a9398)
                        IhsanPill(stringResource(R.string.qibla_from_place, uiState.locationName.ifBlank { stringResource(R.string.qibla_your_place) }, degrees),
                            refreshLocation, Modifier.semantics { contentDescription = refreshLabel }, icon = DesignR.drawable.ihsan_icon_pin)
                        if (uiState.hasCompassSensors) IhsanPill(
                            stringResource(when {
                                weak -> R.string.ui_qibla_screen_0a249246
                                uiState.hasFreshHeading -> R.string.ui_qibla_screen_d3100444
                                else -> R.string.ui_qibla_screen_60c94cd7
                            }),
                            { calibrating = true },
                            icon = if (weak || !uiState.hasFreshHeading) DesignR.drawable.ihsan_icon_alert else DesignR.drawable.ihsan_icon_check
                        )
                    }
                    if (uiState.cityAndCountry.isNotBlank()) Text(uiState.cityAndCountry, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }

    if (calibrating) ModalBottomSheet(onDismissRequest = { calibrating = false }, containerColor = colors.surfaceElevated) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.qibla_calibrate_title), style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Image(painterResource(R.drawable.ihsan_qibla_calibration), null, Modifier.size(84.dp))
                Text(stringResource(R.string.qibla_calibrate_message), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            }
            IhsanButton(onClick = { calibrating = false }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.qibla_calibrate_ok)) }
        }
    }
}

@Composable
private fun QiblaStatus(guidance: QiblaGuidance, aligned: Boolean) {
    val colors = IhsanTheme.colors
    val container by animateColorAsState(if (aligned) colors.brand else colors.surfaceElevated, label = "qiblaStatus")
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = container,
        contentColor = if (aligned) colors.onBrand else colors.textPrimary) {
        Column(Modifier.heightIn(min = 104.dp).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
            Text(guidance.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            // Only the hint is announced: it changes by zone, while the degrees change many times a second.
            Text(guidance.hint, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge,
                color = if (aligned) colors.onBrandMuted else colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

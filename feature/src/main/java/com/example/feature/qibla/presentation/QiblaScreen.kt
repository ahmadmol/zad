package com.example.feature.qibla.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.QiblaCompass
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import org.koin.androidx.compose.koinViewModel

private fun Number.toArabicDigits(): String {
    val western = this.toString()
    val arabicChars = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return western.map { ch ->
        if (ch in '0'..'9') arabicChars[ch - '0'] else ch
    }.joinToString("")
}

@Composable
fun QiblaScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: QiblaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, viewModel) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> viewModel.setCompassActive(true)
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> viewModel.setCompassActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.setCompassActive(lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); viewModel.setCompassActive(false) }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) viewModel.updateLocationAndCalculateQibla()
    }

    LaunchedEffect(uiState.isAligned) {
        if (uiState.isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.updateLocationAndCalculateQibla()
    }

    val isDark = IhsanTheme.isDark
    val darkTealColor = if (isDark) IhsanTheme.colors.textPrimary else IhsanTheme.colors.accentContent
    val darkTealSubtext = IhsanTheme.colors.textSecondary
    val cardBg = if (isDark) IhsanTheme.colors.surfaceElevated else IhsanTheme.colors.surfaceMint
    val cardBorder = IhsanTheme.colors.borderSubtle

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            com.example.designsystem.component.IhsanTopBar(stringResource(R.string.home_hero_qibla_btn), onNavigateBack = onNavigateBack,
                subtitle = stringResource(R.string.ui_qibla_screen_176109cc), actions = {
                    IconButton(onClick = {
                        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (allowed) viewModel.updateLocationAndCalculateQibla()
                        else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }, enabled = !uiState.isLoading) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.ui_qibla_screen_996a9398), tint = IhsanTheme.colors.accentContent)
                    }
                })
            Text(uiState.cityAndCountry.ifBlank { "الموقع غير متاح" },
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium,
                color = IhsanTheme.colors.textSecondary)

            // 2. Large Compass Dial
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth(.86f).aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = IhsanTheme.colors.accentContent)
                    }
                } else if (uiState.error != null && !uiState.hasCalculatedBearing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(.86f).aspectRatio(1f)
                            .clip(CircleShape)
                            .background(IhsanTheme.colors.surfaceElevated)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.error ?: "خطأ في تحديد الموقع",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            IconButton(onClick = { viewModel.updateLocationAndCalculateQibla() }) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "إعادة المحاولة",
                                    tint = IhsanTheme.colors.selectedContent
                                )
                            }
                        }
                    }
                } else {
                    val animatedBearing by animateFloatAsState(
                        targetValue = uiState.compassRotation,
                        animationSpec = tween(durationMillis = 200)
                    )
                    QiblaCompass(
                        bearing = animatedBearing,
                        qiblaDirection = uiState.qiblaAngle,
                        isAligned = uiState.isAligned,
                        modifier = Modifier.fillMaxWidth(.86f).aspectRatio(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Qibla Degree & Bearing Display
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.home_hero_qibla_btn),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = darkTealSubtext
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (uiState.error != null && !uiState.hasCalculatedBearing) "—" else "°${uiState.qiblaAngle.toInt().toArabicDigits()}",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = darkTealColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Bottom Cards Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Info Cards Row (Saved Location Card + Sensor Accuracy Card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Location Card
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(darkTealColor.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ihsan_icon_location),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = uiState.locationName.ifBlank { stringResource(R.string.default_city) },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = darkTealColor
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = uiState.cityAndCountry.ifBlank { "آخر موقع محفوظ" },
                                    fontSize = 12.sp,
                                    color = darkTealSubtext
                                )
                            }
                        }
                    }

                    // Sensor Accuracy Card
                    val accuracyText = when {
                        !uiState.hasCompassSensors -> stringResource(R.string.ui_qibla_screen_73867b94)
                        uiState.calibrationMessage != null -> stringResource(R.string.ui_qibla_screen_0a249246)
                        uiState.sensorAccuracy != null -> stringResource(R.string.ui_qibla_screen_d3100444)
                        else -> stringResource(R.string.ui_qibla_screen_60c94cd7)
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(IhsanTheme.colors.success.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = null,
                                    tint = IhsanTheme.colors.success,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = accuracyText,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IhsanTheme.colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = stringResource(R.string.ui_qibla_screen_b5e89b61),
                                    fontSize = 12.sp,
                                    color = darkTealSubtext
                                )
                            }
                        }
                    }
                }

                // Calibration Guidance Banner Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ihsan_qibla_calibration),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ui_qibla_screen_3642981f),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = darkTealColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = uiState.calibrationMessage ?: "لتحسين دقة البوصلة",
                                fontSize = 12.sp,
                                color = darkTealSubtext
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = darkTealSubtext.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

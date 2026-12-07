package com.example.feature.splashScreen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import androidx.compose.ui.res.stringResource

@Composable
fun SplashScreen(onNavigateToOnboarding: () -> Unit, onNavigateToMain: () -> Unit,
    viewModel: StartupViewModel = org.koin.androidx.compose.koinViewModel(), onStartupResolved: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.loading, state.onboardingCompleted, state.error) {
        if (!state.loading && state.error == null) {
            when (state.onboardingCompleted) {
                true -> {
                    onStartupResolved()
                    onNavigateToMain()
                }
                false -> {
                    onStartupResolved()
                    onNavigateToOnboarding()
                }
                null -> Unit
            }
        }
        // The system splash waits for this signal; without it an error would never be drawn.
        if (state.error != null) onStartupResolved()
    }
    if (state.error != null) IhsanErrorState(title = stringResource(R.string.ui_splash_screen_31c9bbe0), message = state.error,
        retryLabel = "إعادة المحاولة", onRetry = viewModel::retry, modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding())
    else SplashScreenContent(IhsanTheme.isDark)
}


/**
 * Continues the system splash without a visible jump: the same background and logo, then a short
 * fade-and-rise entrance, the tagline under a gold ornament, and a slim progress bar. No full-screen
 * bitmap is decoded at launch.
 */
@Composable
fun SplashScreenContent(isDark: Boolean) {
    val colors = IhsanTheme.colors
    // Must equal app/res/values{,-night}/startup_colors.xml ihsan_startup_surface, or launch flashes.
    val background = if (isDark) Color(0xFF0B1210) else Color(0xFFF5F1E8)
    val goldColor = colors.goldAccent
    val motion = com.example.designsystem.theme.rememberIhsanMotionEnabled()
    var entered by remember { mutableStateOf(!motion) }
    LaunchedEffect(Unit) { entered = true }
    val reveal by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(if (motion) 520 else 0),
        label = "splashReveal"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .background(
                Brush.radialGradient(
                    listOf(colors.accentContent.copy(alpha = if (isDark) .14f else .08f), Color.Transparent),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = reveal
                translationY = (1f - reveal) * 24.dp.toPx()
                val s = 0.94f + 0.06f * reveal
                scaleX = s; scaleY = s
            }
        ) {
            IhsanTextWithKaabaIcon("إحسان", colors.accentContent, logoHeight = 96.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.ui_splash_screen_b988ecf7),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary
            )
            GoldRosetteDivider(goldColor, Modifier.padding(top = 14.dp))
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 48.dp)
                .graphicsLayer { alpha = reveal },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier.width(120.dp).height(3.dp),
                color = colors.accentContent,
                trackColor = colors.accentContent.copy(alpha = .15f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.ui_splash_screen_817e053e),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun GoldRosetteDivider(goldColor: Color, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = modifier) {
        Box(Modifier.width(48.dp).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, goldColor))))
        Spacer(Modifier.width(8.dp))
        Canvas(Modifier.size(14.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val star = Path().apply {
                moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
            }
            drawPath(star, goldColor)
            rotate(45f, Offset(cx, cy)) { drawPath(star, goldColor) }
            drawCircle(Color.White.copy(alpha = 0.7f), r * 0.28f, Offset(cx, cy))
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.width(48.dp).height(1.dp).background(Brush.horizontalGradient(listOf(goldColor, Color.Transparent))))
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Splash Light", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SplashScreenPreviewLight() {
    IhsanTheme(darkTheme = false) {
        SplashScreenContent(isDark = false)
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Splash Dark", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SplashScreenPreviewDark() {
    IhsanTheme(darkTheme = true) {
        SplashScreenContent(isDark = true)
    }
}

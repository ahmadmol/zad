package com.example.feature.splashScreen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.rememberIhsanMotionEnabled
import com.example.feature.R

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
    else SplashScreenContent()
}

@Composable
fun SplashScreenContent() {
    val background = colorResource(R.color.ihsan_startup_surface)
    val gold = Color(0xFFE1BB75)
    val loadingLabel = stringResource(R.string.ui_splash_screen_817e053e)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF192A22), background),
                        center = center,
                        radius = size.minDimension * 0.66f
                    )
                )
            }
            .padding(horizontal = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ihsan_startup_wordmark),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            modifier = Modifier.widthIn(max = 224.dp).fillMaxWidth()
        )
        if (rememberIhsanMotionEnabled()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 36.dp)
                    .width(64.dp)
                    .height(2.dp)
                    .semantics { contentDescription = loadingLabel },
                color = gold,
                trackColor = gold.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Splash Light", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SplashScreenPreviewLight() {
    IhsanTheme(darkTheme = false) {
        SplashScreenContent()
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Splash Dark", locale = "ar", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun SplashScreenPreviewDark() {
    IhsanTheme(darkTheme = true) {
        SplashScreenContent()
    }
}

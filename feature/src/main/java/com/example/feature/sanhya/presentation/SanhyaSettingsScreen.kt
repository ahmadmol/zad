package com.example.feature.sanhya.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.feature.learning.presentation.components.LearningSettingsScreen
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun SanhyaSettingsScreen(viewModel: SanhyaViewModel, onNavigateBack: () -> Unit, modifier: Modifier = Modifier,
    onNavigateToGeneralSettings: (() -> Unit)? = null) {
    LearningSettingsScreen(stringResource(R.string.ui_sanhya_settings_screen_bae179a2), onNavigateBack, modifier, onNavigateToGeneralSettings)
}

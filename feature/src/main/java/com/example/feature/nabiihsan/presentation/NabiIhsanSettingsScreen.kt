package com.example.feature.nabiihsan.presentation

import androidx.compose.runtime.Composable
import com.example.feature.learning.presentation.components.LearningSettingsScreen
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun NabiIhsanSettingsScreen(viewModel: NabiIhsanViewModel = koinViewModel(), onNavigateBack: () -> Unit = {}) {
    LearningSettingsScreen(stringResource(R.string.ui_nabi_ihsan_settings_screen_875a538d), onNavigateBack)
}

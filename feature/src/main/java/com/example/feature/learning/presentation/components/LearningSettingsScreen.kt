package com.example.feature.learning.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun LearningSettingsScreen(title: String, onBack: () -> Unit, modifier: Modifier = Modifier,
    onGeneralSettings: (() -> Unit)? = null) {
    Scaffold(modifier = modifier, containerColor = IhsanTheme.colors.surfaceBase, contentWindowInsets = WindowInsets(0,0,0,0),
        topBar = { IhsanTopBar(title, style = IhsanTopBarStyle.CompactSkyline, onNavigateBack = onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DisabledLearningSetting(stringResource(R.string.ui_learning_settings_screen_771021c5), stringResource(R.string.ui_learning_settings_screen_e7dfad47))
            DisabledLearningSetting(stringResource(R.string.ui_learning_settings_screen_5272722b), stringResource(R.string.ui_learning_settings_screen_881d22ff))
            DisabledLearningSetting(stringResource(R.string.ui_learning_settings_screen_adc7c01f), stringResource(R.string.ui_learning_settings_screen_6ecee466))
            Text(stringResource(R.string.ui_learning_settings_screen_6329ffae),
                style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            onGeneralSettings?.let { navigate -> Button(onClick = navigate) { Text(stringResource(R.string.ui_learning_settings_screen_1e081b1c)) } }
        }
    }
}

@Composable
private fun DisabledLearningSetting(title: String, description: String) {
    Surface(color = IhsanTheme.colors.surfaceElevated, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = IhsanTheme.colors.textPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = IhsanTheme.colors.textSecondary)
            }
            Switch(checked = false, onCheckedChange = null, enabled = false)
        }
    }
}

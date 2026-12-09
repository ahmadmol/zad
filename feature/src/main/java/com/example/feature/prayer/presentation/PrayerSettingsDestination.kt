package com.example.feature.prayer.presentation

import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanTopBar
import com.example.feature.R
import org.koin.androidx.compose.koinViewModel

@Composable
fun PrayerSettingsDestination(onBack: () -> Unit, viewModel: PrayerViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectCity by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { IhsanTopBar(stringResource(R.string.settings_prayer_title), onNavigateBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(state.locationName, style = MaterialTheme.typography.titleMedium)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    if (selectCity) {
        CitySelectionBottomSheet(
            onDismiss = { selectCity = false },
            onCitySelected = { city ->
                viewModel.onAction(PrayerAction.OnUpdateManualLocation(city.name, city.lat, city.lng))
                selectCity = false
            }
        )
    } else {
        PrayerSettingsBottomSheet(
            onDismiss = onBack,
            onUpdateMethod = { viewModel.onAction(PrayerAction.OnUpdateCalculationMethod(it)) },
            onUpdateMadhab = { viewModel.onAction(PrayerAction.OnUpdateMadhhab(it)) },
            onUpdateLocationMode = { viewModel.onAction(PrayerAction.OnUpdateLocationMode(it)) },
            onUpdateSound = { viewModel.onAction(PrayerAction.OnUpdateSound(it)) },
            onUpdatePrePrayer = { viewModel.onAction(PrayerAction.OnUpdatePrePrayerMinutes(it)) },
            onSelectCityClick = { selectCity = true }
        )
    }
}

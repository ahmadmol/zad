package com.example.feature.ihsanplus.prayerassist.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.ihsanplus.prayerassist.domain.model.IhsanPlusPrayerNotificationPreferences
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun IhsanPlusPrayerNotificationPreferencesCard(
    preferences: IhsanPlusPrayerNotificationPreferences,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(IhsanTheme.spacing.medium)
    ) {
        Column(
            modifier = Modifier.padding(IhsanTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(IhsanTheme.spacing.small)
        ) {
            Text(
                text = stringResource(R.string.polish_notification_settings),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            PreferenceRow(label = stringResource(R.string.ui_ihsan_plus_prayer_notification_preferences_card_437ffafc), isEnabled = preferences.adhanEnabled)
            PreferenceRow(label = stringResource(R.string.ui_ihsan_plus_prayer_notification_preferences_card_69643f10, preferences.prePrayerReminderMinutes), isEnabled = preferences.prePrayerReminderEnabled)
            PreferenceRow(label = stringResource(R.string.ui_ihsan_plus_prayer_notification_preferences_card_d205765a, preferences.iqamaReminderMinutes), isEnabled = preferences.iqamaReminderEnabled)
            
            HorizontalDivider(modifier = Modifier.padding(vertical = IhsanTheme.spacing.extraSmall))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.ui_ihsan_plus_prayer_notification_preferences_card_9e831015), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = preferences.silentModeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun PreferenceRow(label: String, isEnabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = isEnabled, onCheckedChange = null, enabled = false)
    }
}

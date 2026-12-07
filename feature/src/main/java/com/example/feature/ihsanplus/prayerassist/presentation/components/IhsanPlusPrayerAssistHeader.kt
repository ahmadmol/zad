package com.example.feature.ihsanplus.prayerassist.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun IhsanPlusPrayerAssistHeader(
    location: String,
    method: String,
    madhab: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(IhsanTheme.spacing.medium)
    ) {
        Text(
            text = stringResource(R.string.ui_ihsan_plus_prayer_assist_header_3ae30658),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = IhsanTheme.colors.accentContent
        )
        Spacer(modifier = Modifier.height(IhsanTheme.spacing.extraSmall))
        Text(
            text = stringResource(R.string.ui_ihsan_plus_prayer_assist_header_bbc895cf, location),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(IhsanTheme.spacing.small)
        ) {
            Text(
                text = stringResource(R.string.ui_ihsan_plus_prayer_assist_header_a84e82f3, method),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "|",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.ui_ihsan_plus_prayer_assist_header_9fbbe351, madhab),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(IhsanTheme.spacing.small))
        Text(
            text = stringResource(R.string.ui_ihsan_plus_prayer_assist_header_85a3a953),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

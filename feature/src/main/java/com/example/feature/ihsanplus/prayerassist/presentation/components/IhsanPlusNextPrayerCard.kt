package com.example.feature.ihsanplus.prayerassist.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.ihsanplus.prayerassist.domain.model.IhsanPlusNextPrayerInfo
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun IhsanPlusNextPrayerCard(
    nextPrayer: IhsanPlusNextPrayerInfo,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(IhsanTheme.spacing.medium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(IhsanTheme.spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.home_next_prayer_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = nextPrayer.prayerName,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = IhsanTheme.colors.accentContent
            )
            Text(
                text = nextPrayer.prayerTimeLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(IhsanTheme.spacing.small))
            Surface(
                color = IhsanTheme.colors.accentContent,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text(
                    text = nextPrayer.remainingTimeLabel,
                    modifier = Modifier.padding(horizontal = IhsanTheme.spacing.medium, vertical = IhsanTheme.spacing.extraSmall),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

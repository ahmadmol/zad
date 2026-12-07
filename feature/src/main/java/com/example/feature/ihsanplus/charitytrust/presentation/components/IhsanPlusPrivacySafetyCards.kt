package com.example.feature.ihsanplus.charitytrust.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.ihsanplus.charitytrust.domain.model.IhsanPlusBeneficiaryPrivacyGuideline
import com.example.feature.ihsanplus.charitytrust.domain.model.IhsanPlusContactSafetyGuideline
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun IhsanPlusPrivacySafetyCards(
    privacyGuidelines: List<IhsanPlusBeneficiaryPrivacyGuideline>,
    safetyGuidelines: List<IhsanPlusContactSafetyGuideline>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(IhsanTheme.spacing.medium)
    ) {
        // Privacy Section
        SectionHeader(title = stringResource(R.string.ui_ihsan_plus_privacy_safety_cards_d56665b7), icon = Icons.Default.Lock)
        privacyGuidelines.forEach { guideline ->
            GuidelineItem(title = guideline.title, description = guideline.description)
        }
        
        Spacer(modifier = Modifier.height(IhsanTheme.spacing.medium))
        
        // Safety Section
        SectionHeader(title = stringResource(R.string.ui_ihsan_plus_privacy_safety_cards_6b05044f), icon = Icons.Default.Security)
        safetyGuidelines.forEach { guideline ->
            GuidelineItem(title = guideline.title, description = guideline.description)
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = IhsanTheme.colors.accentContent, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(IhsanTheme.spacing.small))
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(IhsanTheme.spacing.small))
}

@Composable
private fun GuidelineItem(title: String, description: String) {
    Column(modifier = Modifier.padding(bottom = IhsanTheme.spacing.small)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

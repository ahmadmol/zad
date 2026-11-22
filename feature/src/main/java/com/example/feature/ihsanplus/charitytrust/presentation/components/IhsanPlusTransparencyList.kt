package com.example.feature.ihsanplus.charitytrust.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.ihsanplus.charitytrust.domain.model.IhsanPlusTransparencyItem
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun IhsanPlusTransparencyList(
    items: List<IhsanPlusTransparencyItem>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(IhsanTheme.spacing.medium)
    ) {
        Text(
            text = stringResource(R.string.ui_ihsan_plus_transparency_list_9a6ca8da),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(IhsanTheme.spacing.small))
        
        items.forEach { item ->
            ListItem(
                headlineContent = { Text(item.title, fontWeight = FontWeight.Bold) },
                supportingContent = { Text(item.description) },
                trailingContent = { 
                    Text(
                        item.valueLabel, 
                        style = MaterialTheme.typography.labelLarge,
                        color = IhsanTheme.colors.accentContent,
                        fontWeight = FontWeight.Bold
                    ) 
                },
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
            )
        }
    }
}

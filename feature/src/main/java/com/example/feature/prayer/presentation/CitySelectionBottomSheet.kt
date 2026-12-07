package com.example.feature.prayer.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.prayer.domain.model.City
import com.example.feature.prayer.domain.model.CityProvider
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySelectionBottomSheet(
    onDismiss: () -> Unit,
    onCitySelected: (City) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IhsanTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.borderSubtle)
        },
        containerColor = colors.surfaceElevated
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = stringResource(R.string.ui_add_ehsan_screen_c5cf4811),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.accentContent,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                var query by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
                val visibleCities = androidx.compose.runtime.remember(query) {
                    CityProvider.cities.filter {
                        com.example.feature.core.search.ArabicSearch.matches(it.name + " " + it.country, query)
                    }
                }
                com.example.designsystem.component.IhsanSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.ui_city_selection_bottom_sheet_09198543),
                    onClear = { query = "" },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                if (visibleCities.isEmpty()) {
                    Text(stringResource(R.string.ui_city_selection_bottom_sheet_bec4c63c),
                        style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp))
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleCities, key = { "${it.name}_${it.country}" }) { city ->
                        CityItem(city = city, onClick = { 
                            onCitySelected(city)
                            onDismiss()
                        })
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
fun CityItem(city: City, onClick: () -> Unit) {
    val colors = IhsanTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.LocationCity,
            contentDescription = null,
            tint = IhsanTheme.colors.accentContent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = city.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = city.country,
                fontSize = 12.sp,
                color = colors.textSecondary
            )
        }
    }
}

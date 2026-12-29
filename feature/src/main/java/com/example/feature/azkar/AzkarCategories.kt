package com.example.feature.azkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanPill
import com.example.feature.R
import com.example.feature.azkar.domain.model.AzkarPeriod
import com.example.feature.dashboard.icon
import com.example.designsystem.R as DesignR

/** The four daily periods first, then any other collection, then favourites. */
@Composable
internal fun AzkarPeriodChips(
    categories: List<String>,
    selectedCategory: String?,
    favoritesOnly: Boolean,
    onCategory: (String) -> Unit,
    onFavorites: () -> Unit
) {
    val periods = AzkarPeriod.entries
    val others = categories.filter { name -> name != TASBIH_CATEGORY && periods.none { it.category == name } }
    val names = periods.map { it.category } + others
    val list = rememberLazyListState()
    val selectedIndex = if (favoritesOnly) names.size else names.indexOf(selectedCategory)
    LaunchedEffect(selectedIndex) {
        val shown = list.layoutInfo.visibleItemsInfo
        if (selectedIndex >= 0 && shown.isNotEmpty() && shown.none { it.index == selectedIndex }) list.scrollToItem(selectedIndex)
    }
    LazyRow(
        Modifier.fillMaxWidth().selectableGroup(),
        state = list,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(names, key = { it }) { name ->
            IhsanPill(
                label = categoryChipLabel(name),
                onClick = { onCategory(name) },
                icon = periods.firstOrNull { it.category == name }?.icon() ?: DesignR.drawable.ihsan_icon_scroll,
                selected = !favoritesOnly && name == selectedCategory
            )
        }
        item(key = "favorites") {
            IhsanPill(stringResource(R.string.azkar_favorites), onFavorites, icon = DesignR.drawable.ihsan_icon_heart, selected = favoritesOnly)
        }
    }
}

internal const val TASBIH_CATEGORY = "تسبيح"

@Composable
internal fun categoryChipLabel(category: String): String = when (category) {
    AzkarPeriod.MORNING.category -> stringResource(R.string.azkar_category_morning)
    AzkarPeriod.EVENING.category -> stringResource(R.string.azkar_category_evening)
    AzkarPeriod.AFTER_PRAYER.category -> stringResource(R.string.azkar_category_after_prayer)
    AzkarPeriod.SLEEP.category -> stringResource(R.string.azkar_category_sleep)
    else -> category
}

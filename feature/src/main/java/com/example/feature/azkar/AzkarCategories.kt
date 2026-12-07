package com.example.feature.azkar

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.component.IhsanEmptyState
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import com.example.designsystem.component.IhsanTopBar
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun CategoryChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    val options = listOf<String?>(null) + categories
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(options, key = { it ?: "all" }) { category ->
            CategoryChip(
                label = if (category == null) stringResource(R.string.azkar_category_all)
                else categoryChipLabel(category),
                icon = categoryIcon(category),
                isSelected = selectedCategory == category,
                onClick = { onCategorySelected(category) }
            )
        }
    }
}

@Composable
internal fun CategoryChip(
    label: String,
    @DrawableRes icon: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = IhsanTheme.colors
    val time = if (com.example.designsystem.theme.rememberIhsanMotionEnabled()) {
        com.example.designsystem.theme.IhsanMotion.Standard
    } else 0
    val container by animateColorAsState(
        targetValue = if (isSelected) colors.brand else colors.surfaceElevated,
        animationSpec = tween(time),
        label = "azkarChipContainer"
    )
    val content by animateColorAsState(
        targetValue = if (isSelected) colors.onBrand else colors.textSecondary,
        animationSpec = tween(time),
        label = "azkarChipContent"
    )
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, if (isSelected) content.copy(alpha = 0.22f) else colors.borderSubtle),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(content),
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun CategoryCards(
    azkar: List<Zikr>,
    onOpenCategory: (String) -> Unit
) {
    val grouped = azkar.groupBy { it.category }
    LazyColumn(
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(grouped.entries.toList(), key = { it.key }) { (category, items) ->
            AzkarCategoryCard(
                category = category,
                count = items.size,
                onClick = { onOpenCategory(category) }
            )
        }
    }
}

@Composable
internal fun AzkarCategoryCard(
    category: String,
    count: Int,
    onClick: () -> Unit
) {
    val colors = IhsanTheme.colors
    val description = stringResource(R.string.azkar_category_semantics, category, count)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = if (category.contains("صباح")) colors.surfaceWarm else colors.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceMint),
                contentAlignment = Alignment.Center) {
                Icon(imageVector = when {
                    category.contains("الصباح") -> Icons.Default.WbSunny
                    category.contains("المساء") -> Icons.Default.NightsStay
                    category.contains("النوم") -> Icons.Default.Bedtime
                    else -> Icons.Default.Mosque
                }, contentDescription = null, modifier = Modifier.size(24.dp), tint = colors.accentContent)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = category,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.azkar_count_format, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Image(
                painter = painterResource(R.drawable.ic_azkar_chevron_rtl),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.textSecondary),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(18.dp)
            )
        }
    }
}

@DrawableRes
private fun categoryImage(category: String): Int = when {
    category.contains("صباح") -> R.drawable.img_azkar_morning
    category.contains("مساء") -> R.drawable.img_azkar_evening
    category.contains("بعد الصلاة") -> R.drawable.img_azkar_after_prayer
    category.contains("نوم") -> R.drawable.img_azkar_sleep
    else -> R.drawable.img_azkar_various
}

@DrawableRes
internal fun categoryIcon(category: String?): Int = when {
    category == null -> R.drawable.ic_azkar_all
    category.contains("صباح") -> R.drawable.ic_azkar_morning
    category.contains("مساء") -> R.drawable.ic_azkar_evening
    category.contains("بعد الصلاة") -> R.drawable.ic_azkar_after_prayer
    category.contains("نوم") -> R.drawable.ic_azkar_sleep
    else -> R.drawable.ic_azkar_various
}

@Composable
internal fun categoryChipLabel(category: String): String = when {
    category.contains("صباح") -> stringResource(R.string.azkar_category_morning)
    category.contains("مساء") -> stringResource(R.string.azkar_category_evening)
    category.contains("بعد الصلاة") -> stringResource(R.string.azkar_category_after_prayer)
    category.contains("نوم") -> stringResource(R.string.azkar_category_sleep)
    category == "تسبيح" -> stringResource(R.string.azkar_category_tasbih)
    else -> category
}

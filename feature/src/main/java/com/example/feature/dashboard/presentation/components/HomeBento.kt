package com.example.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import com.example.feature.dashboard.domain.model.HomeQuranSummary
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.dashboard.presentation.HomeDashboardUiState
import com.example.designsystem.R as DesignR

@Composable
internal fun HomeBento(
    state: HomeDashboardUiState,
    onSearch: () -> Unit,
    onReminders: () -> Unit,
    onQuran: () -> Unit,
    onContinue: (Int, Int) -> Unit,
    onAzkar: () -> Unit,
    onTasbih: () -> Unit,
    onHadith: () -> Unit,
    onAid: () -> Unit,
    onRetry: () -> Unit
) {
    val data = state.data
    val colors = IhsanTheme.colors
    val dimensions = IhsanTheme.dimens
    val tablet = LocalConfiguration.current.screenWidthDp.dp >= dimensions.tabletBreakpoint
    val gap = if (tablet) dimensions.bentoTabletGap else dimensions.bentoGap
    val margin = if (tablet) dimensions.tabletMargin else dimensions.screenHorizontal
    val rowHeight = if (tablet) dimensions.bentoTabletRow else dimensions.bentoRow
    val largeText = LocalDensity.current.fontScale >= 1.3f

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = margin, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val name = data.userName.takeUnless { it == "مستخدم إحسان" }.orEmpty()
            Surface(shape = CircleShape, color = colors.surfaceMint, contentColor = colors.accentContent) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    if (name.isBlank()) {
                        Icon(painterResource(DesignR.drawable.ihsan_icon_sparkle), null, Modifier.size(20.dp))
                    } else {
                        Text(name.first().toString(), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_greeting_salam), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(name.ifBlank { stringResource(R.string.home_hero_title) }, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            }
            IhsanHeaderAction(ImageVector.vectorResource(DesignR.drawable.ihsan_icon_search), stringResource(R.string.common_search), onSearch)
            IhsanHeaderAction(ImageVector.vectorResource(DesignR.drawable.ihsan_icon_bell), stringResource(R.string.reminders_redesign_title), onReminders)
        }

        val reading: @Composable (Modifier) -> Unit = { modifier ->
            HomeBentoReading(state.quran, modifier.heightIn(min = rowHeight * 3 + gap * 2), onQuran, onContinue, onRetry)
        }
        val azkar: @Composable (Modifier) -> Unit = { modifier ->
            IhsanBentoTile(modifier.heightIn(min = rowHeight * 2 + gap), IhsanBentoTone.Gold, 28.dp, onClick = onAzkar) {
                Icon(painterResource(DesignR.drawable.ihsan_icon_sunrise), null, Modifier.size(22.dp), tint = colors.goldContent)
                Text(data.dailyDuas.firstOrNull()?.category ?: stringResource(R.string.polish_service_azkar), style = MaterialTheme.typography.titleMedium)
                if (state.dhikr is HomeSectionState.Content) {
                    Text(data.dailyZikrPercentage, style = MaterialTheme.typography.bodySmall, color = colors.goldContent)
                    IhsanBentoProgress(data.dailyZikrProgress, color = colors.goldContent)
                }
            }
        }
        val tasbih: @Composable (Modifier) -> Unit = { modifier ->
            HomeShortcut(stringResource(R.string.tasbih_title), DesignR.drawable.ihsan_icon_beads, onTasbih, modifier.heightIn(min = rowHeight))
        }
        val hadith: @Composable (Modifier) -> Unit = { modifier ->
            HomeShortcut(stringResource(R.string.home_bento_hadith), DesignR.drawable.ihsan_icon_scroll, onHadith, modifier.heightIn(min = rowHeight))
        }

        if (state.isLoading) {
            IhsanSkeleton(Modifier.fillMaxWidth().height(rowHeight * 3 + gap * 2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    IhsanBentoTile(Modifier.weight(1f).height(rowHeight * 3 + gap * 2), IhsanBentoTone.Brand, 28.dp) {
                        Spacer(Modifier.size(width = 78.dp, height = 12.dp).shimmerEffect())
                        Spacer(Modifier.size(width = 116.dp, height = 26.dp).shimmerEffect())
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                        IhsanBentoTile(Modifier.height(rowHeight * 2 + gap), IhsanBentoTone.Gold, 28.dp) {
                            Spacer(Modifier.size(width = 90.dp, height = 20.dp).shimmerEffect())
                        }
                        IhsanBentoTile(Modifier.height(rowHeight)) {
                            Spacer(Modifier.size(width = 72.dp, height = 16.dp).shimmerEffect())
                        }
                    }
                }
            }
        } else if (largeText) {
            reading(Modifier.fillMaxWidth())
            azkar(Modifier.fillMaxWidth())
            tasbih(Modifier.fillMaxWidth())
            hadith(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                reading(Modifier.weight(if (tablet) 2f else 1f))
                if (tablet) {
                    azkar(Modifier.weight(1f))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                        tasbih(Modifier.fillMaxWidth())
                        hadith(Modifier.fillMaxWidth())
                    }
                } else {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                        azkar(Modifier.fillMaxWidth())
                        tasbih(Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (!state.isLoading) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                if (!tablet && !largeText) hadith(Modifier.weight(1f))
                HomeShortcut(stringResource(R.string.home_bento_aid), DesignR.drawable.ihsan_icon_aid, onAid,
                    Modifier.weight(1f).heightIn(min = rowHeight), IhsanBentoTone.Mint)
            }
        }
    }
}

@Composable
private fun HomeBentoReading(
    state: HomeSectionState<HomeQuranSummary>,
    modifier: Modifier,
    onQuran: () -> Unit,
    onContinue: (Int, Int) -> Unit,
    onRetry: () -> Unit
) {
    val colors = IhsanTheme.colors
    val position = (state as? HomeSectionState.Content)?.value
    val open: () -> Unit = when {
        position != null -> { { onContinue(position.surahId, position.ayahNumber) } }
        state is HomeSectionState.Error -> onRetry
        else -> onQuran
    }
    val title = when (state) {
        HomeSectionState.Loading -> stringResource(R.string.home_quran_position_loading)
        is HomeSectionState.Error -> stringResource(R.string.home_quran_position_error)
        else -> position?.surahName ?: stringResource(R.string.polish_service_quran)
    }
    val detail = when {
        position != null -> stringResource(R.string.home_quran_ayah_format, position.ayahNumber.toString())
        state is HomeSectionState.Error -> stringResource(R.string.common_retry)
        state is HomeSectionState.Loading -> null
        else -> stringResource(R.string.home_quran_browse_surahs)
    }
    IhsanBentoTile(modifier, IhsanBentoTone.Brand, 28.dp, onClick = open) {
        Text(stringResource(if (position == null) R.string.home_quran_start_title else R.string.home_quran_continue_title),
            color = colors.goldOnBrand, style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineMedium)
        detail?.let { Text(it, color = colors.onBrandMuted, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.weight(1f))
        IhsanArchIcon(DesignR.drawable.ihsan_icon_quran, Modifier.align(Alignment.End))
    }
}

@Composable
private fun HomeShortcut(
    title: String,
    icon: Int,
    onClick: () -> Unit,
    modifier: Modifier,
    tone: IhsanBentoTone = IhsanBentoTone.Surface
) {
    IhsanBentoTile(modifier, tone, contentPadding = 12.dp, onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), null, Modifier.size(22.dp), tint = IhsanTheme.colors.accentContent)
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
    }
}

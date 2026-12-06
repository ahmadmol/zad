package com.example.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared dimensional rules. Prefer [IhsanTheme.spacing] for padding rhythm.
 */
@Immutable
data class IhsanDimens(
    val minTouchTarget: Dp = 48.dp,
    val controlHeight: Dp = 52.dp,
    val controlHeightCompact: Dp = 44.dp,
    val iconSmall: Dp = 16.dp,
    val iconMedium: Dp = 24.dp,
    val iconLarge: Dp = 48.dp,
    val radiusSmall: Dp = 10.dp,
    val radiusMedium: Dp = 14.dp,
    val radiusLarge: Dp = 20.dp,
    val radiusPill: Dp = 24.dp,
    val radiusSheet: Dp = 28.dp,
    val screenHorizontal: Dp = 16.dp,
    val sectionSpacing: Dp = 16.dp,
    val contentBottomSpacing: Dp = 16.dp,
    val bottomNavigationMinHeight: Dp = 62.dp,
    val tabletBreakpoint: Dp = 600.dp,
    val tabletMargin: Dp = 32.dp,
    val bentoGap: Dp = 10.dp,
    val bentoTabletGap: Dp = 16.dp,
    val bentoRow: Dp = 78.dp,
    val bentoTabletRow: Dp = 96.dp
)

val LocalIhsanDimens = staticCompositionLocalOf { IhsanDimens() }

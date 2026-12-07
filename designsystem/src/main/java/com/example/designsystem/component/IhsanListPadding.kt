package com.example.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Content padding for scrolling lists on screens without the bottom bar.
 *
 * The app draws edge to edge, so the last item must clear the gesture handle or the
 * 3-button navigation bar. Padding the list content (not the list itself) keeps items
 * scrolling behind the bar while the final item stays fully reachable, and keeps card
 * shadows from being clipped at the side edges.
 */
@Composable
fun ihsanListContentPadding(
    horizontal: Dp = 16.dp,
    top: Dp = 8.dp,
    bottom: Dp = 24.dp
): PaddingValues = PaddingValues(
    start = horizontal,
    end = horizontal,
    top = top,
    bottom = bottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
)

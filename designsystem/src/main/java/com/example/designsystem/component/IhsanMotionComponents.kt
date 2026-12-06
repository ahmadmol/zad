package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.example.designsystem.theme.IhsanMotion
import com.example.designsystem.theme.IhsanTheme
import com.example.designsystem.theme.rememberIhsanMotionEnabled

/**
 * Wraps every navigation destination.
 *
 * - Draws an opaque themed background, so nothing shows through during a back transition.
 * - Plays a short entrance (fade + 16 dp rise) once per back-stack entry. The flag is saveable, so
 *   returning to the screen, rotating or restoring the process never replays it.
 * - With reduced motion: a plain fade, no travel.
 *
 * Motion is applied in the draw phase (graphicsLayer) and never blocks input.
 */
@Composable
fun PageSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val motion = rememberIhsanMotionEnabled()
    var entered by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val progress = remember { Animatable(if (entered) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!entered) {
            progress.animateTo(1f, tween(if (motion) IhsanMotion.ElementMs else IhsanMotion.ReducedMs, easing = IhsanMotion.EnterEasing))
            entered = true
        }
    }
    val offsetPx = with(LocalDensity.current) { IhsanMotion.EntranceOffset.toPx() }
    Box(modifier.fillMaxSize().background(IhsanTheme.colors.surfaceBase)) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = if (motion) (1f - p) * offsetPx else 0f
        }) { content() }
    }
}

/**
 * Understated press feedback for cards and buttons: scales to [IhsanMotion.PressScale] while pressed.
 * Read in the draw phase; never used on navigation transitions. Pass the same InteractionSource
 * as the clickable so the scale tracks the real press.
 */
fun Modifier.ihsanPressScale(interactionSource: InteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = rememberIhsanMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed && motion) IhsanMotion.PressScale else 1f,
        animationSpec = tween(IhsanMotion.MicroMs),
        label = "pressScale"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * Entrance for one of the first few items of a list or section (capped stagger). Items beyond
 * [IhsanMotion.StaggerMaxItems] appear immediately, so long lists are never animated as a whole.
 * Plays once per [key] (saveable), not on every recomposition or scroll back.
 */
fun Modifier.ihsanStaggeredEntrance(index: Int): Modifier = composed {
    if (index >= IhsanMotion.StaggerMaxItems) return@composed this
    val motion = rememberIhsanMotionEnabled()
    var entered by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val progress = remember { Animatable(if (entered || !motion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!entered) {
            progress.animateTo(1f, tween(IhsanMotion.ElementMs, delayMillis = index * IhsanMotion.StaggerMs, easing = IhsanMotion.EnterEasing))
            entered = true
        }
    }
    val offsetPx = with(LocalDensity.current) { IhsanMotion.EntranceOffset.toPx() / 2 }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * offsetPx
    }
}

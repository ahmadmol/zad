package com.example.designsystem.theme

import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.unit.dp

/** Re-read on resume so a system animation-setting change is honored without restart. */
@Composable
fun rememberIhsanMotionEnabled(): Boolean {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    fun enabled() = runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }.getOrDefault(true)
    var result by remember { mutableStateOf(enabled()) }
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) result = enabled() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return result
}

/**
 * The single source of motion timing for Ihsan. Screens use these tokens and never hard-code timings.
 * Spatial motion (position, size) may use the emphasized easings; colour and alpha use plain fades.
 */
object IhsanMotion {
    const val Quick = 120
    const val Standard = 200
    const val Entrance = 320
    const val SkeletonPulse = 1400

    /** Press, toggle, selection. */
    const val MicroMs = 120
    /** Element entrance or fade. */
    const val ElementMs = Standard
    /** Page and back transitions. */
    const val PageMs = Entrance
    /** Reduced-motion crossfade: same states, no travel. */
    const val ReducedMs = 0
    /** Stagger step between sibling entrances (capped by [StaggerMaxItems]). */
    const val StaggerMs = 40
    const val StaggerMaxItems = 6

    /** Scale applied to cards and buttons while pressed (never to navigation). */
    const val PressScale = 0.97f
    /** Extra elevation for a selected chip or card. */
    val SelectedLift = 2.dp
    /** Vertical travel of an element entrance. */
    val EntranceOffset = 16.dp

    /** Emphasized decelerate: things arriving. */
    val EnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    /** Emphasized accelerate: things leaving. */
    val ExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

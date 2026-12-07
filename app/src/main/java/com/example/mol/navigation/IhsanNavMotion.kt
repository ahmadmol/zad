package com.example.mol.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.designsystem.component.PageSurface
import com.example.designsystem.theme.IhsanMotion

/*
 * Navigation motion policy (motion rules §4):
 * - Forward host transitions are None; each screen's PageSurface draws its own entrance.
 * - Back (button, system and gesture) slides toward End with a fade. Never any scaling, so the
 *   previous screen is never shrunk. navigation-compose 2.8 has no predictivePop* slots, so these
 *   pop transitions also drive the predictive-back gesture.
 * - SlideDirection.End keeps the direction correct in RTL.
 */

fun AnimatedContentTransitionScope<NavBackStackEntry>.pagePopEnter(): EnterTransition =
    slideIntoContainer(SlideDirection.End, tween(IhsanMotion.PageMs, easing = IhsanMotion.EnterEasing)) { it / 5 } +
        fadeIn(tween(IhsanMotion.PageMs))

fun AnimatedContentTransitionScope<NavBackStackEntry>.pagePopExit(): ExitTransition =
    slideOutOfContainer(SlideDirection.End, tween(IhsanMotion.PageMs, easing = IhsanMotion.ExitEasing)) { it / 5 } +
        fadeOut(tween(IhsanMotion.PageMs))

/** A destination wrapped in [PageSurface]: opaque background and a once-per-entry entrance. */
fun NavGraphBuilder.ihsanComposable(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(route = route, arguments = arguments, deepLinks = deepLinks) { entry ->
        PageSurface { content(entry) }
    }
}

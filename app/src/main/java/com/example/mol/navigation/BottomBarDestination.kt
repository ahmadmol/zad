package com.example.mol.navigation

/**
 * Valid root destinations for the Bottom Navigation Bar.
 * Child / detail / unknown screens are not represented here.
 * Quran and Prayer are daily-use roots, so they sit directly in the bar.
 */
enum class BottomBarDestination(val route: String) {
    HOME(Screen.Home.route),
    QURAN(Screen.Quran.route),
    PRAYER(Screen.Prayer.route),
    EHSAN(Screen.Donations.route),
    PROFILE(Screen.Profile.route)
}

/**
 * Resolves a route string to a [BottomBarDestination].
 *
 * Strict Policy:
 * - Only explicit root routes for Home, Quran, Prayer, Ehsan, and Profile return a destination.
 * - Child routes (e.g. the Quran reader) and unknown routes return null.
 * - No default/fallback to Home.
 */
fun resolveBottomBarDestination(route: String?): BottomBarDestination? {
    if (route == null) return null

    return when (route) {
        Screen.Home.route -> BottomBarDestination.HOME
        Screen.Quran.route -> BottomBarDestination.QURAN
        Screen.Prayer.route -> BottomBarDestination.PRAYER
        Screen.Donations.route -> BottomBarDestination.EHSAN
        Screen.Profile.route -> BottomBarDestination.PROFILE
        else -> null
    }
}

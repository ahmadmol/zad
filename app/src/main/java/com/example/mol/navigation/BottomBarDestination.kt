package com.example.mol.navigation

/**
 * Valid root destinations for the Bottom Navigation Bar.
 * Child / detail / unknown screens are not represented here.
 * The bar holds what people open every day: Quran, Prayer and Azkar are roots of their own,
 * while the private contribution log lives inside Profile.
 */
enum class BottomBarDestination(val route: String) {
    HOME(Screen.Home.route),
    QURAN(Screen.Quran.route),
    PRAYER(Screen.Prayer.route),
    AZKAR(Screen.Azkar.route),
    PROFILE(Screen.Profile.route)
}

/**
 * Resolves a route string to a [BottomBarDestination].
 *
 * Strict Policy:
 * - Only explicit root routes for Home, Quran, Prayer, Azkar, and Profile return a destination.
 * - Azkar takes optional arguments, so its registered pattern and its deep links
 *   ("azkar_screen?period=EVENING") resolve to the same root.
 * - Child routes (e.g. the Quran reader) and unknown routes return null.
 * - No default/fallback to Home.
 */
fun resolveBottomBarDestination(route: String?): BottomBarDestination? {
    if (route == null) return null

    return when (route) {
        Screen.Home.route -> BottomBarDestination.HOME
        Screen.Quran.route -> BottomBarDestination.QURAN
        Screen.Prayer.route -> BottomBarDestination.PRAYER
        Screen.Profile.route -> BottomBarDestination.PROFILE
        else -> if (route.substringBefore('?') == Screen.Azkar.route) BottomBarDestination.AZKAR else null
    }
}

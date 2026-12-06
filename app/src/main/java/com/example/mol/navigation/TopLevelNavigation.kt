package com.example.mol.navigation

import androidx.navigation.NavHostController

/**
 * Navigates the same way the bottom bar does when [route] is a tab root (Home, Quran, Prayer,
 * Ehsan, Profile), and as a normal push otherwise.
 *
 * Pushing a tab root inside another tab's stack would make the next tab tap save that mixed
 * stack under every destination in it, so tapping a different tab later would restore the
 * wrong screen. Routing every jump to a root through here keeps each tab's history its own.
 */
fun NavHostController.navigateRespectingTabs(route: String) {
    if (resolveBottomBarDestination(route) != null) {
        navigate(route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    } else {
        navigate(route) { launchSingleTop = true }
    }
}

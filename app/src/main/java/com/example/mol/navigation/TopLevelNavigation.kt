package com.example.mol.navigation

import androidx.navigation.NavHostController

/**
 * Navigates the same way the bottom bar does when [route] is a tab root (Home, Quran, Prayer,
 * Azkar, Profile), and as a normal push otherwise.
 *
 * Pushing a tab root inside another tab's stack would make the next tab tap save that mixed
 * stack under every destination in it, so tapping a different tab later would restore the
 * wrong screen. Routing every jump to a root through here keeps each tab's history its own.
 *
 * A root opened with arguments (a specific zikr, or the evening azkar from a reminder) must show
 * exactly what was asked for, so it starts a fresh entry instead of restoring the saved one.
 */
fun NavHostController.navigateRespectingTabs(route: String) {
    if (resolveBottomBarDestination(route) != null) {
        val hasArguments = '?' in route
        navigate(route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = !hasArguments
            restoreState = !hasArguments
        }
    } else {
        navigate(route) { launchSingleTop = true }
    }
}

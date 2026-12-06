package com.example.mol.navigation

/**
 * Resolves a daily-activity action key to a graph route.
 * This is route matching only. It does not push, pop, or inspect the back stack.
 */
fun dailyActivityDestination(route: String): String? = when (route) {
    "services", Screen.Services.route -> Screen.Services.route
    "quran", "quran_list", Screen.Quran.route -> Screen.Quran.route
    "azkar", "azkar_screen", Screen.Azkar.route -> Screen.Azkar.route
    "dua", "dua_screen", Screen.Dua.route -> Screen.Dua.route
    "asma", "asma_screen", Screen.Asma.route -> Screen.Asma.route
    "tasbih", "tasbih_screen", Screen.Tasbih.route -> Screen.Tasbih.route
    "statistics", "statistics_screen", Screen.Statistics.route -> Screen.Statistics.route
    "global_search", Screen.GlobalSearch.route -> Screen.GlobalSearch.route
    "reminders_screen", Screen.Reminders.route -> Screen.Reminders.route
    "sanhya_main", Screen.SanhyaMain.route -> Screen.SanhyaMain.route
    "nabi_ihsan_main", Screen.NabiIhsanMain.route -> Screen.NabiIhsanMain.route
    "fahm_main", Screen.FahmMain.route -> Screen.FahmMain.route
    Screen.Qibla.route -> Screen.Qibla.route
    Screen.HaramLive.route -> Screen.HaramLive.route
    Screen.NabawiLive.route -> Screen.NabawiLive.route
    else -> null
}

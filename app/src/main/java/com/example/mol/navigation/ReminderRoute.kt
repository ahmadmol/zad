package com.example.mol.navigation

import com.example.feature.azkar.domain.model.AzkarPeriod
import com.example.feature.hadith.data.repository.HadithRepositoryImpl
import com.example.feature.reminders.ReminderPolicy
import com.example.feature.reminders.ReminderTarget

data class ReminderOpenRequest(val sequence: Long, val route: String)

// Never feed a route supplied by an external intent into the navigation controller.
internal fun reminderRoute(target: String?, duaId: Long): String? {
    fun hadith(id: Long) = "${Screen.Hadith.route}?hadithId=${HadithRepositoryImpl.OFFSET + id}"
    return when (ReminderTarget.entries.find { it.name == target }) {
        ReminderTarget.MORNING -> Screen.Azkar.period(AzkarPeriod.MORNING)
        ReminderTarget.EVENING -> Screen.Azkar.period(AzkarPeriod.EVENING)
        ReminderTarget.SALAWAT -> hadith(5377)
        ReminderTarget.ADHAN_DUA -> hadith(10635)
        ReminderTarget.DUA -> if (ReminderPolicy.validDua(duaId)) Screen.DuaDetail.createRoute(duaId) else null
        ReminderTarget.PRAYER -> Screen.Prayer.route
        null -> null
    }
}

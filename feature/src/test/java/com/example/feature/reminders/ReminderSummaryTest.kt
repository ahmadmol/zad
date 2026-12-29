package com.example.feature.reminders

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSummaryTest {
    @Test fun countsOnlyAvailableUnpausedReminders() {
        val date = LocalDate.of(2026, 12, 20)
        val enabled = AzkarReminderConfig(true, 8, 0, null)
        val list = listOf(enabled, enabled.copy(enabled = false), enabled.copy(style = ReminderStyle.QUIET),
            enabled.copy(pausedDay = date.toEpochDay()))
        assertEquals(0, ReminderPolicy.activeCount(list, date, false, emptySet()))
        assertEquals(1, ReminderPolicy.activeCount(list, date, true, setOf(ReminderStyle.QUIET)))
        assertEquals(2, ReminderPolicy.activeCount(list, date, true, emptySet()))
        assertEquals(3, ReminderPolicy.activeCount(list, date.plusDays(1), true, emptySet()))
    }
}

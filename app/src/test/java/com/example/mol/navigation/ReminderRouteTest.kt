package com.example.mol.navigation

import org.junit.Assert.*
import org.junit.Test

class ReminderRouteTest {
    @Test fun onlyKnownTargetsCanBeOpened() {
        assertNull(reminderRoute("settings_screen", 22201))
        assertNull(reminderRoute("DUA", -1))
        assertNull(reminderRoute("DUA", 999))
        assertEquals("dua_detail/22201", reminderRoute("DUA", 22201))
        assertEquals("azkar_screen?period=MORNING", reminderRoute("MORNING", -1))
        assertEquals("azkar_screen?period=EVENING", reminderRoute("EVENING", -1))
        assertEquals("hadith_screen?hadithId=100005377", reminderRoute("SALAWAT", -1))
        assertEquals("hadith_screen?hadithId=100010635", reminderRoute("ADHAN_DUA", -1))
        assertEquals(Screen.Prayer.route, reminderRoute("PRAYER", -1))
    }
}

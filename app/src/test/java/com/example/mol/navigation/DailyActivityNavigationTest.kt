package com.example.mol.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Route matching only. This test does not create a NavController or prove Back behavior.
 * The back stack is covered by ServicesBackStackRegressionTest.
 */
class DailyActivityNavigationTest {
    @Test fun `services key matches the all-services route without claiming a back stack`() {
        assertEquals(Screen.Services.route, dailyActivityDestination("services"))
        assertEquals("services", dailyActivityDestination("services"))
        assertNull(dailyActivityDestination("not_a_destination"))
    }
}

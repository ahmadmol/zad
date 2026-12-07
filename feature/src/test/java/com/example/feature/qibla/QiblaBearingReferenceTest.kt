package com.example.feature.qibla

import com.example.feature.qibla.util.QiblaManager
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Great-circle bearing to the Kaaba against the reference values published with the adhan
 * library's test suite (degrees clockwise from true north).
 */
class QiblaBearingReferenceTest {
    private fun bearing(lat: Double, lng: Double) = QiblaManager.calculateQiblaDirection(lat, lng).toDouble()

    @Test fun `matches published reference bearings worldwide`() {
        assertEquals(58.4817635, bearing(40.7128, -74.0059), 0.05)   // New York
        assertEquals(56.560189, bearing(38.9072, -77.0369), 0.05)    // Washington DC
        assertEquals(18.843822, bearing(37.7749, -122.4194), 0.05)   // San Francisco
        assertEquals(118.9872189, bearing(51.5074, -0.1278), 0.05)   // London
        assertEquals(119.1627122, bearing(48.8566, 2.3522), 0.05)    // Paris
        assertEquals(255.8817, bearing(33.7294, 73.0931), 0.05)      // Islamabad
        assertEquals(293.0213, bearing(35.6895, 139.6917), 0.05)     // Tokyo
        assertEquals(277.4996, bearing(-33.8688, 151.2093), 0.05)    // Sydney
    }

    @Test fun `bearing is always normalised to 0 until 360`() {
        listOf(0.0 to 0.0, -45.0 to 170.0, 60.0 to -150.0, 21.0 to 40.5).forEach { (lat, lng) ->
            val value = bearing(lat, lng)
            assert(value >= 0.0 && value < 360.0) { "bearing $value out of range" }
        }
    }
}

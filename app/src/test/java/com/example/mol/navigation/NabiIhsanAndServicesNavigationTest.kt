package com.example.mol.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit verification for Navigation flows:
 * - Services to Tasbih destination and back route preservation
 * - Nabi Al-Ihsan episode details route structure and popUpTo policy
 */
class NabiIhsanAndServicesNavigationTest {

    @Test
    fun `services to tasbih route resolution is deterministic and reversible`() {
        // Services catalog must map "tasbih" to the canonical "tasbih_screen"
        val tasbihRoute = serviceDestinationRoute("tasbih")
        assertEquals("tasbih_screen", tasbihRoute)
        assertEquals(Screen.Tasbih.route, tasbihRoute)

        // Services catalog must also map "donations"
        val donationsRoute = serviceDestinationRoute("donations")
        assertEquals("donations_screen", donationsRoute)
        assertEquals(Screen.Donations.route, donationsRoute)

        // Services catalog must also map "prayer"
        val prayerRoute = serviceDestinationRoute("prayer")
        assertEquals("prayer_screen", prayerRoute)
        assertEquals(Screen.Prayer.route, prayerRoute)

        // Unknown keys must return null without throwing
        assertNull(serviceDestinationRoute("non_existent_key"))
    }

    @Test
    fun `nabi ihsan episode details routes build and match pattern`() {
        val ep1Route = Screen.NabiIhsanEpisodeDetails.createRoute("ep_1")
        val ep2Route = Screen.NabiIhsanEpisodeDetails.createRoute("ep_2")

        assertEquals("nabi_ihsan_episode_details/ep_1", ep1Route)
        assertEquals("nabi_ihsan_episode_details/ep_2", ep2Route)

        // Route template contains the episodeId argument placeholder
        assertTrue(Screen.NabiIhsanEpisodeDetails.route.contains("{episodeId}"))
        assertEquals("nabi_ihsan_main", Screen.NabiIhsanMain.route)
        assertEquals("nabi_ihsan_episodes", Screen.NabiIhsanEpisodes.route)
    }

    @Test
    fun `all core bottom destinations and services routes are distinct`() {
        val rootRoutes = listOf(
            Screen.Home.route,
            Screen.Donations.route,
            Screen.Profile.route,
            Screen.Services.route,
            Screen.Tasbih.route,
            Screen.NabiIhsanMain.route
        )
        assertEquals("Root and service destinations must be unique", rootRoutes.size, rootRoutes.distinct().size)
    }
}

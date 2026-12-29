package com.example.feature.dashboard

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.core.search.ArabicSearch
import com.example.feature.dashboard.presentation.components.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ServiceDiscoveryTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun matchingAndOrdering() {
        assertEquals("prayer", matchingServices("الاذان مَوَاقِيت").single().route)
        assertEquals("tasbih", matchingServices("المسبحه").single().route)
        assertTrue(ArabicSearch.matches("سورة 125", "١۲٥"))
        val result = homeServices(listOf("removed", "settings", "settings", "quran"))
        assertEquals("pins only, in the order chosen", listOf("settings", "quran"), result.map { it.route })
        assertEquals("a small default until something is pinned", listOf("qibla", "tasbih", "hadith"), homeServices(emptyList()).map { it.route })
    }

    @Test fun savesOnlySixAndReleasesSlots() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val prefs = UserPreferences(PreferenceDataStoreFactory.create(scope = scope) {
                folder.root.resolve("home.preferences_pb")
            })
            val routes = ihsanServices.take(6).map { it.route }
            routes.forEach { assertTrue(prefs.toggleHomeShortcut(it)) }
            assertFalse(prefs.toggleHomeShortcut("settings"))
            assertTrue(prefs.toggleHomeShortcut(routes.first()))
            assertTrue(prefs.toggleHomeShortcut("settings"))
            assertEquals(routes.drop(1) + "settings", prefs.homeShortcuts.first())
        } finally { scope.coroutineContext.job.cancelAndJoin() }
    }
}

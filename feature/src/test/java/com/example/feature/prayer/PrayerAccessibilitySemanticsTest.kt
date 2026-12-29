package com.example.feature.prayer

import org.junit.Assert.assertFalse
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Accessibility guard for the current prayer screen's consolidated active card. */
class PrayerAccessibilitySemanticsTest {
    private val screen by lazy {
        val root = File(".").canonicalFile.let { dir ->
            generateSequence(dir) { it.parentFile }
                .firstOrNull { File(it, "settings.gradle.kts").exists() } ?: dir
        }
        File(root, "feature/src/main/java/com/example/feature/prayer/PrayerScreen.kt").readText()
    }

    @Test
    fun `next prayer name and time left are read together once`() {
        val body = functionBody("fun PrayerHero(")
        assertTrue(body.contains("semantics(mergeDescendants = true)"))
        assertTrue(body.contains("uiState.nextPrayerName"))
        assertTrue(body.contains("arabicTimeLeft("))
        // The text changes every minute; announcing it by itself would interrupt the person.
        assertFalse(body.contains("liveRegion"))
    }

    @Test
    fun `city stays visible and says what tapping it does`() {
        val body = functionBody("fun PrayerHero(")
        assertTrue(body.contains("Text(uiState.locationName"))
        assertTrue(body.contains("onClickLabel = \"تغيير المدينة\""))
    }

    private fun functionBody(marker: String): String {
        val start = screen.indexOf(marker)
        assertTrue("$marker missing", start >= 0)
        val end = screen.indexOf("fun ", start + marker.length).let { if (it < 0) screen.length else it }
        return screen.substring(start, end)
    }
}

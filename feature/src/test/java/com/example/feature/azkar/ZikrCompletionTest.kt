package com.example.feature.azkar

import com.example.feature.azkar.domain.model.Zikr
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZikrCompletionTest {
    private val finished = Zikr(
        id = 1, title = "أذكار الصباح", text = "…", currentCount = 3, targetCount = 3,
        category = "الصباح", isFavorite = false, source = "fixture", dailyProgress = 3
    )

    @Test
    fun `daily reset copy unlocks the counter for the new day`() {
        assertTrue(finished.isCompleted)
        // The repository resets yesterday's rows with copy(); completion must follow the new count.
        val reset = finished.copy(currentCount = 0, dailyProgress = 0)
        assertFalse(reset.isCompleted)
    }

    @Test
    fun `untargeted dhikr is never reported complete`() {
        assertFalse(finished.copy(targetCount = 0, currentCount = 99).isCompleted)
    }
}

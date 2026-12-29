package com.example.feature.dashboard

import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.domain.usecase.GetAzkarUseCase
import com.example.feature.dashboard.domain.model.HomeDhikrSummary
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.dashboard.domain.usecase.ObserveHomeDhikrSummaryUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDhikrProgressTest {
    private fun zikr(id: Long, count: Int, target: Int, category: String) = Zikr(
        id = id, title = "ذكر", text = "نص", currentCount = count, targetCount = target,
        category = category, isFavorite = false, source = "fixture"
    )

    @Test fun morningCardUsesCompletedMorningItemsOnly() = runTest {
        val items = listOf(
            zikr(1, 3, 3, "أذكار الصباح"), zikr(2, 2, 3, "أذكار الصباح"),
            zikr(3, 5, 5, "أذكار المساء"), zikr(4, 7, 0, "أذكار الصباح")
        )
        val get = mockk<GetAzkarUseCase> { every { this@mockk() } returns flowOf(items) }
        val summary = (ObserveHomeDhikrSummaryUseCase(get)().first() as HomeSectionState.Content).value
        assertEquals(0.5f, summary.morningProgress, 0.0001f)
        assertEquals(8f / 9f, summary.progress, 0.0001f)
    }

    private suspend fun progressOf(vararg azkar: Zikr): Float {
        val getAzkar = mockk<GetAzkarUseCase> { every { this@mockk() } returns flowOf(azkar.toList()) }
        val state = ObserveHomeDhikrSummaryUseCase(getAzkar)().first()
        return ((state as HomeSectionState.Content<HomeDhikrSummary>).value).progress
    }

    @Test
    fun `all daily azkar finished reads 100 percent despite free tasbih`() = runTest {
        val progress = progressOf(
            zikr(1, 3, 3, "أذكار الصباح"),
            zikr(2, 1, 1, "أذكار المساء"),
            zikr(3, 57, 0, "تسبيح") // free tasbih, no target
        )
        assertEquals(1f, progress, 0.0001f)
    }

    @Test
    fun `tasbih counts carried from yesterday do not inflate a fresh day`() = runTest {
        val progress = progressOf(
            zikr(1, 0, 3, "أذكار الصباح"),
            zikr(2, 33, 33, "تسبيح")
        )
        assertEquals(0f, progress, 0.0001f)
    }

    @Test
    fun `an over-counted zikr cannot mask unfinished ones`() = runTest {
        val progress = progressOf(
            zikr(1, 10, 1, "أذكار الصباح"),
            zikr(2, 0, 1, "أذكار المساء")
        )
        assertEquals(0.5f, progress, 0.0001f)
    }
}

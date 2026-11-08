package com.example.feature.dashboard

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.feature.azkar.data.local.dao.AzkarDao
import com.example.feature.core.preferences.DailyActivityIds
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.dashboard.data.DailyActivityRepositoryImpl
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicReference

class WeeklyCompletionConsistencyTest {

    private class MovingClock : Clock() {
        val time = AtomicReference(Instant.parse("2026-11-03T10:00:00Z"))
        var currentZone: ZoneId = ZoneOffset.UTC
        override fun getZone() = currentZone
        override fun withZone(zone: ZoneId): Clock = Clock.fixed(time.get(), zone)
        override fun instant() = time.get()
    }

    @Test fun `partial progress is not stored as completion and legacy dates stay untouched`() = runTest {
        val file = Files.createTempDirectory("weekly-completion").resolve("prefs.preferences_pb").toFile()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val clock = MovingClock()
            val prefs = UserPreferences(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }), clock)
            val legacy = "2026-10-01"
            val partialDay = "2026-11-03"
            prefs.recordDailyCompletedDate(legacy)
            prefs.incrementDailyActivityCount(DailyActivityIds.TASBEEH, 7)
            prefs.setDailyActivityCount(DailyActivityIds.TASBEEH, 50)

            val afterPartial = prefs.dailyCompletedDates.first()
            assertEquals(setOf(legacy), afterPartial)
            assertFalse(partialDay in afterPartial)

            val today = LocalDate.parse("2026-11-04")
            val yesterday = LocalDate.parse(partialDay)
            assertFalse(isWeeklyDayActive(yesterday, today, todayDoneCount = 0, afterPartial))
            assertTrue(isWeeklyDayActive(LocalDate.parse(legacy), today, todayDoneCount = 0, afterPartial))
            assertFalse(isWeeklyDayActive(today, today, todayDoneCount = 0, afterPartial))

            prefs.incrementDailyActivityCount(DailyActivityIds.TASBEEH, 50)
            val afterTargetReached = prefs.dailyCompletedDates.first()
            assertEquals(setOf(legacy, partialDay), afterTargetReached)

            prefs.markDailyActivityComplete(DailyActivityIds.QURAN_READING)
            val afterRealCompletion = prefs.dailyCompletedDates.first()
            assertEquals(setOf(legacy, partialDay), afterRealCompletion)
            assertTrue(isWeeklyDayActive(yesterday, today, todayDoneCount = 0, afterRealCompletion))

            clock.time.set(Instant.parse("2026-11-04T08:00:00Z"))
            prefs.ensureDailyActivitiesForDate("2026-11-04")
            prefs.incrementDailyActivityCount(DailyActivityIds.TASBEEH, 3)
            val afterNextPartialDay = prefs.dailyCompletedDates.first()
            assertEquals(setOf(legacy, partialDay), afterNextPartialDay)
            assertFalse("2026-11-04" in afterNextPartialDay)
            assertFalse(isWeeklyDayActive(today, today, todayDoneCount = 0, afterNextPartialDay))
        } finally {
            scope.cancel()
            scope.coroutineContext[Job]!!.join()
        }
    }

    @Test fun `observed summary adds today only for a full completion and keeps stored history`() = runTest {
        val clock = Clock.fixed(Instant.parse("2026-11-04T10:00:00Z"), ZoneOffset.UTC)
        val prefs = mockk<UserPreferences>()
        val dao = mockk<AzkarDao>()
        val legacy = setOf("2026-10-01")
        every { prefs.dailyCompletedDates } returns flowOf(legacy)
        every { dao.getAllAzkar() } returns flowOf(emptyList())

        every { prefs.dailyActivitySnapshot } returns flowOf("2026-11-04" to mapOf(DailyActivityIds.TASBEEH to 7))
        val partial = DailyActivityRepositoryImpl(prefs, clock, dao).observeToday().first()
        assertEquals(legacy, partial.completedDates)
        assertFalse(partial.items.single { it.id == DailyActivityIds.TASBEEH }.isCompleted)

        every { prefs.dailyActivitySnapshot } returns flowOf("2026-11-04" to mapOf(DailyActivityIds.QURAN_READING to 1))
        val completed = DailyActivityRepositoryImpl(prefs, clock, dao).observeToday().first()
        assertEquals(legacy + "2026-11-04", completed.completedDates)
        assertTrue(completed.items.single { it.id == DailyActivityIds.QURAN_READING }.isCompleted)
        assertFalse("2026-11-02" in completed.completedDates)
    }
}

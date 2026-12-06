package com.example.feature.core.util

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicReference

class MidnightDeadlineTest {

    private class MovingClock : Clock() {
        val time = AtomicReference(Instant.parse("2026-11-08T20:00:00Z"))
        var currentZone: ZoneId = ZoneOffset.UTC
        override fun getZone() = currentZone
        override fun withZone(zone: ZoneId): Clock = Clock.fixed(time.get(), zone)
        override fun instant() = time.get()
    }

    @Test fun `delay follows the injected zone and never polls under one second`() {
        val utcEvening = ZonedDateTime.parse("2026-11-08T22:00:00Z")
        assertEquals(2 * 60 * 60 * 1_000L + 100L, millisUntilNextMidnight(utcEvening))

        val tokyoMorning = utcEvening.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))
        assertEquals(17 * 60 * 60 * 1_000L + 100L, millisUntilNextMidnight(tokyoMorning))

        val almostMidnight = ZonedDateTime.parse("2026-11-08T23:59:59.500Z")
        assertEquals(1_000L, millisUntilNextMidnight(almostMidnight))
    }

    @Test fun `time change replaces the pending midnight wait`() = runTest {
        val clock = MovingClock()
        val deadline = MidnightDeadline(clock)
        val job = launch { deadline.awaitNextMidnight() }
        runCurrent()
        advanceTimeBy(60_000)
        assertTrue(job.isActive)

        clock.time.set(Instant.parse("2026-11-08T23:30:00Z"))
        deadline.onClockChanged()
        runCurrent()
        advanceTimeBy(30 * 60_000 + 200)
        assertTrue(job.isCompleted)
    }

    @Test fun `timezone change abandons the previous midnight deadline`() = runTest {
        val clock = MovingClock()
        clock.time.set(Instant.parse("2026-11-08T22:00:00Z"))
        val deadline = MidnightDeadline(clock)
        val job = launch { deadline.awaitNextMidnight() }
        runCurrent()

        clock.currentZone = ZoneId.of("Asia/Tokyo")
        deadline.onClockChanged()
        runCurrent()
        advanceTimeBy(3 * 60 * 60 * 1_000L)
        assertTrue(job.isActive)

        advanceTimeBy(17 * 60 * 60 * 1_000L)
        assertTrue(job.isCompleted)
    }

    @Test fun `cancelling the waiter stops it`() = runTest {
        val deadline = MidnightDeadline(MovingClock())
        val job = launch { deadline.awaitNextMidnight() }
        runCurrent()
        job.cancel()
        runCurrent()
        assertTrue(job.isCancelled)
        assertFalse(job.isActive)
        advanceTimeBy(24 * 60 * 60 * 1_000L)
        assertTrue(job.isCancelled)
    }
}

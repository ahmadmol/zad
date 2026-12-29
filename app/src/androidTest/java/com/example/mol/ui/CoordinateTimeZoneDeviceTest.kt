package com.example.mol.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.feature.prayer.domain.clock.PrayerClock
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class CoordinateTimeZoneDeviceTest {
    @Test fun packagedCoordinatesResolvePrayerDayIndependentlyOfDeviceZone() {
        val clock = PrayerClock(Clock.fixed(Instant.parse("2026-12-08T22:30:00Z"), ZoneOffset.UTC))
        val saved = PrayerLocationState.Available(
            PrayerLocation(33.5138, 36.2765, "دمشق"),
            PrayerLocationSource.Saved
        )
        val zone = clock.zoneFor(saved)
        assertEquals("Asia/Damascus", zone.id)
        assertEquals(LocalDate.of(2026, 12, 9), clock.today(zone))
    }
}

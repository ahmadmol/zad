package com.example.feature.prayer

import com.example.feature.prayer.domain.clock.PrayerClock
import com.example.feature.prayer.domain.location.CoordinateTimeZone
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinateTimeZoneTest {
    @Test fun resolvesIanaZonesOutsideTheManualCityList() {
        assertEquals("Asia/Damascus", CoordinateTimeZone.resolve(33.5138, 36.2765)?.id)
        assertEquals("Asia/Tokyo", CoordinateTimeZone.resolve(35.6762, 139.6503)?.id)
        assertEquals("Asia/Kathmandu", CoordinateTimeZone.resolve(27.73, 85.32)?.id)
        assertEquals("Europe/London", CoordinateTimeZone.resolve(51.5074, -0.1278)?.id)
        assertEquals("Africa/Ceuta", CoordinateTimeZone.resolve(35.889, -5.323)?.id)
        assertNull(CoordinateTimeZone.resolve(Double.NaN, 36.2765))
        assertNull(CoordinateTimeZone.resolve(-91.0, 0.0))
    }

    @Test fun prayerDayUsesCoordinatesWhenUtcIsStillOnThePreviousDay() {
        val clock = PrayerClock(Clock.fixed(Instant.parse("2026-12-08T22:30:00Z"), ZoneOffset.UTC))
        val damascus = PrayerLocation(33.5138, 36.2765, "دمشق")
        for (source in listOf(PrayerLocationSource.Device, PrayerLocationSource.Saved, PrayerLocationSource.Manual)) {
            val zone = clock.zoneFor(PrayerLocationState.Available(damascus, source))
            assertEquals("Asia/Damascus", zone.id)
            assertEquals(LocalDate.of(2026, 12, 9), clock.today(zone))
        }
        assertEquals(LocalDate.of(2026, 12, 8), clock.today())
    }
}

package com.example.feature.prayer.domain.calculator

import com.example.feature.prayer.data.calculator.AdhanPrayerCalculator
import com.example.feature.prayer.domain.model.CityProvider
import com.example.feature.prayer.domain.model.PrayerCalculationMethod
import com.example.feature.prayer.domain.model.PrayerCalculationMethod.*
import com.example.feature.prayer.domain.model.PrayerCalculationSettings
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.prayer.domain.model.PrayerMadhhab
import com.example.feature.prayer.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId

class RegionalPrayerMethodTest {
    private fun method(lat: Double, lng: Double) = RegionalPrayerMethod.recommend(lat, lng)

    @Test fun `automatic method follows the local authority`() {
        assertEquals(UMM_AL_QURA, method(21.4225, 39.8262))     // Makkah
        assertEquals(UMM_AL_QURA, method(24.7136, 46.6753))     // Riyadh
        assertEquals(EGYPTIAN, method(30.0444, 31.2357))        // Cairo
        assertEquals(EGYPTIAN, method(33.5138, 36.2765))        // Damascus
        assertEquals(EGYPTIAN, method(33.3152, 44.3661))        // Baghdad
        assertEquals(KUWAIT, method(29.3759, 47.9774))
        assertEquals(QATAR, method(25.2854, 51.5310))
        assertEquals(DUBAI, method(25.2048, 55.2708))
        assertEquals(TURKEY, method(41.0082, 28.9784))          // Istanbul
        assertEquals(KARACHI, method(24.8607, 67.0011))
        assertEquals(SINGAPORE, method(3.1390, 101.6869))       // Kuala Lumpur
        assertEquals(NORTH_AMERICA, method(40.7128, -74.0060))  // New York
        assertEquals(MUSLIM_WORLD_LEAGUE, method(51.5074, -0.1278)) // London
    }

    @Test fun `an explicit user choice is never overridden`() {
        assertEquals(KARACHI, RegionalPrayerMethod.resolve(KARACHI, 21.4225, 39.8262))
        assertEquals(UMM_AL_QURA, RegionalPrayerMethod.resolve(AUTO, 21.4225, 39.8262))
    }

    @Test fun `Aleppo matches the selected timetable and keeps manual overrides available`() {
        val city = CityProvider.cities.first { it.name == "حلب" }
        val location = PrayerLocation(city.lat, city.lng, city.name)
        assertEquals(UMM_AL_QURA, method(36.21, 37.14))
        assertEquals(EGYPTIAN, method(35.9306, 36.6339)) // Idlib
        fun times(settings: PrayerCalculationSettings) = AdhanPrayerCalculator().calculate(
            LocalDate.of(2026, 12, 20), location, settings, city.zoneId, 0L
        ).instants.map {
            Instant.ofEpochMilli(it.epochMillis).atZone(ZoneId.of(city.zoneId)).toLocalTime().toString()
        }
        val expected = listOf("06:03", "07:38", "12:29", "15:02", "17:20", "18:50")
        assertEquals(expected, times(PrayerCalculationSettings(method = AUTO)))
        assertEquals(expected, times(PrayerCalculationSettings(method = UMM_AL_QURA)))
        assertEquals(
            listOf("06:06", "07:38", "12:30", "15:41", "17:20", "18:47"),
            times(PrayerCalculationSettings(method = MUSLIM_WORLD_LEAGUE, madhhab = PrayerMadhhab.HANAFI))
        )
    }

    @Test fun `umm al-qura isha is 120 minutes after maghrib in ramadan and 90 otherwise`() {
        val makkah = PrayerLocation(21.4225, 39.8262, "مكة")
        val settings = PrayerCalculationSettings(method = PrayerCalculationMethod.UMM_AL_QURA)
        fun ishaGapMinutes(date: LocalDate): Long {
            val day = AdhanPrayerCalculator().calculate(date, makkah, settings, "Asia/Riyadh", 0L)
            val maghrib = day.instants.first { it.name == PrayerName.MAGHRIB }.epochMillis
            val isha = day.instants.first { it.name == PrayerName.ISHA }.epochMillis
            return (isha - maghrib) / 60_000
        }
        // 1 Ramadan 1447 AH ≈ 18 Feb 2026 (Umm al-Qura); mid-Ramadan is safely inside the month.
        val ramadan = LocalDate.of(2026, 3, 1)
        assertTrue(AdhanPrayerCalculator.isRamadan(ramadan))
        assertEquals(120L, ishaGapMinutes(ramadan))
        assertEquals(90L, ishaGapMinutes(LocalDate.of(2026, 6, 1)))
    }

    @Test fun `manual cities resolve to their own zone`() {
        assertEquals("Asia/Riyadh", CityProvider.zoneFor(21.4225, 39.8262))
        assertEquals("Europe/Istanbul", CityProvider.zoneFor(41.0082, 28.9784))
        assertNull(CityProvider.zoneFor(0.0, -30.0)) // mid-Atlantic: nothing nearby
        CityProvider.cities.forEach { ZoneId.of(it.zoneId) } // every zone id is valid
    }
}

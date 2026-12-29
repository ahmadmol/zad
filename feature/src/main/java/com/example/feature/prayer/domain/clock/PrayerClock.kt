package com.example.feature.prayer.domain.clock

import com.example.feature.prayer.domain.model.CityProvider
import com.example.feature.prayer.domain.location.CoordinateTimeZone
import com.example.feature.prayer.domain.model.PrayerLocationSource
import com.example.feature.prayer.domain.model.PrayerLocationState
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Thin wrapper so domain logic can inject a fixed clock in tests.
 */
class PrayerClock(private val clock: Clock? = null) {
    fun nowEpochMillis(): Long = (clock?.instant() ?: Instant.now()).toEpochMilli()

    fun zoneId(): ZoneId = clock?.zone ?: ZoneId.systemDefault()

    fun today(): LocalDate = today(zoneId())

    fun today(zone: ZoneId): LocalDate = Instant.ofEpochMilli(nowEpochMillis()).atZone(zone).toLocalDate()

    fun zoneFor(location: PrayerLocationState.Available): ZoneId {
        val fix = location.location
        val selectedZone = fix.timeZoneId ?: if (location.source == PrayerLocationSource.Manual) {
            CityProvider.zoneFor(fix.latitude, fix.longitude)
        } else null
        return selectedZone?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: CoordinateTimeZone.resolve(fix.latitude, fix.longitude)
            ?: zoneId()
    }

    fun withZone(zoneId: ZoneId): PrayerClock = PrayerClock((clock ?: Clock.systemUTC()).withZone(zoneId))
}

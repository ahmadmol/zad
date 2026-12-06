package com.example.feature.prayer.domain.clock

import com.example.feature.prayer.domain.model.CityProvider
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

    /**
     * Zone the prayer day is computed and shown in. A device fix is local by definition, so it keeps
     * the device zone; a city chosen by hand uses that city's own zone, so its timetable is the city's
     * local time ("not before, not after") even when the phone is set to another zone.
     */
    fun zoneFor(location: PrayerLocationState.Available): ZoneId {
        if (location.source != PrayerLocationSource.Manual) return zoneId()
        val cityZone = CityProvider.zoneFor(location.location.latitude, location.location.longitude)
        return cityZone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: zoneId()
    }

    fun withZone(zoneId: ZoneId): PrayerClock = PrayerClock((clock ?: Clock.systemUTC()).withZone(zoneId))
}

package com.example.feature.prayer.domain.calculator

import com.example.feature.prayer.domain.model.CityProvider
import com.example.feature.prayer.domain.model.PrayerCalculationMethod

/**
 * Suggests a calculation method based on the location. Regions follow the adhan library's documented
 * usage for each method (Arabian Peninsula → Umm al-Qura, Africa and the Levant → Egyptian, South
 * Asia → Karachi, North America → ISNA, South-East Asia → Singapore, Turkey → Diyanet).
 *
 * Boxes are approximate near borders; the user can always choose a method explicitly, and the
 * prayer screen shows which method is in use.
 */
object RegionalPrayerMethod {

    private data class Region(
        val latMin: Double, val latMax: Double,
        val lngMin: Double, val lngMax: Double,
        val method: PrayerCalculationMethod
    ) {
        fun contains(lat: Double, lng: Double) = lat in latMin..latMax && lng in lngMin..lngMax
    }

    /** Ordered: small national boxes first, so they win over the wider regions they sit in. */
    private val regions = listOf(
        Region(24.4, 26.2, 50.7, 51.7, PrayerCalculationMethod.QATAR),
        Region(28.5, 30.1, 46.5, 48.5, PrayerCalculationMethod.KUWAIT),
        Region(22.6, 26.1, 51.5, 56.4, PrayerCalculationMethod.DUBAI),            // UAE
        Region(29.0, 37.4, 38.8, 48.6, PrayerCalculationMethod.EGYPTIAN),         // Iraq
        Region(32.3, 36.8, 35.6, 42.4, PrayerCalculationMethod.EGYPTIAN),         // Syria
        Region(29.2, 34.7, 34.2, 39.3, PrayerCalculationMethod.EGYPTIAN),         // Jordan, Palestine, Lebanon
        Region(35.8, 42.2, 25.6, 44.9, PrayerCalculationMethod.TURKEY),
        Region(12.0, 32.2, 34.9, 60.0, PrayerCalculationMethod.UMM_AL_QURA),      // Arabian Peninsula
        Region(-35.0, 37.6, -18.0, 34.9, PrayerCalculationMethod.EGYPTIAN),       // Africa incl. Egypt and Sinai
        Region(-12.0, 12.0, 34.9, 52.0, PrayerCalculationMethod.EGYPTIAN),        // Horn of Africa
        Region(5.0, 37.5, 61.0, 92.7, PrayerCalculationMethod.KARACHI),           // Pakistan, India, Bangladesh, Afghanistan
        Region(-11.0, 7.5, 95.0, 141.0, PrayerCalculationMethod.SINGAPORE),       // Malaysia, Singapore, Indonesia, Brunei
        Region(15.0, 72.0, -170.0, -50.0, PrayerCalculationMethod.NORTH_AMERICA)
    )

    fun recommend(latitude: Double, longitude: Double): PrayerCalculationMethod {
        // The TimesPrayer Aleppo timetable uses Umm al-Qura, unlike our wider Levant preset.
        if (CityProvider.isNearAleppo(latitude, longitude)) return PrayerCalculationMethod.UMM_AL_QURA
        return regions.firstOrNull { it.contains(latitude, longitude) }?.method
            ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
    }

    /** [PrayerCalculationMethod.AUTO] becomes a concrete method for these coordinates. */
    fun resolve(method: PrayerCalculationMethod, latitude: Double, longitude: Double): PrayerCalculationMethod =
        if (method == PrayerCalculationMethod.AUTO) recommend(latitude, longitude) else method
}

package com.example.feature.prayer.domain.calculator

import com.example.feature.prayer.domain.model.NextPrayer
import com.example.feature.prayer.domain.model.PrayerDay

object NextPrayerSelector {
    /**
     * Selects the next upcoming prayer from [today] or, after Isha, the first prayer of [tomorrow].
     * Sunrise ends the Fajr window but has no adhan. It must not reset adhan progress.
     */
    fun select(
        today: PrayerDay,
        tomorrow: PrayerDay,
        nowEpochMillis: Long
    ): NextPrayer? {
        val prayers = (today.instants + tomorrow.instants).filter { it.name.isNotifiable }
        val chosen = prayers.filter { it.epochMillis > nowEpochMillis }.minByOrNull { it.epochMillis } ?: return null
        val previous = prayers.filter { it.epochMillis <= nowEpochMillis }.maxOfOrNull { it.epochMillis }

        return NextPrayer(
            name = chosen.name,
            epochMillis = chosen.epochMillis,
            remainingMillis = (chosen.epochMillis - nowEpochMillis).coerceAtLeast(0L),
            previousEpochMillis = previous
        )
    }

    fun progressFraction(next: NextPrayer, nowEpochMillis: Long): Float {
        val previous = next.previousEpochMillis ?: return 0f
        val total = next.epochMillis - previous
        if (total <= 0L) return 0f
        val elapsed = nowEpochMillis - previous
        return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

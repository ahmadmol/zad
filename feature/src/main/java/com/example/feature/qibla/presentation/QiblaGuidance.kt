package com.example.feature.qibla.presentation

import com.example.feature.core.util.arabic
import kotlin.math.abs
import kotlin.math.roundToInt

/** What to tell the person holding the phone. */
internal data class QiblaGuidance(val title: String, val hint: String)

/** Shortest turn from [bearing] to [qibla]: positive to the right, negative to the left, within ±180. */
internal fun qiblaTurn(bearing: Float, qibla: Float): Float = ((qibla - bearing) % 360f + 540f) % 360f - 180f

internal fun qiblaGuidance(turn: Float, aligned: Boolean, approximate: Boolean = false): QiblaGuidance {
    val degrees = abs(turn).roundToInt()
    return when {
        aligned -> QiblaGuidance("أنت باتجاه القبلة", "ثبّت الهاتف وابدأ صلاتك")
        approximate && degrees <= QIBLA_APPROXIMATE_DEGREES -> QiblaGuidance("القبلة أمامك تقريبًا", "عاير البوصلة لتأكيد الاتجاه")
        degrees <= QIBLA_ENTER_DEGREES -> QiblaGuidance("ثبّت الهاتف قليلًا", "نتأكد من ثبات الاتجاه")
        else -> QiblaGuidance(
            "استدر ${if (turn > 0) "يمينًا" else "يسارًا"} ${degrees.arabic()}°",
            when {
                degrees > 120 -> "القبلة خلفك تقريبًا"
                degrees > 45 -> "القبلة إلى جانبك"
                else -> "اقتربت، تابع ببطء"
            }
        )
    }
}

/** Alignment is confirmed inside the first angle and lost outside the second, so a small tremor does not flicker it. */
internal const val QIBLA_ENTER_DEGREES = 4f
internal const val QIBLA_EXIT_DEGREES = 7f

/** A weak reading can be several degrees off, so "ahead" covers a wider angle and is never called exact. */
internal const val QIBLA_APPROXIMATE_DEGREES = 10f

package com.example.feature.prayer.presentation

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.theme.IhsanTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Share of the path from the first prayer (0) to the last (1) covered at [at]. */
internal fun sunPathFraction(at: Long, first: Long, last: Long): Float =
    if (last <= first) 0f else ((at - first).toFloat() / (last - first)).coerceIn(0f, 1f)

/**
 * The day drawn as the sun's path, right to left: past prayers are filled, the marker is now,
 * a sun by day and a crescent by night. Decorative: the same facts are in the text above and the list below.
 */
@Composable
internal fun PrayerSunArc(
    points: List<Pair<String, Long>>,
    sunrise: Long?,
    now: Long,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val colors = IhsanTheme.colors
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelMedium.copy(color = colors.onBrand, fontSize = 12.sp)
    val first = points.first().second
    val last = points.last().second
    val sunset = points.getOrNull(points.size - 2)?.second ?: last
    val isDay = now >= (sunrise ?: first) && now < sunset

    // Room for the name above the highest prayer, so larger text never lands on the path.
    val headroom = with(LocalDensity.current) { measurer.measure(points.first().first, label).size.height.toDp() - 5.dp }
        .coerceAtLeast(0.dp)
    Canvas(modifier.padding(top = headroom).aspectRatio(328f / 128f).clearAndSetSemantics { }) {
        val u = size.width / 328f
        fun at(fraction: Float): Offset {
            val angle = fraction * PI
            return Offset((164 + 146 * cos(angle)).toFloat() * u, (108 - 86 * sin(angle)).toFloat() * u)
        }
        val box = Offset(18 * u, 22 * u)
        val oval = Size(292 * u, 172 * u)
        val current = sunPathFraction(now, first, last)
        drawArc(colors.onBrand.copy(alpha = .25f), 180f, 180f, false, box, oval, style = Stroke(3 * u))
        // Canvas angles run clockwise from the right end, so the elapsed part sweeps backwards from it.
        drawArc(colors.goldOnBrand, 0f, -180f * current, false, box, oval, style = Stroke(3 * u, cap = StrokeCap.Round))
        drawLine(colors.onBrand.copy(alpha = .18f), Offset(0f, 108 * u), Offset(size.width, 108 * u), 1.dp.toPx())

        points.forEach { (name, time) ->
            val fraction = sunPathFraction(time, first, last)
            val dot = at(fraction)
            drawCircle(if (time <= now) colors.goldOnBrand else colors.brand, 5 * u, dot)
            drawCircle(colors.goldOnBrand, 5 * u, dot, style = Stroke(2 * u))
            val text = measurer.measure(name, label)
            val high = dot.y < 55 * u
            // A name moves further aside while the sun passes its prayer.
            val sunNear = (at(current) - dot).getDistance() < 24 * u
            val gap = if (sunNear) 28 * u else 12 * u
            val x = when {
                high -> dot.x - text.size.width / 2f
                fraction > .5f -> dot.x + gap
                else -> dot.x - gap - text.size.width
            }
            val beside = dot.y - text.size.height / 2f - 2 * u
            // Names next to the horizon stand on the line instead of being crossed by it.
            val y = if (high) dot.y - (if (sunNear) 15 * u else 12 * u) - text.size.height else minOf(beside, 106 * u - text.size.height)
            drawText(text, topLeft = Offset(
                x.coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f)), y))
        }

        val sun = at(current)
        drawCircle(if (isDay) colors.goldOnBrand else colors.onBrand, 12 * u, sun)
        if (isDay) drawCircle(colors.brand, 12 * u, sun, style = Stroke(2 * u))
        else drawCircle(colors.brand, 10 * u, sun + Offset(-5 * u, -3 * u))
    }
}

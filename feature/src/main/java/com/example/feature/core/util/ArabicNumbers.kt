package com.example.feature.core.util

private const val ARABIC_INDIC = "٠١٢٣٤٥٦٧٨٩"

/** Shows digits the way the rest of the Arabic interface does: 45 → ٤٥. Other characters stay as they are. */
fun String.withArabicDigits(): String {
    if (none { it in '0'..'9' }) return this
    return map { if (it in '0'..'9') ARABIC_INDIC[it - '0'] else it }.joinToString("")
}

fun Number.arabic(): String = toString().withArabicDigits()

/**
 * Time left in words and whole minutes: "بعد ساعتين و٥ دقائق". Rounds up, so the text never says
 * zero before the moment arrives. Minutes are enough for planning and do not flicker every second.
 */
fun arabicTimeLeft(remainingMillis: Long): String {
    if (remainingMillis <= 0) return "الآن"
    val total = (remainingMillis + 59_999L) / 60_000L
    val hours = (total / 60).toInt()
    val minutes = (total % 60).toInt()
    val parts = listOfNotNull(
        hours.takeIf { it > 0 }?.let(::arabicHours),
        minutes.takeIf { it > 0 }?.let(::arabicMinutes)
    )
    return "بعد " + parts.joinToString(" و")
}

fun arabicHours(count: Int): String = when (count) {
    1 -> "ساعة"
    2 -> "ساعتين"
    in 3..10 -> "${count.arabic()} ساعات"
    else -> "${count.arabic()} ساعة"
}

fun arabicMinutes(count: Int): String = when (count) {
    1 -> "دقيقة"
    2 -> "دقيقتين"
    in 3..10 -> "${count.arabic()} دقائق"
    else -> "${count.arabic()} دقيقة"
}

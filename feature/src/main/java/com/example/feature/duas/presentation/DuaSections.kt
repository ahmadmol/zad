package com.example.feature.duas.presentation

/** Display taxonomy maps explicit existing categories; it never infers religious sources. */
object DuaSections {
    const val MORNING = "أذكار الصباح"
    const val EVENING = "أذكار المساء"
    const val AFTER_PRAYER = "أذكار بعد الصلاة"
    val titles = listOf(MORNING, EVENING, "أدعية من القرآن الكريم", "أدعية نبوية",
        "أدعية للأهل والأصدقاء", "أدعية في الشدائد", "أدعية متنوعة")
    private val categories = mapOf(
        MORNING to setOf("الصباح", "أدعية الصباح", MORNING),
        EVENING to setOf("المساء", "أدعية المساء", EVENING),
        AFTER_PRAYER to setOf("بعد الصلاة", AFTER_PRAYER),
        titles[2] to setOf("أدعية قرآنية", "أدعية من القرآن", "من القرآن الكريم"),
        titles[3] to setOf("من السنة النبوية", "أدعية من السنة", "أدعية نبوية"),
        titles[4] to setOf("الأهل والأصدقاء", "أدعية للأهل والأصدقاء"),
        titles[5] to setOf("الهم والحزن", "الشدائد", "أدعية في الشدائد"),
        titles[6] to setOf("السفر", "الرزق", "أدعية متنوعة")
    )
    fun canonical(section: String?): String? = when (section) {
        "أدعية الصباح" -> MORNING
        "أدعية المساء" -> EVENING
        else -> section
    }

    fun matches(section: String, category: String): Boolean = categories[canonical(section)]?.contains(category) ?: (section == category)
}

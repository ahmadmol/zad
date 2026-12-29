package com.example.feature.azkar.domain.model

enum class AzkarPeriod(val category: String) {
    MORNING("أذكار الصباح"),
    EVENING("أذكار المساء"),
    AFTER_PRAYER("أذكار بعد الصلاة"),
    SLEEP("أذكار النوم");

    companion object {
        fun from(value: String?) = entries.find { it.name == value }

        private const val DAY_START = 5 * 60 + 30
        private const val NIGHT_START = 20 * 60 + 30
        private const val DEFAULT_ASR = 15 * 60 + 30

        /** The azkar that fit this moment. [asrMinute] is today's Asr when prayer times are known. */
        fun current(minuteOfDay: Int, asrMinute: Int? = null): AzkarPeriod = when {
            minuteOfDay < DAY_START || minuteOfDay >= NIGHT_START -> SLEEP
            minuteOfDay < (asrMinute ?: DEFAULT_ASR) -> MORNING
            else -> EVENING
        }
    }
}

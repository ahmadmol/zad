package com.example.feature.azkar.domain.model

data class Zikr(
    val id: Long,
    val title: String,
    val text: String,
    val currentCount: Int,
    val targetCount: Int,
    val category: String,
    val isFavorite: Boolean,
    val source: String,
    val dailyProgress: Int = 0,
    val collectionId: String? = null
) {
    /**
     * Derived, never stored: the daily reset uses copy(currentCount = 0), and a constructor
     * default would keep yesterday's "completed" flag and lock the counter for the new day.
     */
    val isCompleted: Boolean
        get() = targetCount > 0 && currentCount >= targetCount
}

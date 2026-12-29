package com.example.feature.azkar.domain.usecase

import com.example.feature.azkar.domain.repository.AzkarRepository

/** Reverses counter taps: one at a time, or a whole reset at once. */
class DecrementCounterUseCase(
    private val repository: AzkarRepository
) {
    suspend operator fun invoke(zikrId: Long): Boolean = repository.decrementCounter(zikrId)

    /** Puts back the count a reset removed. */
    suspend fun restore(zikrId: Long, count: Int) {
        repository.updateZikrCount(zikrId, count.coerceAtLeast(0))
    }
}

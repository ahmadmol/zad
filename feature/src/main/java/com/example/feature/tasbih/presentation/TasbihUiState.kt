package com.example.feature.tasbih.presentation

import com.example.feature.azkar.domain.model.Zikr

@androidx.compose.runtime.Immutable
data class TasbihUiState(
    val tasbihList: List<Zikr> = emptyList(),
    val selectedTasbihIndex: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isVibrationEnabled: Boolean = true,
    val todayCount: Int = 0,
    val weekCount: Int = 0,
    val monthCount: Int = 0,
    val locationName: String = "حلب",
    val hijriDate: String = "",
    val goals: Map<Long, Int> = emptyMap()
) {
    val currentTasbih: Zikr? = tasbihList.getOrNull(selectedTasbihIndex)

    /** The stored count is the running total; rounds and the count shown both come from it. */
    val goal: Int = currentTasbih?.let { goals[it.id] ?: it.targetCount.takeIf { target -> target > 0 } } ?: DEFAULT_GOAL
    val total: Int = currentTasbih?.currentCount?.coerceAtLeast(0) ?: 0
    val count: Int = total % goal
    val rounds: Int = total / goal
    val goalOptions: List<Int> = (listOf(33, 99, 100) + goal).distinct().sorted()

    private companion object { const val DEFAULT_GOAL = 100 }
}

sealed interface TasbihAction {
    data object Retry : TasbihAction
    data class OnIncrement(val tasbihId: Long) : TasbihAction
    data class OnReset(val tasbihId: Long) : TasbihAction
    data class OnSelectTasbih(val index: Int) : TasbihAction
    data class OnUndo(val tasbihId: Long) : TasbihAction
    data class OnRestore(val tasbihId: Long, val total: Int) : TasbihAction
    data class OnSetGoal(val tasbihId: Long, val goal: Int) : TasbihAction
    data object OnErrorShown : TasbihAction
    data object OnToggleVibration : TasbihAction
}

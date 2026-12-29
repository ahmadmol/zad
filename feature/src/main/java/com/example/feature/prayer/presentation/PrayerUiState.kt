package com.example.feature.prayer.presentation

import com.example.feature.prayer.PrayerTime

@androidx.compose.runtime.Immutable
data class PrayerUiState(
    val prayerTimes: List<PrayerTime> = emptyList(),
    val nextPrayerName: String = "",
    val nextPrayerTime: String = "",
    val prayerDate: java.time.LocalDate? = null,
    val nextPrayerEpochMillis: Long? = null,
    val nextPrayerCountdown: String = "—",
    val locationName: String = "جاري تحديد الموقع...",
    val locationSourceLabel: String? = null,
    val currentDate: String = "",
    val hijriDate: String = "",
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val error: String? = null,
    val scheduleWarning: String? = null,
    val locationUnavailable: Boolean = false,
    val locationUnavailableMessage: String? = null,
    val calculationMethodName: String = "تلقائي حسب المنطقة",
    val madhhabName: String = "شافعي، مالكي، حنبلي",
    val showAleppoPreset: Boolean = false,
    val prePrayerReminderMinutes: Int = 10,
    val adhanEnabled: Boolean = true,
    val showSettingsBottomSheet: Boolean = false,
    val showCalendarBottomSheet: Boolean = false,
    val selectedPrayer: PrayerTime? = null,
    /** Days away from today in the day browser; [browsedTimes] holds that day's times when it is not 0. */
    val dayOffset: Int = 0,
    val browsedTimes: List<PrayerTime> = emptyList(),
    /** Prayers whose bell is off. */
    val silentPrayers: Set<com.example.feature.prayer.domain.model.PrayerName> = emptySet()
) {
    val shownTimes: List<PrayerTime> get() = if (dayOffset == 0) prayerTimes else browsedTimes
    val shownDate: java.time.LocalDate? get() = prayerDate?.plusDays(dayOffset.toLong())
}

sealed interface PrayerAction {
    data object OnRefresh : PrayerAction
    data object OnApplyAleppoPreset : PrayerAction
    data class OnSelectPrayer(val prayer: PrayerTime?) : PrayerAction
    data class OnToggleSettingsSheet(val show: Boolean) : PrayerAction
    data class OnToggleCalendarSheet(val show: Boolean) : PrayerAction
    data class OnUpdateCalculationMethod(val methodStr: String) : PrayerAction
    data class OnUpdateMadhhab(val madhhab: String) : PrayerAction
    data class OnUpdateLocationMode(val enabled: Boolean) : PrayerAction
    data class OnUpdateManualLocation(val city: String, val latitude: Double, val longitude: Double) : PrayerAction
    data class OnUpdateSound(val soundType: String) : PrayerAction
    data class OnUpdatePrePrayerMinutes(val minutes: Int) : PrayerAction
    data class OnUpdateIqamahMinutes(val minutes: Int) : PrayerAction
    data class OnShowDay(val offset: Int) : PrayerAction
    data class OnToggleBell(val prayer: com.example.feature.prayer.domain.model.PrayerName) : PrayerAction
    data class OnToggleAdhan(val enabled: Boolean) : PrayerAction
}


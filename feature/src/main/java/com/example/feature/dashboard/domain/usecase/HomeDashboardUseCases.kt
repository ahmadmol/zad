package com.example.feature.dashboard.domain.usecase

import com.example.feature.dashboard.domain.model.HomeDhikrPeriodProgress
import com.example.feature.asma.domain.usecase.GetAsmaUseCase
import com.example.feature.asma.domain.util.AsmaTodayResolver
import com.example.feature.azkar.domain.usecase.GetAzkarUseCase
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.core.util.HijriDateFormatter
import com.example.feature.dashboard.domain.model.HomeAsmaSummary
import com.example.feature.dashboard.domain.model.HomeCharitySummary
import com.example.feature.dashboard.domain.model.HomeDailyActivitySummary
import com.example.feature.dashboard.domain.model.HomeDhikrPreviewItem
import com.example.feature.dashboard.domain.model.HomeDhikrSummary
import com.example.feature.dashboard.domain.model.HomePrayerItem
import com.example.feature.dashboard.domain.model.HomePrayerSummary
import com.example.feature.dashboard.domain.model.HomeProfileSummary
import com.example.feature.dashboard.domain.model.HomeQuranSummary
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.dashboard.domain.repository.DailyActivityRepository
import com.example.feature.ehsan.domain.usecase.GetDonationsUseCase
import com.example.feature.prayer.domain.calculator.NextPrayerSelector
import com.example.feature.prayer.domain.calculator.PrayerActivityWindow
import com.example.feature.prayer.domain.facade.PrayerTimesFacade
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.quran.domain.repository.QuranRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.Locale

private const val DEFAULT_ASMA_NAME = "الرَّحْمَنُ"
private const val DEFAULT_ASMA_TRANSLIT = "Ar-Rahman"
private const val DEFAULT_ASMA_MEANING = "The Entirely Merciful"
private const val DEFAULT_ZIKR_TITLE = "الورد اليومي"
private const val TASBIH_CATEGORY = "تسبيح"

class ObserveHomeProfileSummaryUseCase(
    private val userPreferences: UserPreferences
) {
    operator fun invoke(): Flow<HomeSectionState<HomeProfileSummary>> =
        userPreferences.userName
            .map<String, HomeSectionState<HomeProfileSummary>> { name ->
                val trimmed = name.trim()
                val hasProfile = trimmed.isNotEmpty() && trimmed != "مستخدم إحسان"
                HomeSectionState.Content(
                    HomeProfileSummary(
                        displayName = if (trimmed.isEmpty()) "مستخدم إحسان" else trimmed,
                        hasLocalProfile = hasProfile
                    )
                )
            }
            .catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomePrayerSummaryUseCase(
    private val prayerFacade: PrayerTimesFacade
) {
    operator fun invoke(): Flow<HomeSectionState<HomePrayerSummary>> =
        combine(
            prayerFacade.nextPrayer,
            prayerFacade.prayerDay,
            prayerFacade.locationState
        ) { next, day, location ->
            // Show times in the prayer day's zone (the chosen city's local time), same as the Prayer screen.
            val zone = day?.timeZoneId?.let { runCatching { java.time.ZoneId.of(it) }.getOrNull() } ?: java.time.ZoneId.systemDefault()
            val now = System.currentTimeMillis()
            val prayers = day?.instants?.map { instant ->
                val isActive = instant.name.isNotifiable && PrayerActivityWindow.isActive(instant.epochMillis, now)
                HomePrayerItem(
                    nameAr = instant.name.arabic,
                    nameEn = instant.name.english,
                    timeLabel = com.example.feature.dashboard.presentation.ArabicClockFormatter
                        .format(Date(instant.epochMillis), zone = zone),
                    timestamp = instant.epochMillis,
                    isPast = now > instant.epochMillis && !isActive,
                    isActive = isActive
                )
            }.orEmpty()

            if (location is PrayerLocationState.Unavailable && prayers.isEmpty() && next == null) {
                return@combine HomeSectionState.Error(canRetry = true)
            }

            val remaining = next?.let { n ->
                val diff = n.remainingMillis + 999L
                val hours = diff / (1000 * 60 * 60)
                val minutes = (diff / (1000 * 60)) % 60
                val seconds = (diff / 1000) % 60
                String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
            }.orEmpty()

            val locationLabel = when (location) {
                is PrayerLocationState.Available -> {
                    when (location.source) {
                        com.example.feature.prayer.domain.model.PrayerLocationSource.Manual ->
                            "${location.location.displayName} (يدوي)"
                        com.example.feature.prayer.domain.model.PrayerLocationSource.Saved ->
                            "${location.location.displayName} (محفوظ)"
                        com.example.feature.prayer.domain.model.PrayerLocationSource.Device ->
                            location.location.displayName
                    }
                }
                is PrayerLocationState.Unavailable -> "الموقع غير متاح"
                PrayerLocationState.Loading -> "جاري تحديد الموقع..."
            }

            HomeSectionState.Content(
                HomePrayerSummary(
                    nextPrayerNameAr = next?.name?.arabic.orEmpty(),
                    remainingLabel = remaining,
                    progress = next?.let { NextPrayerSelector.progressFraction(it, now) } ?: 0f,
                    locationLabel = locationLabel,
                    prayers = prayers,
                    isLocationUnavailable = location is PrayerLocationState.Unavailable,
                    nextPrayerEpochMillis = next?.epochMillis,
                    prayerDate = day?.let { java.time.LocalDate.ofEpochDay(it.dateEpochDay) },
                    nextPrayerTimeLabel = next?.let { com.example.feature.dashboard.presentation.ArabicClockFormatter.format(Date(it.epochMillis), zone = zone) }.orEmpty()
                )
            )
        }.catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomeQuranSummaryUseCase(
    private val userPreferences: UserPreferences,
    private val quranRepository: QuranRepository
) {
    operator fun invoke(): Flow<HomeSectionState<HomeQuranSummary>> =
        userPreferences.lastReadPosition.map { position ->
            if (position == null) {
                HomeSectionState.Empty()
            } else {
                val (surahId, ayahNumber) = position
                val surah = quranRepository.getSurahById(surahId)
                HomeSectionState.Content(
                    HomeQuranSummary(
                        surahId = surahId,
                        surahName = surah?.name ?: "سورة $surahId",
                        ayahNumber = ayahNumber
                    )
                )
            }
        }.catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomeDailyActivitiesUseCase(
    private val repository: DailyActivityRepository
) {
    operator fun invoke(): Flow<HomeSectionState<HomeDailyActivitySummary>> =
        repository.observeToday()
            .map<HomeDailyActivitySummary, HomeSectionState<HomeDailyActivitySummary>> {
                if (it.items.isEmpty()) HomeSectionState.Empty()
                else HomeSectionState.Content(it)
            }
            .catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomeDhikrSummaryUseCase(
    private val getAzkarUseCase: GetAzkarUseCase
) {
    operator fun invoke(): Flow<HomeSectionState<HomeDhikrSummary>> =
        getAzkarUseCase()
            .map<List<com.example.feature.azkar.domain.model.Zikr>, HomeSectionState<HomeDhikrSummary>> { azkar ->
                if (azkar.isEmpty()) {
                    HomeSectionState.Empty()
                } else {
                    val dailyZikr = azkar.firstOrNull { it.category == "أذكار الصباح" } ?: azkar.first()
                    // Only daily azkar with a target count: free tasbih (target 0) would cap the
                    // average below 100%, and the tasbih category keeps its count across days.
                    val daily = azkar.filter { it.targetCount > 0 && it.category != TASBIH_CATEGORY }
                    val morning = daily.filter { it.category == "أذكار الصباح" }
                    val totalProgress = if (daily.isEmpty()) 0f else daily.map {
                        (it.currentCount.toFloat() / it.targetCount).coerceIn(0f, 1f)
                    }.average().toFloat()
                    HomeSectionState.Content(
                        HomeDhikrSummary(
                            title = dailyZikr.text.ifBlank { DEFAULT_ZIKR_TITLE },
                            progress = totalProgress,
                            morningProgress = if (morning.isEmpty()) 0f
                                else morning.count { it.isCompleted }.toFloat() / morning.size,
                            periods = daily.groupBy { it.category }.mapValues { (_, items) ->
                                HomeDhikrPeriodProgress(items.count { it.isCompleted }, items.size)
                            },
                            percentageLabel = "${(totalProgress * 100).toInt()}٪",
                            previewItems = azkar.take(5).map {
                                HomeDhikrPreviewItem(it.id, it.text, it.category)
                            }
                        )
                    )
                }
            }
            .catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomeAsmaSummaryUseCase(
    private val getAsmaUseCase: GetAsmaUseCase
) {
    operator fun invoke(): Flow<HomeSectionState<HomeAsmaSummary>> =
        getAsmaUseCase()
            .map<List<com.example.feature.asma.domain.model.AllahName>, HomeSectionState<HomeAsmaSummary>> { names ->
                val selected = AsmaTodayResolver.selectDailyName(names)
                if (selected == null) {
                    HomeSectionState.Content(
                        HomeAsmaSummary(DEFAULT_ASMA_NAME, DEFAULT_ASMA_TRANSLIT, DEFAULT_ASMA_MEANING)
                    )
                } else {
                    HomeSectionState.Content(
                        HomeAsmaSummary(
                            name = selected.name,
                            transliteration = selected.transliteration,
                            meaning = selected.meaning
                        )
                    )
                }
            }
            .catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class ObserveHomeCharitySummaryUseCase(
    private val getDonationsUseCase: GetDonationsUseCase
) {
    operator fun invoke(): Flow<HomeSectionState<HomeCharitySummary>> =
        getDonationsUseCase()
            .map<List<com.example.feature.ehsan.domain.model.Donation>, HomeSectionState<HomeCharitySummary>> { donations ->
                if (donations.isEmpty()) {
                    HomeSectionState.Empty()
                } else {
                    val userOffers = donations.count { it.type == "OFFER" && it.origin == "USER" }
                    val userRequests = donations.count { it.type == "REQUEST" && it.origin == "USER" }
                    val demoOffers = donations.count { it.type == "OFFER" && it.origin == "DEMO" }
                    val demoRequests = donations.count { it.type == "REQUEST" && it.origin == "DEMO" }
                    val totalOffers = donations.count { it.type == "OFFER" }
                    val totalRequests = donations.count { it.type == "REQUEST" }

                    HomeSectionState.Content(
                        HomeCharitySummary(
                            offersCount = totalOffers,
                            requestsCount = totalRequests,
                            userOffersCount = userOffers,
                            userRequestsCount = userRequests,
                            demoOffersCount = demoOffers,
                            demoRequestsCount = demoRequests
                        )
                    )
                }
            }
            .catch { emit(HomeSectionState.Error(canRetry = true)) }
}

class RefreshHomeDashboardUseCase(
    private val prayerFacade: PrayerTimesFacade,
    private val dailyActivityRepository: DailyActivityRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val resetResult = dailyActivityRepository.resetIfRequired()
        if (resetResult.isFailure) return resetResult
        return runCatching { prayerFacade.refreshLocation() }
    }
}

fun currentHijriDate(): String = HijriDateFormatter.nowFormatted()

package com.example.feature.dashboard

import com.example.feature.azkar.data.local.dao.AzkarDao
import com.example.feature.azkar.data.local.entity.ZikrEntity
import com.example.feature.core.preferences.DailyActivityIds
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.dashboard.data.DailyActivityRepositoryImpl
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.dashboard.domain.usecase.ObserveHomeAsmaSummaryUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomeCharitySummaryUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomeDailyActivitiesUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomeDhikrSummaryUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomePrayerSummaryUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomeProfileSummaryUseCase
import com.example.feature.dashboard.domain.usecase.ObserveHomeQuranSummaryUseCase
import com.example.feature.dashboard.domain.usecase.RefreshHomeDashboardUseCase
import com.example.feature.dashboard.presentation.HomeDashboardAction
import com.example.feature.dashboard.presentation.HomeDashboardViewModel
import com.example.feature.prayer.domain.facade.PrayerTimesFacade
import com.example.feature.prayer.domain.model.NextPrayer
import com.example.feature.prayer.domain.model.PrayerDay
import com.example.feature.prayer.domain.model.PrayerLocationState
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.domain.repository.PrayerLocationRepository
import com.example.feature.prayer.domain.usecase.UpdatePrayerSettingsUseCase
import com.example.feature.quran.domain.model.Surah
import com.example.feature.quran.domain.repository.QuranRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HomeRemediationBehavioralTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------------------
    // 1. Weekly Activity Honesty & No Auto-Completion of Past Days
    // -------------------------------------------------------------------------
    @Test
    fun `weekly activity honesty - past days without activity are never marked complete`() {
        val today = LocalDate.of(2026, 11, 4) // Wednesday
        val saturday = LocalDate.of(2026, 10, 31)
        val sunday = LocalDate.of(2026, 11, 1)
        val monday = LocalDate.of(2026, 11, 2)
        val tuesday = LocalDate.of(2026, 11, 3)
        val thursday = LocalDate.of(2026, 11, 5)

        // Case A: No historical data recorded. Today has 0 activities done.
        val emptyHistory = emptySet<String>()
        assertFalse("Saturday must not be active", isWeeklyDayActive(saturday, today, 0, emptyHistory))
        assertFalse("Sunday must not be active", isWeeklyDayActive(sunday, today, 0, emptyHistory))
        assertFalse("Monday must not be active", isWeeklyDayActive(monday, today, 0, emptyHistory))
        assertFalse("Tuesday must not be active", isWeeklyDayActive(tuesday, today, 0, emptyHistory))
        assertFalse("Today (Wednesday) must not be active when doneCount=0", isWeeklyDayActive(today, today, 0, emptyHistory))
        assertFalse("Thursday must not be active", isWeeklyDayActive(thursday, today, 0, emptyHistory))

        // Case B: Only Monday was recorded in historical completion data.
        val mondayRecordedHistory = setOf("2026-11-02")
        assertFalse("Saturday without record must remain false", isWeeklyDayActive(saturday, today, 0, mondayRecordedHistory))
        assertFalse("Sunday without record must remain false", isWeeklyDayActive(sunday, today, 0, mondayRecordedHistory))
        assertTrue("Monday with real record must be active", isWeeklyDayActive(monday, today, 0, mondayRecordedHistory))
        assertFalse("Tuesday passing without activity must NOT be active", isWeeklyDayActive(tuesday, today, 0, mondayRecordedHistory))

        // Case C: Today doneCount becomes > 0
        assertTrue("Today must become active once doneCount > 0", isWeeklyDayActive(today, today, 1, mondayRecordedHistory))
    }

    // -------------------------------------------------------------------------
    // 2. Daily Activity Recording & Recovery from AzkarDao
    // -------------------------------------------------------------------------
    @Test
    fun `daily activity recording - markComplete writes to preferences`() = runTest {
        val prefs = mockk<UserPreferences>(relaxed = true)
        val repository = DailyActivityRepositoryImpl(userPreferences = prefs)

        val result = repository.markComplete(DailyActivityIds.QURAN_READING)
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { prefs.markDailyActivityComplete(DailyActivityIds.QURAN_READING) }

        val invalidResult = repository.markComplete("non_existent_activity")
        assertTrue(invalidResult.isFailure)
    }

    @Test
    fun `daily activity recovery - recovers recorded tasbeeh taps for today`() = runTest {
        val clock = Clock.fixed(Instant.parse("2026-11-04T10:00:00Z"), ZoneId.of("UTC"))
        val prefs = mockk<UserPreferences>()
        val dao = mockk<AzkarDao>()

        every { prefs.dailyActivitySnapshot } returns flowOf("2026-11-04" to mapOf(DailyActivityIds.TASBEEH to 5))
        every { prefs.dailyCompletedDates } returns flowOf(setOf("2026-11-04"))
        every { dao.getAllAzkar() } returns flowOf(
            listOf(
                ZikrEntity(
                    id = 1,
                    text = "سبحان الله",
                    category = "تسبيح",
                    targetCount = 100,
                    currentCount = 50,
                    dailyProgress = 25,
                    lastUpdatedDate = "2026-11-04"
                )
            )
        )

        val repository = DailyActivityRepositoryImpl(prefs, clock, dao)
        val summary = repository.observeToday().first()

        assertEquals("2026-11-04", summary.dateKey)
        // Recovered must take max of snapshot (5) and recorded row dailyProgress (25) = 25
        val tasbeehItem = summary.items.single { it.id == DailyActivityIds.TASBEEH }
        assertEquals(25, tasbeehItem.currentCount)
        assertTrue("Completed dates must contain 2026-11-04", summary.completedDates.contains("2026-11-04"))
    }

    // -------------------------------------------------------------------------
    // 3. Quran Card 4 Distinct States (Loading, Empty, Content, Error)
    // -------------------------------------------------------------------------
    @Test
    fun `quran summary usecase emits Empty state when no last read position exists`() = runTest {
        val prefs = mockk<UserPreferences>()
        val quranRepo = mockk<QuranRepository>()

        every { prefs.lastReadPosition } returns flowOf(null)

        val useCase = ObserveHomeQuranSummaryUseCase(prefs, quranRepo)
        val state = useCase().first()

        assertTrue("Must be Empty when no position is stored", state is HomeSectionState.Empty)
    }

    @Test
    fun `quran summary usecase emits Content state with Surah details when position exists`() = runTest {
        val prefs = mockk<UserPreferences>()
        val quranRepo = mockk<QuranRepository>()

        every { prefs.lastReadPosition } returns flowOf(Pair(2, 255))
        coEvery { quranRepo.getSurahById(2) } returns Surah(
            id = 2,
            name = "البقرة",
            revelationType = "Medinan",
            totalVerses = 286,
            startPage = 2
        )

        val useCase = ObserveHomeQuranSummaryUseCase(prefs, quranRepo)
        val state = useCase().first()

        assertTrue("Must be Content state", state is HomeSectionState.Content)
        val content = (state as HomeSectionState.Content).value
        assertEquals(2, content.surahId)
        assertEquals(255, content.ayahNumber)
        assertEquals("البقرة", content.surahName)
    }

    @Test
    fun `quran summary usecase emits Error state when repository fails`() = runTest {
        val prefs = mockk<UserPreferences>()
        val quranRepo = mockk<QuranRepository>()

        every { prefs.lastReadPosition } returns flowOf(Pair(2, 10))
        coEvery { quranRepo.getSurahById(any()) } throws RuntimeException("DB unavailable")

        val useCase = ObserveHomeQuranSummaryUseCase(prefs, quranRepo)
        val state = useCase().first()

        assertTrue("Must emit Error state on exception", state is HomeSectionState.Error)
        assertTrue("Error must allow retry", (state as HomeSectionState.Error).canRetry)
    }

    // -------------------------------------------------------------------------
    // 4. Prayer Details Bottom Sheet Open & Dismiss Behavior
    // -------------------------------------------------------------------------
    @Test
    fun `home dashboard viewmodel toggles prayer details bottom sheet correctly`() = runTest {
        val profileUseCase = mockk<ObserveHomeProfileSummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val prayerUseCase = mockk<ObserveHomePrayerSummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val quranUseCase = mockk<ObserveHomeQuranSummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val dailyUseCase = mockk<ObserveHomeDailyActivitiesUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val dhikrUseCase = mockk<ObserveHomeDhikrSummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val asmaUseCase = mockk<ObserveHomeAsmaSummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val charityUseCase = mockk<ObserveHomeCharitySummaryUseCase> {
            every { this@mockk.invoke() } returns flowOf(HomeSectionState.Empty())
        }
        val refreshUseCase = mockk<RefreshHomeDashboardUseCase>(relaxed = true)
        val updatePrayerSettings = mockk<UpdatePrayerSettingsUseCase>(relaxed = true)
        val prayerLocationRepo = mockk<PrayerLocationRepository>(relaxed = true)

        val viewModel = HomeDashboardViewModel(
            observeHomeProfile = profileUseCase,
            observeHomePrayer = prayerUseCase,
            observeHomeQuran = quranUseCase,
            observeDailyActivities = dailyUseCase,
            observeHomeDhikr = dhikrUseCase,
            observeHomeAsma = asmaUseCase,
            observeHomeCharity = charityUseCase,
            refreshHome = refreshUseCase,
            updatePrayerSettings = updatePrayerSettings,
            prayerLocationRepository = prayerLocationRepo
        )

        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testScheduler.runCurrent()

        // Initially no prayer details sheet is open
        assertNull(viewModel.uiState.value.selectedPrayerIndex)

        // Action: Tap prayer at index 2 (Asr)
        viewModel.onAction(HomeDashboardAction.OnPrayerClick(2))
        testScheduler.runCurrent()
        assertEquals(2, viewModel.uiState.value.selectedPrayerIndex)
        assertNotNull(viewModel.uiState.value.selectedPrayerIndex)

        // Action: Dismiss sheet
        viewModel.onAction(HomeDashboardAction.OnDismissPrayerDetails)
        testScheduler.runCurrent()
        assertNull(viewModel.uiState.value.selectedPrayerIndex)

        // Action: Open and dismiss settings
        viewModel.onAction(HomeDashboardAction.OnShowPrayerSettings)
        testScheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isPrayerSettingsVisible)

        viewModel.onAction(HomeDashboardAction.OnDismissPrayerSettings)
        testScheduler.runCurrent()
        assertFalse(viewModel.uiState.value.isPrayerSettingsVisible)

        // Action: Open and dismiss city selection
        viewModel.onAction(HomeDashboardAction.OnShowCitySelection)
        testScheduler.runCurrent()
        assertTrue(viewModel.uiState.value.isCitySelectionVisible)

        viewModel.onAction(HomeDashboardAction.OnDismissCitySelection)
        testScheduler.runCurrent()
        assertFalse(viewModel.uiState.value.isCitySelectionVisible)
    }

    // -------------------------------------------------------------------------
    // 5. Prayer Countdown Ticking and Prayer Transition
    // -------------------------------------------------------------------------
    @Test
    fun `prayer countdown ticker updates seconds and transitions to next prayer`() = runTest {
        val nextPrayerFlow = MutableStateFlow<NextPrayer?>(null)
        val prayerDayFlow = MutableStateFlow<PrayerDay?>(null)
        val locationFlow = MutableStateFlow<PrayerLocationState>(
            PrayerLocationState.Available(
                location = com.example.feature.prayer.domain.model.PrayerLocation(
                    latitude = 24.4672,
                    longitude = 39.6111,
                    displayName = "المدينة المنورة"
                ),
                source = com.example.feature.prayer.domain.model.PrayerLocationSource.Saved
            )
        )

        val facade = mockk<PrayerTimesFacade>()
        every { facade.nextPrayer } returns nextPrayerFlow
        every { facade.prayerDay } returns prayerDayFlow
        every { facade.locationState } returns locationFlow

        val useCase = ObserveHomePrayerSummaryUseCase(facade)

        // Step 1: 45 seconds remaining for Dhuhr
        nextPrayerFlow.value = NextPrayer(
            name = PrayerName.DHUHR,
            epochMillis = 1770000045000L,
            remainingMillis = 45_000L,
            previousEpochMillis = 1770000000000L
        )

        val emission1 = useCase().first()
        assertTrue(emission1 is HomeSectionState.Content)
        val content1 = (emission1 as HomeSectionState.Content).value
        assertEquals("الظهر", content1.nextPrayerNameAr)
        assertEquals("00:00:45", content1.remainingLabel)

        // Step 2: 1 second ticks -> 44 seconds remaining
        nextPrayerFlow.value = NextPrayer(
            name = PrayerName.DHUHR,
            epochMillis = 1770000045000L,
            remainingMillis = 44_000L,
            previousEpochMillis = 1770000000000L
        )
        val emission2 = useCase().first()
        val content2 = (emission2 as HomeSectionState.Content).value
        assertEquals("00:00:44", content2.remainingLabel)

        // Step 3: Dhuhr passes, next prayer transitions to Asr (1 hour 15 min remaining)
        nextPrayerFlow.value = NextPrayer(
            name = PrayerName.ASR,
            epochMillis = 1770004500000L,
            remainingMillis = 4500_000L,
            previousEpochMillis = 1770000045000L
        )
        val emission3 = useCase().first()
        val content3 = (emission3 as HomeSectionState.Content).value
        assertEquals("العصر", content3.nextPrayerNameAr)
        assertEquals("01:15:00", content3.remainingLabel)
    }
}

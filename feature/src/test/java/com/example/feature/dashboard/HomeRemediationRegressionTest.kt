package com.example.feature.dashboard

import com.example.feature.dashboard.domain.model.HomeCharitySummary
import com.example.feature.dashboard.domain.model.HomePrayerItem
import com.example.feature.dashboard.domain.model.HomePrayerSummary
import com.example.feature.dashboard.domain.model.HomeQuranSummary
import com.example.feature.dashboard.domain.model.HomeSectionState
import com.example.feature.dashboard.presentation.HomeDashboardAction
import com.example.feature.dashboard.presentation.HomeDashboardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Structural Architecture & Source Integrity Guards for IHSAN Home and Child Screens (H1–H13).
 *
 * NOTE: These tests serve as structural guards (verifying absence of hardcoded fake defaults,
 * verifying presence of handlers, and verifying code contracts).
 * For actual runtime behavioral tests (state transitions, flow emissions, repository interactions),
 * see [HomeRemediationBehavioralTest].
 */
class HomeRemediationRegressionTest {

    private val repoRoot = File(".").canonicalFile.let { dir ->
        generateSequence(dir) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").exists() }
            ?: dir
    }

    @Test
    fun `H1 and H2 and H3 - home hero and use cases do not use hardcoded fake values`() {
        val heroFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/presentation/components/HomeContextualHero.kt")
        val heroCode = heroFile.readText()

        // H1: Hardcoded "01:04:07" must not be a fallback in hero
        assertFalse("Hero must not use hardcoded 01:04:07 fallback", heroCode.contains("\"01:04:07\""))
        assertTrue("Hero must verify hasValidCountdown", heroCode.contains("hasValidCountdown"))

        // H2: Hardcoded "23 جمادى الأولى 1448" must not be default in hero
        assertFalse("Hero must not use hardcoded 23 جمادى الأولى 1448", heroCode.contains("\"23 جمادى الأولى 1448\""))

        // H3: Hardcoded "حلب" must not be default in hero
        assertFalse("Hero must not use hardcoded حلب fallback", heroCode.contains("\"حلب\""))
    }

    @Test
    fun `H5 - quran continue card handles 4 distinct states properly`() {
        val quranCardFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/presentation/components/HomeQuranContinueCard.kt")
        val quranCardCode = quranCardFile.readText()

        assertTrue("Must handle HomeSectionState.Loading", quranCardCode.contains("HomeSectionState.Loading"))
        assertTrue("Must handle HomeSectionState.Error", quranCardCode.contains("HomeSectionState.Error"))
        assertTrue("Must handle HomeSectionState.Empty", quranCardCode.contains("HomeSectionState.Empty"))
        assertTrue("Must handle HomeSectionState.Content", quranCardCode.contains("HomeSectionState.Content"))
        assertTrue("Must support retry on error", quranCardCode.contains("onRetry"))
        assertTrue("Must have start reading action for empty", quranCardCode.contains("onStartQuranClick"))
    }

    @Test
    fun `H6 - prayer details action is wired and reachable from home`() {
        val screenFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/HomeDashboardScreen.kt")
        val screenCode = screenFile.readText()

        assertTrue("HomeDashboardScreen must trigger OnPrayerClick", screenCode.contains("HomeDashboardAction.OnPrayerClick"))
        assertTrue("HomeDashboardScreen must show PrayerDetailsBottomSheet", screenCode.contains("PrayerDetailsBottomSheet"))
    }

    @Test
    fun `H7 and H11 - community card differentiates user listings from demo examples`() {
        val summary = HomeCharitySummary(
            offersCount = 3,
            requestsCount = 2,
            userOffersCount = 0,
            userRequestsCount = 0,
            demoOffersCount = 3,
            demoRequestsCount = 2
        )

        assertEquals(3, summary.offersCount)
        assertEquals(2, summary.requestsCount)
        assertEquals(0, summary.userOffersCount)
        assertEquals(0, summary.userRequestsCount)
        assertEquals(3, summary.demoOffersCount)
        assertEquals(2, summary.demoRequestsCount)

        val cardFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/presentation/components/HomeEhsanCommunityCard.kt")
        val cardCode = cardFile.readText()

        assertTrue("Community card must have demo flag check", cardCode.contains("isDemoOnly"))
        assertTrue("Community card must show local demo badge", cardCode.contains("أمثلة محلية"))
    }

    @Test
    fun `H8 - tasbih top bar back and bottom bar home actions are separated`() {
        val tasbihFile = File(repoRoot, "feature/src/main/java/com/example/feature/tasbih/presentation/TasbihScreen.kt")
        val tasbihCode = tasbihFile.readText()

        assertTrue("Must accept onNavigateBack", tasbihCode.contains("onNavigateBack: () -> Unit"))
        assertTrue("Must accept onNavigateHome", tasbihCode.contains("onNavigateHome: () -> Unit"))
        assertTrue("Top header must use onNavigateBack", tasbihCode.contains("onNavigateBack = onNavigateBack"))
        assertTrue("Home action must use onNavigateHome", tasbihCode.contains("IhsanSecondaryButton(onNavigateHome"))
    }

    @Test
    fun `H9 - home dashboard viewmodel does not run 1-second interval clock`() {
        val vmFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/presentation/HomeDashboardViewModel.kt")
        val vmCode = vmFile.readText()

        assertFalse("ViewModel clock must not delay 1000ms", vmCode.contains("delay(1000)"))
    }

    @Test
    fun `H10 - daily journey card accepts prayer count parameter`() {
        val journeyFile = File(repoRoot, "feature/src/main/java/com/example/feature/dashboard/presentation/components/HomeDailyJourneyCard.kt")
        val journeyCode = journeyFile.readText()

        assertTrue("HomeDailyJourneyCard must accept prayerCurrent", journeyCode.contains("prayerCurrent: Int? = null"))
        assertTrue("HomeDailyJourneyCard must accept prayerTarget", journeyCode.contains("prayerTarget: Int? = null"))
    }

    @Test
    fun `H12 - nabi al-ihsan episode details navigation preserves episodes list back stack`() {
        val navHostFile = File(repoRoot, "app/src/main/java/com/example/mol/navigation/AppNavHost.kt")
        val navHostCode = navHostFile.readText()

        assertTrue(
            "NabiIhsanEpisodeDetails onOpenEpisode must popUpTo itself inclusively to preserve list",
            navHostCode.contains("popUpTo(Screen.NabiIhsanEpisodeDetails.route)") &&
                navHostCode.contains("inclusive = true")
        )
    }

    @Test
    fun `H13 - support screen clearly indicates local draft copying without fake network submission`() {
        val supportFile = File(repoRoot, "feature/src/main/java/com/example/feature/support/SupportScreen.kt")
        val supportCode = supportFile.readText()

        assertTrue("Must mention local clipboard copying", supportCode.contains("نسخ الرسالة"))
        assertTrue("Must inform user that no automated ticket is sent", supportCode.contains("لم يُرسل بلاغ تلقائي"))
    }

    @Test
    fun `UI state projection properly maps all prayer and charity counters`() {
        val state = HomeDashboardUiState(
            hijriDate = "14 رمضان 1447 هـ",
            prayer = HomeSectionState.Content(
                HomePrayerSummary(
                    nextPrayerNameAr = "العصر",
                    remainingLabel = "00:45:10",
                    progress = 0.5f,
                    locationLabel = "المدينة المنورة",
                    prayers = listOf(
                        HomePrayerItem("الفجر", "Fajr", "05:00 ص", 1769970000000L, isPast = true, isActive = false),
                        HomePrayerItem("العصر", "Asr", "03:15 م", 1770000000000L, isPast = false, isActive = true)
                    ),
                    isLocationUnavailable = false,
                    nextPrayerTimeLabel = "03:15 م",
                    nextPrayerEpochMillis = 1770000000000L
                )
            ),
            charity = HomeSectionState.Content(
                HomeCharitySummary(
                    offersCount = 5,
                    requestsCount = 2,
                    userOffersCount = 2,
                    userRequestsCount = 1,
                    demoOffersCount = 3,
                    demoRequestsCount = 1
                )
            ),
            quran = HomeSectionState.Content(
                HomeQuranSummary(surahId = 2, surahName = "البقرة", ayahNumber = 255)
            )
        )

        val data = state.data
        assertEquals("المدينة المنورة", data.location)
        assertEquals("العصر", data.nextPrayerName)
        assertEquals("00:45:10", data.nextPrayerTimeLeft)
        assertEquals(2, data.allPrayers.size)
        assertEquals("البقرة", data.lastReadSurahName)
        assertEquals(255, data.lastReadAyahNumber)
        assertEquals(5, data.communityOffersCount)
        assertEquals(2, data.communityRequestsCount)
        assertEquals(2, data.userOffersCount)
        assertEquals(1, data.userRequestsCount)
        assertEquals(3, data.demoOffersCount)
        assertEquals(1, data.demoRequestsCount)
    }
}

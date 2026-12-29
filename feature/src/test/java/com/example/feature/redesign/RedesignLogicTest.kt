package com.example.feature.redesign

import com.example.feature.azkar.domain.model.AzkarPeriod
import com.example.feature.azkar.domain.model.Zikr
import com.example.feature.azkar.nextOpenZikr
import com.example.feature.azkar.zikrTextSize
import com.example.feature.core.util.arabic
import com.example.feature.core.util.arabicTimeLeft
import com.example.feature.prayer.presentation.sunPathFraction
import com.example.feature.qibla.presentation.qiblaGuidance
import com.example.feature.qibla.presentation.qiblaTurn
import com.example.feature.quran.domain.model.Surah
import com.example.feature.quran.presentation.pageNumberFor
import com.example.feature.quran.presentation.quranShortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Small rules behind the redesigned screens. */
class RedesignLogicTest {
    private fun minutes(count: Int) = count * 60_000L

    @Test fun `numbers and time left read as Arabic`() {
        assertEquals("٦٠٤", 604.arabic())
        assertEquals("الآن", arabicTimeLeft(0))
        assertEquals("بعد دقيقة", arabicTimeLeft(1))
        assertEquals("بعد ساعتين و٥ دقائق", arabicTimeLeft(minutes(125)))
        assertEquals("بعد ١١ ساعة", arabicTimeLeft(minutes(660)))
    }

    @Test fun `the azkar period follows the clock and the real Asr time`() {
        assertEquals(AzkarPeriod.SLEEP, AzkarPeriod.current(5 * 60))
        assertEquals(AzkarPeriod.MORNING, AzkarPeriod.current(9 * 60))
        assertEquals(AzkarPeriod.MORNING, AzkarPeriod.current(16 * 60, asrMinute = 17 * 60))
        assertEquals(AzkarPeriod.EVENING, AzkarPeriod.current(16 * 60))
        assertEquals(AzkarPeriod.SLEEP, AzkarPeriod.current(21 * 60))
    }

    @Test fun `the sun stays on its path`() {
        assertEquals(.5f, sunPathFraction(150, 100, 200), .001f)
        assertEquals(0f, sunPathFraction(50, 100, 200), 0f)
        assertEquals(1f, sunPathFraction(500, 100, 200), 0f)
        assertEquals(0f, sunPathFraction(5, 10, 10), 0f)
    }

    @Test fun `quran search opens a page a surah or an ayah`() {
        val surahs = listOf(Surah(1, "الفاتحة", "Meccan", 7, 1), Surah(2, "البقرة", "Medinan", 286, 2), Surah(18, "الكهف", "Meccan", 110, 293))
        assertEquals(255, quranShortcuts("٢٥٥", surahs).page)
        assertEquals(listOf(18), quranShortcuts("سورة الكهف", surahs).surahs.map { it.id })
        assertEquals(2 to 255, quranShortcuts("البقرة ٢٥٥", surahs).ayah?.let { it.first.id to it.second })
        assertEquals(2 to 255, quranShortcuts("2:255", surahs).ayah?.let { it.first.id to it.second })
        assertNull("no such ayah", quranShortcuts("الفاتحة 9", surahs).ayah)
        assertNull("no such page", quranShortcuts("605", surahs).page)
        assertTrue(quranShortcuts("  ", surahs).isEmpty)
    }

    @Test fun `an ayah belongs to the last page that starts before it`() {
        val anchors = listOf(1 to 1, 2 to 1, 2 to 6)
        assertEquals(1, anchors.pageNumberFor(1, 7))
        assertEquals(2, anchors.pageNumberFor(2, 5))
        assertEquals(3, anchors.pageNumberFor(2, 6))
    }

    @Test fun `the reader moves to the next unfinished zikr and wraps around`() {
        fun zikr(id: Long, done: Int) = Zikr(id, "", "ذكر", done, 3, "أذكار الصباح", false, "", 0)
        val list = listOf(zikr(1, 0), zikr(2, 3), zikr(3, 1))
        assertEquals(0, nextOpenZikr(list))
        assertEquals(2, nextOpenZikr(list, from = 0))
        assertEquals(0, nextOpenZikr(list, from = 2))
        assertNull(nextOpenZikr(list.map { it.copy(currentCount = 3) }))
        assertTrue(zikrTextSize("قصير", 24f) > zikrTextSize("ط".repeat(400), 24f))
        assertEquals(zikrTextSize("قصير", 24f) * 1.5f, zikrTextSize("قصير", 36f), .01f)
    }

    @Test fun `qibla gives the shortest turn and says which way`() {
        assertEquals(20f, qiblaTurn(350f, 10f), .01f)
        assertEquals(-20f, qiblaTurn(10f, 350f), .01f)
        assertEquals("استدر يمينًا ٢٠°", qiblaGuidance(20f, false).title)
        assertEquals("استدر يسارًا ٩٠°", qiblaGuidance(-90f, false).title)
        assertEquals("أنت باتجاه القبلة", qiblaGuidance(1f, true).title)
        assertTrue("inside the angle but not yet steady", "ثبّت" in qiblaGuidance(1f, false).title)
    }
}

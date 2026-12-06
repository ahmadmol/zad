package com.example.feature.quran.domain.model

import com.example.feature.core.search.ArabicSearch
import org.junit.Assert.*
import org.junit.Test

class QuranSearchTest {
    @Test fun ordinarySpellingFindsDaggerAlifWithoutChangingQuranText() {
        val source = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ"
        assertTrue(QuranSearch.expandedVerseKey(source).contains("العالمين"))
        assertTrue(QuranSearch.expandedVerseKey("مَٰلِكِ يَوْمِ ٱلدِّينِ").contains("مالك"))
        assertEquals("داود", ArabicSearch.key("دَاوُۥدَ"))
    }
    @Test fun imlaiSpellingFindsUthmaniWawDaggerAlifWords() {
        val verse = "وَأَقِيمُوا۟ ٱلصَّلَوٰةَ وَءَاتُوا۟ ٱلزَّكَوٰةَ"
        val expanded = QuranSearch.expandedVerseKey(verse)
        assertTrue(expanded.contains(ArabicSearch.key("الصلاة")))
        assertTrue(expanded.contains(ArabicSearch.key("الزكاة")))
        // Ta marbuta and ha are folded on both sides, so a common typing variant still matches.
        assertTrue(expanded.contains(ArabicSearch.key("الصلاه")))
        assertTrue(QuranSearch.expandedVerseKey("ٱلْحَيَوٰةُ ٱلدُّنْيَا").contains(ArabicSearch.key("الحياة الدنيا")))
    }
    @Test fun chapterIntentFindsVocalizedNames() {
        assertTrue(QuranSearch.matchesSurah("الكَهْف", "سورة الكهف"))
        assertTrue(QuranSearch.matchesSurah("الفاتحة", "الفَاتِحَة"))
        assertTrue(QuranSearch.matchesSurah("الكهف", "سوره الكهف"))
        assertFalse(QuranSearch.matchesSurah("البقرة", "سورة الكهف"))
        assertFalse(QuranSearch.matchesSurah("الكهف", "سورة"))
        assertFalse(QuranSearch.matchesSurah("الكهف", "دعاء السفر"))
    }
    @Test fun emptyNormalizedQueriesNeverMatchWholeCorpus() {
        assertFalse(ArabicSearch.matches("نص المصدر", "َُِ"))
        assertTrue(ArabicSearch.matches("نص المصدر", "   "))
    }
}

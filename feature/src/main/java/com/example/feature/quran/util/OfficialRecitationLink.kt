package com.example.feature.quran.util

/** Public Quran.com pages for the exact verse, opened in the browser or the Quran.com app. */
object OfficialRecitationLink {
    const val OWNER_APPROVAL =
        "التلاوة داخل التطبيق مفعّلة بموافقة مالك المشروع؛ يلزم التحقق من حقوق كل قارئ قبل النشر العام."

    fun quranComVerse(surahId: Int, ayahNumber: Int): String? {
        if (surahId !in 1..114 || ayahNumber !in 1..286) return null
        return "https://quran.com/$surahId/$ayahNumber"
    }

    /** Tafsir al-Muyassar for the verse; used when no verified tafsir edition is bundled. */
    fun quranComTafsir(surahId: Int, ayahNumber: Int): String? {
        if (surahId !in 1..114 || ayahNumber !in 1..286) return null
        return "https://quran.com/$surahId:$ayahNumber/tafsirs/ar-tafsir-muyassar"
    }
}

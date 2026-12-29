package com.example.feature.quran.presentation

import com.example.feature.core.search.ArabicSearch
import com.example.feature.quran.domain.model.Surah

/** Places the search box can open directly, before any ayah text is searched. */
internal data class QuranShortcuts(
    val page: Int? = null,
    val surahs: List<Surah> = emptyList(),
    val ayah: Pair<Surah, Int>? = null
) {
    val isEmpty: Boolean get() = page == null && surahs.isEmpty() && ayah == null
}

private val surahAndAyah = Regex("""^(.+?)[\s:،,]+(\d{1,3})$""")
private val fillerWords = Regex("""(^| )(سوره|ايه|الايه|آيه|الآيه)(?= |$)""")

/** "٢٥٥" → page and surah by number, "الكهف" → surah, "البقرة ٢٥٥" or "2:255" → that ayah. */
internal fun quranShortcuts(query: String, surahs: List<Surah>): QuranShortcuts {
    val key = ArabicSearch.key(query).replace(fillerWords, " ").trim().replace(Regex("\\s+"), " ")
    if (key.isEmpty()) return QuranShortcuts()
    key.toIntOrNull()?.let { number ->
        return QuranShortcuts(page = number.takeIf { it in 1..604 }, surahs = surahs.filter { it.id == number })
    }
    surahAndAyah.matchEntire(key)?.let { match ->
        val (name, number) = match.destructured
        val ayah = number.toInt()
        val named = surahs.filter { it.id == name.toIntOrNull() || ArabicSearch.key(it.name) == name }
            .ifEmpty { surahs.filter { ArabicSearch.key(it.name).startsWith(name) } }
        named.firstOrNull { ayah in 1..it.totalVerses }?.let { return QuranShortcuts(surahs = named, ayah = it to ayah) }
    }
    return QuranShortcuts(surahs = surahs.filter { ArabicSearch.key(it.name).contains(key) })
}

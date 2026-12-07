package com.example.feature.hadith.data.repository

import android.content.Context
import com.example.feature.hadith.data.local.dao.HadithDao
import com.example.feature.hadith.data.local.entity.HadithEntity
import com.example.feature.hadith.domain.model.Hadith
import com.example.feature.hadith.domain.repository.HadithRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Publisher's Arabic v1.7.0, downloaded 2026-10-14. No generated religious text. */
class HadithRepositoryImpl(private val dao: HadithDao, private val context: Context) : HadithRepository {
    private val lock = Mutex()
    private var populated = false
    private val edition by lazy { LenientJson.decodeFromString<Corpus>(
        context.assets.open("hadeethenc_ar_v1.7.0.json").bufferedReader().use { it.readText() }) }
    private fun corpus() = edition

    override fun getAllHadiths(): Flow<List<Hadith>> = dao.getAllHadiths().map { rows ->
        // Licensed-edition rows are exactly the ids at or above OFFSET (legacy excerpts sit below it), so the
        // 11 MB source file no longer has to be parsed just to filter what is shown.
        withContext(Dispatchers.Default) { rows.filter { it.id >= OFFSET }.map { it.toDomain() } }
    }
    override fun getHadithsByCategory(category: String) = getAllHadiths().map { rows -> rows.filter { it.category == category } }
    override fun getRandomHadith() = getAllHadiths().map { it.randomOrNull() }
    override suspend fun toggleFavorite(hadithId: Long) = lock.withLock {
        dao.toggleFavorite(hadithId)
    }
    override suspend fun initialPopulation() = lock.withLock {
        if (populated) return@withLock
        withContext(Dispatchers.IO) {
            val existing = dao.getAllHadiths().first().associateBy { it.id }
            // Already imported on an earlier launch: skip re-parsing and re-writing 3,582 rows.
            if (existing.keys.count { it >= OFFSET } == EDITION_SIZE) { populated = true; return@withContext }
            val legacyFavorites = mapOf(
                "إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى" to 4560L,
                "خيركم من تعلم القرآن وعلمه" to 5913L,
                "لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه" to 4717L,
                "من كان يؤمن بالله واليوم الآخر فليقل خيراً أو ليصمت" to 5437L,
                "الدين النصيحة" to 4309L
            ).filterKeys { text -> existing.values.any { it.text == text && it.isFavorite } }.values.toSet()
            val rows = corpus().records.map { r ->
                val id = OFFSET + r.id.toLong()
                HadithEntity(id=id, text=r.hadith_text, narrator="مذكور في النص الأصلي",
                    source="HadeethEnc.com — v1.7.0\n${r.takhrij}\nالحكم كما في المصدر: ${r.grade}\n${r.link}",
                    category="موسوعة الأحاديث", isFavorite=existing[id]?.isFavorite ?: (r.id.toLong() in legacyFavorites),
                    explanation="${r.title}\n\n${r.explanation}\n\nمعاني الكلمات\n${r.word_meanings}\n\nالفوائد\n${r.benefits}\n\n${corpus().publisher_notice}")
            }
            require(rows.size == EDITION_SIZE && rows.map { it.id }.toSet().size == rows.size)
            dao.insertHadiths(rows)
            // Legacy excerpts remain stored for safe rollback; only the licensed edition is displayed.
            populated = true
        }
    }
    @Serializable private data class Corpus(val publisher_notice: String, val records: List<Record>)
    @Serializable private data class Record(val id: String, val title: String, val hadith_text: String,
        val explanation: String, val word_meanings: String, val benefits: String, val grade: String,
        val takhrij: String, val link: String)
    companion object {
        const val OFFSET = 100_000_000L
        const val EDITION_SIZE = 3582
    }
}

/** One shared configuration: kotlinx.serialization caches per-instance, so never rebuild it per call. */
private val LenientJson = Json { ignoreUnknownKeys = true }

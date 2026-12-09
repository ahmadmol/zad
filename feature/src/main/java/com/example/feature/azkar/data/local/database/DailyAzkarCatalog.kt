package com.example.feature.azkar.data.local.database

import android.content.Context
import com.example.feature.azkar.data.local.entity.ZikrEntity
import com.example.feature.azkar.data.local.entity.toDomain
import com.example.feature.azkar.domain.model.Zikr
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private fun ZikrEntity.contentKey() = Triple(category, title, text)

class DailyAzkarCatalog private constructor(private val entries: List<Entry>) {
    private data class Entry(
        val key: String,
        val seed: ZikrEntity,
        val displayTitle: String,
        val displayText: String
    )

    val seedRows: List<ZikrEntity> = entries.map { it.seed }
    private val byContent = entries.associateBy { it.seed.contentKey() }
    private val order = entries.mapIndexed { index, entry -> entry.key to index }.toMap()

    fun applyTo(rows: List<ZikrEntity>): List<Zikr> = rows.map { row ->
        val zikr = row.toDomain()
        val entry = byContent[row.contentKey()] ?: return@map zikr
        zikr.copy(title = entry.displayTitle, text = entry.displayText, source = entry.seed.source, collectionId = entry.key)
    }.sortedBy { order[it.collectionId] ?: Int.MAX_VALUE }

    companion object {
        fun load(context: Context): DailyAzkarCatalog = context.assets.open("daily_azkar.json")
            .bufferedReader().use { decode(it.readText()) }

        internal fun decode(raw: String): DailyAzkarCatalog = DailyAzkarCatalog(
            Json.parseToJsonElement(raw).jsonArray.map { item ->
                val row = item.jsonObject
                val title = row.getValue("title").jsonPrimitive.content
                val text = row.getValue("text").jsonPrimitive.content
                val seed = ZikrEntity(
                    title = row["legacyTitle"]?.jsonPrimitive?.content ?: title,
                    text = row["legacyText"]?.jsonPrimitive?.content ?: text,
                    targetCount = row.getValue("targetCount").jsonPrimitive.int,
                    category = row.getValue("category").jsonPrimitive.content,
                    source = row.getValue("source").jsonPrimitive.content
                )
                Entry(row.getValue("id").jsonPrimitive.content, seed, title, text)
            }
        )
    }
}

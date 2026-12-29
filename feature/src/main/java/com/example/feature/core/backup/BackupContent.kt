package com.example.feature.core.backup

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** What a backup holds. Quran, hadith and dua texts ship with the app, so only the person's marks on them are kept. */
@Serializable
data class BackupContent(
    val format: Int = FORMAT,
    val createdAt: Long,
    val appVersion: String = "",
    val databaseVersion: Int,
    val tables: Map<String, List<JsonObject>> = emptyMap(),
    val azkar: List<JsonObject> = emptyList(),
    val favoriteDuas: List<String> = emptyList(),
    val favoriteHadiths: List<String> = emptyList(),
    val settings: Map<String, SavedPreference> = emptyMap(),
    val preferences: Map<String, SavedPreference> = emptyMap()
) {
    companion object { const val FORMAT = 1 }
}

@Serializable
data class SavedPreference(val type: String, val value: JsonElement)

/** Counts shown before anything is replaced. */
data class BackupSummary(
    val createdAt: Long, val appVersion: String,
    val prayerDays: Int, val bookmarks: Int, val notes: Int, val contributions: Int, val dhikrDays: Int
)

internal fun BackupContent.summary() = BackupSummary(
    createdAt = createdAt, appVersion = appVersion,
    prayerDays = tables["prayer_log"].orEmpty().mapNotNull { it["dateEpochDay"]?.jsonPrimitive?.content }.distinct().size,
    bookmarks = tables["bookmarks"].orEmpty().size,
    notes = tables["private_ayah_notes"].orEmpty().size,
    contributions = tables["donations"].orEmpty().size,
    dhikrDays = tables["daily_stats"].orEmpty().size
)

internal fun Preferences.toSaved(skip: (String) -> Boolean): Map<String, SavedPreference> =
    asMap().entries.filterNot { skip(it.key.name) }.mapNotNull { (key, value) ->
        when (value) {
            is Boolean -> SavedPreference("boolean", JsonPrimitive(value))
            is Int -> SavedPreference("int", JsonPrimitive(value))
            is Long -> SavedPreference("long", JsonPrimitive(value))
            is Float -> SavedPreference("float", JsonPrimitive(value))
            is Double -> SavedPreference("double", JsonPrimitive(value))
            is String -> SavedPreference("string", JsonPrimitive(value))
            is Set<*> -> SavedPreference("strings", buildJsonArray { value.forEach { add(JsonPrimitive(it.toString())) } })
            else -> null
        }?.let { key.name to it }
    }.toMap()

/** Replaces everything except keys that describe this installation rather than the person. */
internal fun MutablePreferences.replaceWith(saved: Map<String, SavedPreference>, keep: (String) -> Boolean) {
    asMap().keys.filterNot { keep(it.name) }.forEach { remove(it) }
    saved.filterKeys { !keep(it) }.forEach { (name, entry) ->
        when (entry.type) {
            "boolean" -> this[booleanPreferencesKey(name)] = entry.value.jsonPrimitive.content.toBooleanStrict()
            "int" -> this[intPreferencesKey(name)] = entry.value.jsonPrimitive.content.toInt()
            "long" -> this[longPreferencesKey(name)] = entry.value.jsonPrimitive.content.toLong()
            "float" -> this[floatPreferencesKey(name)] = entry.value.jsonPrimitive.content.toFloat()
            "double" -> this[doublePreferencesKey(name)] = entry.value.jsonPrimitive.content.toDouble()
            "string" -> this[stringPreferencesKey(name)] = entry.value.jsonPrimitive.content
            "strings" -> this[stringSetPreferencesKey(name)] = entry.value.jsonArray.map { it.jsonPrimitive.content }.toSet()
            else -> throw BackupException(BackupProblem.INCOMPATIBLE)
        }
    }
}

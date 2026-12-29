package com.example.feature.core.backup

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.data.local.database.IhsanDatabase
import com.example.feature.core.preferences.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException

/**
 * Saves the person's own data to a file they choose, encrypted with a password only they know, and brings it back.
 * Restoring first keeps a copy of the current data on the device, so a restore can be undone and a failure loses nothing.
 */
class BackupManager internal constructor(
    private val context: Context,
    private val database: IhsanDatabase,
    private val settings: DataStore<Preferences>,
    private val preferences: DataStore<Preferences>,
    private val prepareLibraries: suspend () -> Unit,
    private val afterRestore: suspend () -> Unit
) {
    constructor(
        context: Context, database: IhsanDatabase, settings: SettingsManager, preferences: UserPreferences,
        prepareLibraries: suspend () -> Unit, afterRestore: suspend () -> Unit
    ) : this(context, database, settings.dataStoreInternal, preferences.dataStoreInternal, prepareLibraries, afterRestore)

    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val previousData get() = File(context.filesDir, "before_restore.bin")

    val lastBackupAt: Flow<Long?> = preferences.data.map { it[LAST_BACKUP] }
    fun canUndoRestore(): Boolean = previousData.isFile

    suspend fun save(target: Uri, password: String) = guarded {
        val bytes = BackupCodec.encrypt(encode(snapshot()), password)
        try {
            (context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("no_stream")).use { it.write(bytes) }
            // A provider can report success and still have written less, for example when the disk is full.
            if (!read(target).contentEquals(bytes)) throw IOException("incomplete_backup")
        } catch (error: Exception) {
            withContext(NonCancellable) { discard(target) }
            throw error
        }
        preferences.edit { it[LAST_BACKUP] = System.currentTimeMillis() }
    }

    /** Removes a file that was just created for a backup and never completed. */
    suspend fun discard(target: Uri) = withContext(Dispatchers.IO) {
        runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
        Unit
    }

    /** Opens and checks a backup without changing anything. */
    suspend fun open(source: Uri, password: String): BackupContent = guarded { decode(BackupCodec.decrypt(read(source), password)) }

    suspend fun restore(content: BackupContent) = guarded {
        val before = snapshot()
        // No restore without a way back: when this file cannot be written nothing has changed yet.
        val temporary = File(context.filesDir, "before_restore.tmp")
        temporary.writeBytes(BackupCodec.gzip(encode(before)))
        if (!temporary.renameTo(previousData)) { temporary.copyTo(previousData, overwrite = true); temporary.delete() }
        withContext(NonCancellable) {
            try { apply(content) }
            catch (error: Exception) {
                apply(before)
                previousData.delete()
                throw if (error is BackupException) error else BackupException(BackupProblem.INCOMPATIBLE, error)
            }
            runCatching { afterRestore() }
        }
        Unit
    }

    suspend fun undoRestore() = guarded {
        val before = decode(BackupCodec.gunzip(previousData.readBytes()))
        withContext(NonCancellable) {
            apply(before)
            previousData.delete()
            runCatching { afterRestore() }
        }
        Unit
    }

    private suspend fun <T> guarded(work: suspend () -> T): T = lock.withLock {
        withContext(Dispatchers.IO) {
            try { work() }
            catch (error: CancellationException) { throw error }
            catch (error: BackupException) { throw error }
            catch (error: Exception) { throw BackupException(BackupProblem.STORAGE, error) }
        }
    }

    private fun read(source: Uri): ByteArray =
        (context.contentResolver.openInputStream(source) ?: throw IOException("no_stream")).use { it.readAtMost(BackupCodec.MAX_BYTES) }

    private fun encode(content: BackupContent) = json.encodeToString(BackupContent.serializer(), content).toByteArray(Charsets.UTF_8)

    private fun decode(bytes: ByteArray): BackupContent {
        val content = try { json.decodeFromString(BackupContent.serializer(), bytes.toString(Charsets.UTF_8)) }
            catch (error: IllegalArgumentException) { throw BackupException(BackupProblem.DAMAGED, error) }
        if (content.format > BackupContent.FORMAT || content.databaseVersion > database.openHelper.readableDatabase.version) {
            throw BackupException(BackupProblem.TOO_NEW)
        }
        return content
    }

    internal suspend fun snapshot(): BackupContent {
        val saved = database.withTransaction {
            val db = database.openHelper.writableDatabase
            BackupContent(
                createdAt = System.currentTimeMillis(),
                appVersion = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty(),
                databaseVersion = db.version,
                tables = TABLES.associateWith { table ->
                    db.rows(if (table == "donations") "SELECT * FROM donations WHERE origin <> 'DEMO'" else "SELECT * FROM $table")
                },
                azkar = db.rows("SELECT * FROM azkar_table"),
                favoriteDuas = db.strings("SELECT text FROM duas WHERE isFavorite = 1"),
                favoriteHadiths = db.strings("SELECT text FROM hadiths WHERE isFavorite = 1")
            )
        }
        return saved.copy(settings = settings.data.first().toSaved(::isDeviceKey), preferences = preferences.data.first().toSaved(::isDeviceKey))
    }

    internal suspend fun apply(content: BackupContent) {
        prepareLibraries()
        val azkarIds = mutableMapOf<Long, Long>()
        database.withTransaction {
            val db = database.openHelper.writableDatabase
            TABLES.asReversed().forEach { db.execSQL("DELETE FROM $it") }
            TABLES.forEach { table ->
                val columns = db.columns(table)
                content.tables[table].orEmpty().forEach { db.insert(table, SQLiteDatabase.CONFLICT_ABORT, it.toValues(columns)) }
            }
            restoreAzkar(db, content.azkar, azkarIds)
            restoreFavorites(db, "duas", content.favoriteDuas)
            restoreFavorites(db, "hadiths", content.favoriteHadiths)
        }
        settings.edit { it.replaceWith(content.settings.withAzkarIds(azkarIds), ::isDeviceKey) }
        preferences.edit { it.replaceWith(content.preferences.filterValues(::isReadable), ::isDeviceKey) }
    }

    /** Built-in azkar keep their rows and take the saved counts; the person's own azkar are put back as rows. */
    private fun restoreAzkar(db: SupportSQLiteDatabase, saved: List<JsonObject>, ids: MutableMap<Long, Long>) {
        if (saved.isEmpty()) return
        val columns = db.columns("azkar_table")
        db.execSQL("DELETE FROM azkar_table WHERE category = '$OWN_AZKAR'")
        db.execSQL("UPDATE azkar_table SET isFavorite = 0, currentCount = 0, dailyProgress = 0")
        saved.forEach { row ->
            val values = row.toValues(columns).apply { remove("id") }
            val key = arrayOf(values.getAsString("title"), values.getAsString("category"), values.getAsString("text"))
            val existing = db.query("SELECT id FROM azkar_table WHERE title = ? AND category = ? AND text = ? LIMIT 1", key)
                .use { if (it.moveToFirst()) it.getLong(0) else null }
            val id = when {
                existing != null -> existing.also {
                    val state = ContentValues().apply {
                        listOf("isFavorite", "currentCount", "dailyProgress").forEach { name -> put(name, values.getAsLong(name) ?: 0L) }
                        put("lastUpdatedDate", values.getAsString("lastUpdatedDate").orEmpty())
                    }
                    db.update("azkar_table", SQLiteDatabase.CONFLICT_ABORT, state, "id = ?", arrayOf<Any>(existing))
                }
                values.getAsString("category") == OWN_AZKAR -> db.insert("azkar_table", SQLiteDatabase.CONFLICT_ABORT, values)
                else -> return@forEach // A built-in text that this version of the app no longer has.
            }
            row["id"]?.jsonPrimitive?.content?.toLongOrNull()?.let { ids[it] = id }
        }
    }

    private fun restoreFavorites(db: SupportSQLiteDatabase, table: String, texts: List<String>) {
        db.execSQL("UPDATE $table SET isFavorite = 0")
        texts.forEach { db.execSQL("UPDATE $table SET isFavorite = 1 WHERE text = ?", arrayOf<Any>(it)) }
    }

    /** Settings that point to a dhikr by row id follow it to its row on this device. */
    private fun Map<String, SavedPreference>.withAzkarIds(ids: Map<Long, Long>) = entries.mapNotNull { (name, entry) ->
        when {
            name == SELECTED_TASBIH -> ids[entry.value.jsonPrimitive.content.toLongOrNull()]?.let { name to entry.copy(value = JsonPrimitive(it)) }
            name.startsWith(TASBIH_GOAL) -> ids[name.removePrefix(TASBIH_GOAL).toLongOrNull()]?.let { TASBIH_GOAL + it to entry }
            else -> name to entry
        }
    }.toMap()

    /** A sound chosen on another phone does not exist here; without it the default sound is used. */
    private fun isReadable(entry: SavedPreference): Boolean {
        val text = entry.takeIf { it.type == "string" }?.value?.jsonPrimitive?.content ?: return true
        if (!text.startsWith("content://")) return true
        return runCatching { context.contentResolver.openAssetFileDescriptor(Uri.parse(text), "r")?.use { true } ?: false }.getOrDefault(false)
    }

    private companion object {
        val LAST_BACKUP = longPreferencesKey("last_backup_at")
        const val OWN_AZKAR = "أذكاري الخاصة"
        const val SELECTED_TASBIH = "tasbih_selected_id"
        const val TASBIH_GOAL = "tasbih_goal_"

        /** Parents before the tables that reference them. */
        val TABLES = listOf(
            "users", "donations", "daily_stats", "bookmarks", "reading_plans", "reading_page_completions", "private_ayah_notes",
            "memorization_plans", "memorization_reviews", "fasting_log", "prayer_log"
        )

        fun isDeviceKey(name: String) = name == "azkar_seed_version" || name == "last_backup_at" || name.endsWith("_last_run")
    }
}

private fun SupportSQLiteDatabase.rows(sql: String): List<JsonObject> = query(sql).use { cursor ->
    buildList {
        while (cursor.moveToNext()) add(buildJsonObject {
            for (i in 0 until cursor.columnCount) put(cursor.getColumnName(i), when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> JsonNull
                Cursor.FIELD_TYPE_INTEGER -> JsonPrimitive(cursor.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> JsonPrimitive(cursor.getDouble(i))
                else -> JsonPrimitive(cursor.getString(i))
            })
        })
    }
}

private fun SupportSQLiteDatabase.strings(sql: String): List<String> =
    query(sql).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0)) } }

private fun SupportSQLiteDatabase.columns(table: String): Set<String> =
    query("PRAGMA table_info($table)").use { cursor ->
        val name = cursor.getColumnIndexOrThrow("name")
        buildSet { while (cursor.moveToNext()) add(cursor.getString(name)) }
    }

private fun JsonObject.toValues(columns: Set<String>) = ContentValues().also { values ->
    filterKeys { it in columns }.forEach { (name, element) ->
        val value = element.jsonPrimitive
        when {
            value is JsonNull -> values.putNull(name)
            value.isString -> values.put(name, value.content)
            else -> value.content.toLongOrNull()?.let { values.put(name, it) } ?: values.put(name, value.content.toDouble())
        }
    }
}

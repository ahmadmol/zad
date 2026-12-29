package com.example.feature.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.feature.prayer.domain.model.PrayerLocation
import com.example.feature.quran.domain.model.RecitationPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

class UserPreferences internal constructor(private val store: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>, private val clock: java.time.Clock?) {
    internal constructor(store: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>) : this(store, null)
    constructor(context: Context) : this(context.dataStore, null)

    internal val dataStoreInternal: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> = store

    // Additive versioned key in the existing store. All historical keys and Room 11 stay intact.
    private val goalLedgerKey = stringPreferencesKey("personal_daily_goals_v1")
    private val goalJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val dailyGoalLedger: Flow<com.example.feature.goals.DailyGoalLedger> = store.data.map {
        it[goalLedgerKey]?.let { raw -> goalJson.decodeFromString<com.example.feature.goals.DailyGoalLedger>(raw) }
            ?.validated() ?: com.example.feature.goals.DailyGoalLedger()
    }
    internal suspend fun updateDailyGoalLedger(transform: (com.example.feature.goals.DailyGoalLedger) -> com.example.feature.goals.DailyGoalLedger) {
        store.edit { prefs ->
            val before = prefs[goalLedgerKey]?.let { goalJson.decodeFromString<com.example.feature.goals.DailyGoalLedger>(it) }
                ?.validated() ?: com.example.feature.goals.DailyGoalLedger()
            prefs[goalLedgerKey] = goalJson.encodeToString(com.example.feature.goals.DailyGoalLedger.serializer(), transform(before).validated())
        }
    }
    val ramadanHighlightEnabled: Flow<Boolean> = store.data.map { it[booleanPreferencesKey("ramadan_highlight_enabled")] ?: false }
    suspend fun setRamadanHighlightEnabled(enabled: Boolean) {
        store.edit { it[booleanPreferencesKey("ramadan_highlight_enabled")] = enabled }
    }
    val hijriDayOffset: Flow<Int> = store.data.map {
        (it[intPreferencesKey("hijri_day_offset")] ?: 0).coerceIn(-2, 2)
    }
    suspend fun setHijriDayOffset(days: Int) {
        require(days in -2..2) { "التعديل من −2 إلى +2 يوم فقط" }
        store.edit { it[intPreferencesKey("hijri_day_offset")] = days }
    }



    private val shortcutsKey = stringPreferencesKey("home_shortcuts_v1")
    val homeShortcuts: Flow<List<String>> = store.data.map { prefs ->
        prefs[shortcutsKey].orEmpty().split(',').filter(String::isNotBlank).distinct().take(6)
    }

    suspend fun toggleHomeShortcut(route: String): Boolean {
        require(route.isNotBlank() && ',' !in route)
        var changed = false
        store.edit { prefs ->
            val routes = prefs[shortcutsKey].orEmpty().split(',').filter(String::isNotBlank).distinct()
            val updated = when {
                route in routes -> routes - route
                routes.size < 6 -> routes + route
                else -> return@edit
            }
            prefs[shortcutsKey] = updated.joinToString(",")
            changed = true
        }
        return changed
    }

    val userName: Flow<String> = store.data
        .map { it[KEY_USER_NAME] ?: DEFAULT_USER_NAME }

    val hasCompletedOnboarding: Flow<Boolean> = store.data
        .map { it[KEY_HAS_COMPLETED_ONBOARDING] ?: false }

    val lastReadSurahId: Flow<Int?> = store.data
        .map { it[KEY_LAST_READ_SURAH_ID] }

    val lastReadAyahNumber: Flow<Int?> = store.data
        .map { it[KEY_LAST_READ_AYAH_NUMBER] }

    /** Both keys come from one committed DataStore snapshot; no cross-emission verse pairs. */
    val lastReadPosition: Flow<Pair<Int, Int>?> = store.data.map { prefs ->
        val surah = prefs[KEY_LAST_READ_SURAH_ID]
        val ayah = prefs[KEY_LAST_READ_AYAH_NUMBER]
        if (surah != null && surah in 1..114 && ayah != null && ayah > 0) surah to ayah else null
    }

    val dailyActivitySnapshot: Flow<Pair<String, Map<String, Int>>> = store.data.map { prefs ->
        (prefs[KEY_DAILY_ACTIVITY_DATE] ?: DEFAULT_ACTIVITY_DATE) to
            DailyActivityIds.ALL.associateWith { prefs[keyForActivity(it)] ?: 0 }
    }

    val lastRecitationPosition: Flow<RecitationPosition?> = store.data.map { prefs ->
        val surah = prefs[KEY_RECITATION_SURAH]
        val ayah = prefs[KEY_RECITATION_AYAH]
        val reader = prefs[KEY_RECITATION_READER]
        if (surah != null && surah in 1..114 && ayah != null && ayah > 0 && !reader.isNullOrBlank()) {
            RecitationPosition(surah, ayah, reader)
        } else null
    }

    val savedPrayerLocation: Flow<PrayerLocation?> = store.data.map { prefs ->
        val latitude = prefs[KEY_LATITUDE]
        val longitude = prefs[KEY_LONGITUDE]
        if (latitude != null && latitude in -90.0..90.0 && longitude != null && longitude in -180.0..180.0) {
            PrayerLocation(latitude, longitude, "موقع محفوظ", prefs[KEY_LOCATION_ZONE])
        } else null
    }

    val adhanSoundUri: Flow<String?> = store.data
        .map { it[KEY_ADHAN_SOUND_URI] }

    val quranFontSize: Flow<Float> = store.data.map { (it[androidx.datastore.preferences.core.floatPreferencesKey("quran_font_size")] ?: 28f).coerceIn(20f, 48f) }
    val quranReaderId: Flow<String?> = store.data.map { it[stringPreferencesKey("quran_reader_id")] }
    suspend fun setQuranFontSize(size: Float) { store.edit { it[androidx.datastore.preferences.core.floatPreferencesKey("quran_font_size")] = size.coerceIn(20f, 48f) } }
    suspend fun setQuranReaderId(id: String) { store.edit { it[stringPreferencesKey("quran_reader_id")] = id } }

    val userBio: Flow<String> = store.data.map { it[KEY_USER_BIO] ?: "" }

    fun learningIds(collection: String): Flow<Set<String>> = store.data
        .map { it[stringSetPreferencesKey("learning_$collection")] ?: emptySet() }

    suspend fun toggleLearningId(collection: String, id: String) {
        val key = stringSetPreferencesKey("learning_$collection")
        store.edit { prefs ->
            val current = prefs[key].orEmpty()
            prefs[key] = if (id in current) current - id else current + id
        }
    }

    suspend fun updateLearningIds(collection: String, transform: (Set<String>) -> Set<String>) {
        val key = stringSetPreferencesKey("learning_$collection")
        store.edit { prefs -> prefs[key] = transform(prefs[key].orEmpty()) }
    }

    fun learningOrder(collection: String): Flow<List<String>> = store.data.map {
        it[stringPreferencesKey("learning_${collection}_order_v1")]?.split('|')?.filter(String::isNotBlank).orEmpty()
    }
    suspend fun updateLearningOrder(collection: String, transform: (List<String>) -> List<String>) {
        val key = stringPreferencesKey("learning_${collection}_order_v1")
        store.edit { prefs ->
            val order = transform(prefs[key]?.split('|')?.filter(String::isNotBlank).orEmpty())
            require(order.none { it.contains('|') })
            prefs[key] = order.distinct().joinToString("|")
        }
    }

    suspend fun setUserBio(bio: String) { store.edit { it[KEY_USER_BIO] = bio.take(200) } }

    suspend fun clearUserPresentation() {
        store.edit { prefs ->
            prefs.remove(KEY_USER_BIO)
            // Local learning bookmarks belong to this device. Signing out of a local
            // community profile must not silently erase the saved learning library.
        }
    }

    val userAvatarUri: Flow<String?> = store.data
        .map { it[KEY_USER_AVATAR_URI] }

    val favoriteAsmaIds: Flow<Set<String>> = store.data
        .map { it[KEY_FAVORITE_ASMA_IDS] ?: emptySet() }

    val dailyActivityDate: Flow<String> = store.data
        .map { it[KEY_DAILY_ACTIVITY_DATE] ?: DEFAULT_ACTIVITY_DATE }

    val dailyActivityCounts: Flow<Map<String, Int>> = store.data
        .map { prefs ->
            DailyActivityIds.ALL.associateWith { id ->
                prefs[keyForActivity(id)] ?: 0
            }
        }

    val dailyCompletedDates: Flow<Set<String>> = store.data
        .map { it[KEY_DAILY_COMPLETED_DATES] ?: emptySet() }

    suspend fun recordDailyCompletedDate(date: String) {
        store.edit { prefs ->
            recordActivityDateLocked(prefs, date)
        }
    }

    suspend fun ensureDailyActivitiesForDate(date: String) {
        store.edit { prefs ->
            if (date == todayDate()) ensureTodayLocked(prefs, date)
        }
    }

    suspend fun setDailyActivityCount(id: String, count: Int) {
        store.edit { prefs ->
            val today = todayDate()
            ensureTodayLocked(prefs, today)
            val max = DailyActivityIds.targetFor(id)
            val coerced = count.coerceIn(0, max)
            prefs[keyForActivity(id)] = coerced
            // A stored day means at least one activity reached its target.
            // Partial progress must not become a completion mark after midnight.
            if (coerced >= max) {
                recordActivityDateLocked(prefs, today)
            }
        }
    }

    /**
     * Increments a daily activity for today, rolling the date forward if needed,
     * and never exceeding the activity target.
     */
    suspend fun incrementDailyActivityCount(id: String, delta: Int = 1) {
        val max = DailyActivityIds.targetFor(id)
        store.edit { prefs ->
            val today = todayDate()
            ensureTodayLocked(prefs, today)
            val current = prefs[keyForActivity(id)] ?: 0
            if (current >= max) return@edit
            val newCount = (current + delta).coerceIn(0, max)
            prefs[keyForActivity(id)] = newCount
            if (newCount >= max) {
                recordActivityDateLocked(prefs, today)
            }
        }
    }

    /** Marks a once-per-day activity as done (sets count to target if still 0). */
    suspend fun markDailyActivityComplete(id: String) {
        val max = DailyActivityIds.targetFor(id)
        store.edit { prefs ->
            val today = todayDate()
            ensureTodayLocked(prefs, today)
            val current = prefs[keyForActivity(id)] ?: 0
            if (current < max) {
                prefs[keyForActivity(id)] = max
                recordActivityDateLocked(prefs, today)
            }
        }
    }

    /**
     * Clears today's count for [id]. If nothing remains completed for today,
     * removes only today's completion mark — never older stored days.
     */
    suspend fun clearDailyActivityCount(id: String) {
        store.edit { prefs ->
            val today = todayDate()
            ensureTodayLocked(prefs, today)
            prefs[keyForActivity(id)] = 0
            val anyComplete = DailyActivityIds.ALL.any { activityId ->
                val max = DailyActivityIds.targetFor(activityId)
                (prefs[keyForActivity(activityId)] ?: 0) >= max
            }
            if (!anyComplete) {
                val current = prefs[KEY_DAILY_COMPLETED_DATES] ?: emptySet()
                if (today in current) {
                    prefs[KEY_DAILY_COMPLETED_DATES] = current - today
                }
            }
        }
    }

    suspend fun resetDailyActivityCounts(date: String) {
        store.edit { prefs ->
            prefs[KEY_DAILY_ACTIVITY_DATE] = date
            DailyActivityIds.ALL.forEach { id ->
                prefs[keyForActivity(id)] = 0
            }
        }
    }

    suspend fun setUserName(value: String) {
        store.edit { prefs ->
            prefs[KEY_USER_NAME] = value
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        store.edit { prefs ->
            prefs[KEY_HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun saveLastRead(surahId: Int, ayahNumber: Int) {
        store.edit { prefs ->
            prefs[KEY_LAST_READ_SURAH_ID] = surahId
            prefs[KEY_LAST_READ_AYAH_NUMBER] = ayahNumber
        }
    }

    suspend fun saveLastRecitation(position: RecitationPosition) {
        store.edit { prefs ->
            prefs[KEY_RECITATION_SURAH] = position.surahId
            prefs[KEY_RECITATION_AYAH] = position.verseNumber
            prefs[KEY_RECITATION_READER] = position.readerId
        }
    }

    suspend fun saveLocation(latitude: Double, longitude: Double, timeZoneId: String? = null) {
        store.edit { prefs ->
            prefs[KEY_LATITUDE] = latitude
            prefs[KEY_LONGITUDE] = longitude
            if (timeZoneId != null) prefs[KEY_LOCATION_ZONE] = timeZoneId else prefs.remove(KEY_LOCATION_ZONE)
        }
    }

    suspend fun setAdhanSoundUri(uri: String) {
        store.edit { prefs ->
            prefs[KEY_ADHAN_SOUND_URI] = uri
        }
    }

    suspend fun setUserAvatarUri(uri: String?) {
        store.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(KEY_USER_AVATAR_URI)
            } else {
                prefs[KEY_USER_AVATAR_URI] = uri
            }
        }
    }

    suspend fun toggleFavoriteAsmaId(id: Int) {
        store.edit { prefs ->
            val existing = prefs[KEY_FAVORITE_ASMA_IDS].orEmpty()
            val key = id.toString()
            prefs[KEY_FAVORITE_ASMA_IDS] = if (key in existing) existing - key else existing + key
        }
    }

    suspend fun setFavoriteAsmaIds(ids: Set<String>) {
        store.edit { prefs ->
            prefs[KEY_FAVORITE_ASMA_IDS] = ids
        }
    }

    private fun todayDate(): String = java.time.LocalDate.now(clock ?: java.time.Clock.systemDefaultZone()).toString()

    private fun ensureTodayLocked(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        today: String
    ) {
        val existingDate = prefs[KEY_DAILY_ACTIVITY_DATE] ?: ""
        if (existingDate != today) {
            prefs[KEY_DAILY_ACTIVITY_DATE] = today
            DailyActivityIds.ALL.forEach { id ->
                prefs[keyForActivity(id)] = 0
            }
        }
    }

    private fun recordActivityDateLocked(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        today: String
    ) {
        val currentSet = prefs[KEY_DAILY_COMPLETED_DATES] ?: emptySet()
        if (today !in currentSet) {
            prefs[KEY_DAILY_COMPLETED_DATES] = currentSet + today
        }
    }

    private companion object {
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_BIO = stringPreferencesKey("user_bio")
        val KEY_USER_AVATAR_URI = stringPreferencesKey("user_avatar_uri")
        val KEY_HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val KEY_LAST_READ_SURAH_ID = intPreferencesKey("last_read_surah_id")
        val KEY_LAST_READ_AYAH_NUMBER = intPreferencesKey("last_read_ayah_number")
        val KEY_RECITATION_SURAH = intPreferencesKey("last_recitation_surah_id")
        val KEY_RECITATION_AYAH = intPreferencesKey("last_recitation_ayah_number")
        val KEY_RECITATION_READER = stringPreferencesKey("last_recitation_reader_id")
        val KEY_LATITUDE = doublePreferencesKey("user_latitude")
        val KEY_LONGITUDE = doublePreferencesKey("user_longitude")
        val KEY_LOCATION_ZONE = stringPreferencesKey("user_location_timezone")
        val KEY_ADHAN_SOUND_URI = stringPreferencesKey("adhan_sound_uri")
        val KEY_FAVORITE_ASMA_IDS = stringSetPreferencesKey("favorite_asma_ids")
        val KEY_DAILY_ACTIVITY_DATE = stringPreferencesKey("daily_activity_date")
        val KEY_DAILY_COMPLETED_DATES = stringSetPreferencesKey("daily_completed_dates")

        fun keyForActivity(id: String) = intPreferencesKey("daily_activity_count_$id")

        const val DEFAULT_USER_NAME = "مستخدم إحسان"
        const val DEFAULT_ACTIVITY_DATE = "1970-01-01"
    }
}

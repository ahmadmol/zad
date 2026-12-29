package com.example.feature.azkar.data.local

import android.content.Context
import com.example.feature.reminders.AzkarReminderKind
import com.example.feature.reminders.AzkarReminderConfig
import com.example.feature.reminders.ReminderStyle
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager internal constructor(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    enum class ThemeMode { SYSTEM, LIGHT, DARK }

    val paletteFlow: Flow<com.example.designsystem.theme.IhsanPalette> = store.data.map {
        com.example.designsystem.theme.IhsanPalette.fromStorage(it[stringPreferencesKey("appearance_palette_v1")])
    }
    suspend fun setPalette(palette: com.example.designsystem.theme.IhsanPalette) {
        store.edit { it[stringPreferencesKey("appearance_palette_v1")] = palette.name }
    }

    /**
     * Internal DataStore handle for code paths that need direct read/write
     * access (e.g. the Azkar seed manager storing its version key). Kept
     * package-private to avoid leaking DataStore access to the rest of the app.
     */
    internal val dataStoreInternal: DataStore<Preferences> = store

    companion object {
        private const val TASBIH_GOAL_PREFIX = "tasbih_goal_"
        val FONT_SIZE = floatPreferencesKey("font_size")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRAYER_NOTIFICATIONS_ENABLED = booleanPreferencesKey("prayer_notifications_enabled")
        private val PRAYER_NOTIFICATION_MODES =
            androidx.datastore.preferences.core.stringSetPreferencesKey("prayer_notification_modes")
        private val PRAYER_OFFSET_KEYS = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
            .map { intPreferencesKey("prayer_offset_$it") }
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val MADHAB = stringPreferencesKey("madhab")
        val USE_AUTO_LOCATION = booleanPreferencesKey("use_auto_location")
        val MANUAL_LOCATION_CITY = stringPreferencesKey("manual_location_city")
        val MANUAL_LOCATION_LAT = doublePreferencesKey("manual_location_lat")
        val MANUAL_LOCATION_LNG = doublePreferencesKey("manual_location_lng")
        val PRE_PRAYER_NOTIFICATION_MINUTES = intPreferencesKey("pre_prayer_notification_minutes")
        private val ADHAN_AT_REMINDER = booleanPreferencesKey("adhan_at_reminder")
        val IQAMAH_NOTIFICATION_MINUTES = intPreferencesKey("iqamah_notification_minutes")
        val NOTIFICATION_SOUND_TYPE = stringPreferencesKey("notification_sound_type")
        val AZKAR_SEED_VERSION = intPreferencesKey("azkar_seed_version")
        val MORNING_REMINDER_ENABLED = booleanPreferencesKey("morning_reminder_enabled")
        val MORNING_REMINDER_HOUR = intPreferencesKey("morning_reminder_hour")
        val MORNING_REMINDER_MINUTE = intPreferencesKey("morning_reminder_minute")
        val EVENING_REMINDER_ENABLED = booleanPreferencesKey("evening_reminder_enabled")
        val EVENING_REMINDER_HOUR = intPreferencesKey("evening_reminder_hour")
        val EVENING_REMINDER_MINUTE = intPreferencesKey("evening_reminder_minute")
        val MORNING_REMINDER_LAST_RUN = longPreferencesKey("morning_reminder_last_run")
        val EVENING_REMINDER_LAST_RUN = longPreferencesKey("evening_reminder_last_run")
    }

    val fontSizeFlow: Flow<Float> = store.data.map { preferences ->
        preferences[FONT_SIZE] ?: 24f
    }

    val prayerOffsetsFlow: Flow<com.example.feature.prayer.domain.model.PrayerOffsets> = store.data.map { prefs ->
        val values = PRAYER_OFFSET_KEYS.map { (prefs[it] ?: 0).coerceIn(-120, 120) }
        com.example.feature.prayer.domain.model.PrayerOffsets(values[0], values[1], values[2], values[3], values[4], values[5])
    }
    suspend fun setPrayerOffsets(offsets: com.example.feature.prayer.domain.model.PrayerOffsets) {
        val values = listOf(offsets.fajrMinutes, offsets.sunriseMinutes, offsets.dhuhrMinutes,
            offsets.asrMinutes, offsets.maghribMinutes, offsets.ishaMinutes)
        require(values.all { it in -120..120 }) { "تعديل الموعد يجب أن يكون بين -120 و120 دقيقة" }
        store.edit { prefs -> PRAYER_OFFSET_KEYS.zip(values).forEach { (key, value) -> prefs[key] = value } }
    }

    private val lastTasbih = longPreferencesKey("tasbih_selected_id")
    val selectedTasbihId = store.data.map { it[lastTasbih] }
    suspend fun selectTasbih(id: Long) {
        store.edit { it[lastTasbih] = id }
    }

    /** Goal of one tasbih round, per dhikr id. Dhikrs without a saved goal use their own default. */
    val tasbihGoalsFlow: Flow<Map<Long, Int>> = store.data.map { prefs ->
        prefs.asMap().entries.mapNotNull { (key, value) ->
            val id = key.name.takeIf { it.startsWith(TASBIH_GOAL_PREFIX) }?.removePrefix(TASBIH_GOAL_PREFIX)?.toLongOrNull()
            if (id != null && value is Int && value > 0) id to value else null
        }.toMap()
    }
    suspend fun setTasbihGoal(id: Long, goal: Int) {
        require(goal > 0)
        store.edit { it[intPreferencesKey(TASBIH_GOAL_PREFIX + id)] = goal }
    }

    val vibrationEnabledFlow: Flow<Boolean> = store.data.map { preferences ->
        preferences[VIBRATION_ENABLED] ?: true
    }

    val darkModeFlow: Flow<Boolean> = store.data.map { preferences ->
        when (preferences[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT, ThemeMode.SYSTEM -> false
            null -> preferences[DARK_MODE] ?: false
        }
    }

    val themeModeFlow: Flow<ThemeMode> = store.data.map { preferences ->
        preferences[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: if (preferences.contains(DARK_MODE)) {
                if (preferences[DARK_MODE] == true) ThemeMode.DARK else ThemeMode.LIGHT
            } else {
                ThemeMode.SYSTEM
            }
    }

    val calculationMethodFlow: Flow<String> = store.data.map { preferences ->
        preferences[CALCULATION_METHOD] ?: "AUTO"
    }

    val madhabFlow: Flow<String> = store.data.map { preferences ->
        preferences[MADHAB] ?: "SHAFI"
    }

    val useAutoLocationFlow: Flow<Boolean> = store.data.map { preferences ->
        preferences[USE_AUTO_LOCATION] ?: true
    }

    val configuredManualCityFlow: Flow<String?> = store.data.map { preferences ->
        val lat = preferences[MANUAL_LOCATION_LAT]
        val lng = preferences[MANUAL_LOCATION_LNG]
        preferences[MANUAL_LOCATION_CITY]?.takeIf {
            preferences[USE_AUTO_LOCATION] == false && it.isNotBlank() &&
                lat != null && lat in -90.0..90.0 && lng != null && lng in -180.0..180.0
        }
    }

    val manualLocationCityFlow: Flow<String> = store.data.map { preferences ->
        preferences[MANUAL_LOCATION_CITY] ?: "حلب"
    }

    val manualLocationLatFlow: Flow<Double> = store.data.map { preferences ->
        preferences[MANUAL_LOCATION_LAT] ?: 36.2021
    }

    val manualLocationLngFlow: Flow<Double> = store.data.map { preferences ->
        preferences[MANUAL_LOCATION_LNG] ?: 37.1343
    }

    val prePrayerNotificationMinutesFlow: Flow<Int> = store.data.map { preferences ->
        // 0 means disabled. New installs get a 10-minute heads-up so there is time to prepare for prayer.
        preferences[PRE_PRAYER_NOTIFICATION_MINUTES] ?: 10
    }

    val adhanAtReminderFlow = store.data.map { it[ADHAN_AT_REMINDER] ?: false }

    suspend fun setAdhanAtReminder(enabled: Boolean) {
        store.edit { it[ADHAN_AT_REMINDER] = enabled }
    }

    val iqamahNotificationMinutesFlow: Flow<Int> = store.data.map { preferences ->
        preferences[IQAMAH_NOTIFICATION_MINUTES] ?: 0 // 0 means disabled
    }

    val notificationSoundTypeFlow: Flow<String> = store.data.map { preferences ->
        preferences[NOTIFICATION_SOUND_TYPE] ?: "SHORT_ADHAN"
    }

    val prayerNotificationsEnabledFlow: Flow<Boolean> = store.data.map { preferences ->
        preferences[PRAYER_NOTIFICATIONS_ENABLED] ?: true
    }

    val prayerNotificationModesFlow: Flow<com.example.feature.prayer.domain.model.PrayerNotificationModes> =
        store.data.map { preferences ->
            com.example.feature.prayer.domain.model.PrayerNotificationModes
                .fromStorage(preferences[PRAYER_NOTIFICATION_MODES].orEmpty())
        }

    val morningReminderEnabledFlow = store.data.map { it[MORNING_REMINDER_ENABLED] ?: true }
    val morningReminderHourFlow = store.data.map { it[MORNING_REMINDER_HOUR] ?: 7 }
    val morningReminderMinuteFlow = store.data.map { it[MORNING_REMINDER_MINUTE] ?: 0 }
    val eveningReminderEnabledFlow = store.data.map { it[EVENING_REMINDER_ENABLED] ?: true }
    val eveningReminderHourFlow = store.data.map { it[EVENING_REMINDER_HOUR] ?: 17 }
    val eveningReminderMinuteFlow = store.data.map { it[EVENING_REMINDER_MINUTE] ?: 0 }
    val morningReminderLastRunFlow = store.data.map { it[MORNING_REMINDER_LAST_RUN] }
    val eveningReminderLastRunFlow = store.data.map { it[EVENING_REMINDER_LAST_RUN] }

    suspend fun setFontSize(size: Float) {
        store.edit { preferences ->
            preferences[FONT_SIZE] = size
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        store.edit { preferences ->
            preferences[VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        store.edit { preferences ->
            preferences[DARK_MODE] = enabled
            preferences[THEME_MODE] = if (enabled) ThemeMode.DARK.name else ThemeMode.LIGHT.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { preferences ->
            preferences[THEME_MODE] = mode.name
            if (mode != ThemeMode.SYSTEM) preferences[DARK_MODE] = mode == ThemeMode.DARK
        }
    }

    suspend fun setCalculationPreferences(method: String, madhab: String) {
        store.edit { preferences ->
            preferences[CALCULATION_METHOD] = method
            preferences[MADHAB] = madhab
        }
    }

    suspend fun setCalculationMethod(method: String) {
        store.edit { preferences ->
            preferences[CALCULATION_METHOD] = method
        }
    }

    suspend fun setMadhab(madhab: String) {
        store.edit { preferences ->
            preferences[MADHAB] = madhab
        }
    }

    suspend fun setUseAutoLocation(enabled: Boolean) {
        store.edit { preferences ->
            preferences[USE_AUTO_LOCATION] = enabled
        }
    }

    suspend fun setManualLocation(city: String, lat: Double, lng: Double) {
        store.edit { preferences ->
            preferences[MANUAL_LOCATION_CITY] = city
            preferences[MANUAL_LOCATION_LAT] = lat
            preferences[MANUAL_LOCATION_LNG] = lng
            preferences[USE_AUTO_LOCATION] = false
        }
    }

    suspend fun setPrePrayerNotificationMinutes(minutes: Int) {
        store.edit { preferences ->
            preferences[PRE_PRAYER_NOTIFICATION_MINUTES] = minutes
        }
    }

    suspend fun setIqamahNotificationMinutes(minutes: Int) {
        store.edit { preferences ->
            preferences[IQAMAH_NOTIFICATION_MINUTES] = minutes
        }
    }

    suspend fun setNotificationSoundType(type: String) {
        store.edit { preferences ->
            preferences[NOTIFICATION_SOUND_TYPE] = type
        }
    }

    suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        store.edit { it[PRAYER_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPrayerNotificationModes(
        modes: com.example.feature.prayer.domain.model.PrayerNotificationModes,
        enabled: Boolean
    ) {
        store.edit {
            it[PRAYER_NOTIFICATION_MODES] = modes.toStorage()
            it[PRAYER_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setMorningReminder(enabled: Boolean, hour: Int, minute: Int) {
        store.edit {
            it[MORNING_REMINDER_ENABLED] = enabled
            it[MORNING_REMINDER_HOUR] = hour
            it[MORNING_REMINDER_MINUTE] = minute
        }
    }

    suspend fun setEveningReminder(enabled: Boolean, hour: Int, minute: Int) {
        store.edit {
            it[EVENING_REMINDER_ENABLED] = enabled
            it[EVENING_REMINDER_HOUR] = hour
            it[EVENING_REMINDER_MINUTE] = minute
        }
    }

    suspend fun recordReminderRun(kind: String, timestamp: Long) {
        store.edit { it[reminderLastRunKey(kind)] = timestamp }
    }

    // ---- Per-kind reminder storage. Morning/evening keep their original keys, so saved choices carry over.

    private fun reminderEnabledKey(kind: String) = when (kind) {
        "MORNING" -> MORNING_REMINDER_ENABLED
        "EVENING" -> EVENING_REMINDER_ENABLED
        else -> booleanPreferencesKey("reminder_${kind.lowercase()}_enabled")
    }
    private fun reminderHourKey(kind: String) = when (kind) {
        "MORNING" -> MORNING_REMINDER_HOUR
        "EVENING" -> EVENING_REMINDER_HOUR
        else -> intPreferencesKey("reminder_${kind.lowercase()}_hour")
    }
    private fun reminderMinuteKey(kind: String) = when (kind) {
        "MORNING" -> MORNING_REMINDER_MINUTE
        "EVENING" -> EVENING_REMINDER_MINUTE
        else -> intPreferencesKey("reminder_${kind.lowercase()}_minute")
    }
    private fun reminderLastRunKey(kind: String) = when (kind) {
        "MORNING" -> MORNING_REMINDER_LAST_RUN
        "EVENING" -> EVENING_REMINDER_LAST_RUN
        else -> longPreferencesKey("reminder_${kind.lowercase()}_last_run")
    }

    /** A reminder the user never touched follows [defaultEnabled]; an explicit choice always wins. */
    fun reminderEnabledFlow(kind: String, defaultEnabled: Boolean): Flow<Boolean> =
        store.data.map { it[reminderEnabledKey(kind)] ?: defaultEnabled }
    fun reminderHourFlow(kind: String, defaultHour: Int): Flow<Int> =
        store.data.map { it[reminderHourKey(kind)] ?: defaultHour }
    fun reminderMinuteFlow(kind: String, defaultMinute: Int): Flow<Int> =
        store.data.map { it[reminderMinuteKey(kind)] ?: defaultMinute }
    fun reminderLastRunFlow(kind: String): Flow<Long?> =
        store.data.map { it[reminderLastRunKey(kind)] }

    // Preserve implicit defaults on upgrade and on restore, including untouched reminder types.
    suspend fun initializeReminders(freshInstall: Boolean) {
        if (!freshInstall) return
        store.edit { prefs ->
            if (prefs.asMap().keys.all { it == AZKAR_SEED_VERSION }) {
                AzkarReminderKind.entries.forEach { prefs[reminderEnabledKey(it.name)] = false }
            }
        }
    }

    private fun remainingKey(kind: String) = booleanPreferencesKey("reminder_only_remaining_$kind")
    suspend fun setOnlyRemaining(kind: AzkarReminderKind, enabled: Boolean) {
        store.edit { it[remainingKey(kind.name)] = enabled }
    }

    private fun styleKey(kind: String) = stringPreferencesKey("reminder_style_$kind")
    private fun pauseKey(kind: String) = longPreferencesKey("reminder_pause_day_$kind")
    private fun eventKey(kind: String) = longPreferencesKey("reminder_last_event_$kind")

    fun reminderConfig(kind: AzkarReminderKind): Flow<AzkarReminderConfig> = store.data.map { prefs ->
        val name = kind.name
        AzkarReminderConfig(
            prefs[reminderEnabledKey(name)] ?: kind.defaultEnabled,
            (prefs[reminderHourKey(name)] ?: kind.defaultHour).coerceIn(0, 23),
            (prefs[reminderMinuteKey(name)] ?: kind.defaultMinute).coerceIn(0, 59),
            prefs[reminderLastRunKey(name)],
            ReminderStyle.entries.find { it.name == prefs[styleKey(name)] } ?: ReminderStyle.STANDARD,
            prefs[pauseKey(name)], prefs[eventKey(name)], prefs[remainingKey(name)] ?: false
        )
    }

    suspend fun setReminderStyle(kind: AzkarReminderKind, style: ReminderStyle) {
        store.edit { it[styleKey(kind.name)] = style.name }
    }

    suspend fun pauseReminder(kind: AzkarReminderKind, day: Long?) {
        store.edit { if (day != null) it[pauseKey(kind.name)] = day else it.remove(pauseKey(kind.name)) }
    }

    suspend fun recordNotification(kind: AzkarReminderKind, event: Long, postedAt: Long) {
        store.edit {
            it[reminderLastRunKey(kind.name)] = postedAt
            it[eventKey(kind.name)] = event
        }
    }

    suspend fun setReminder(kind: String, enabled: Boolean, hour: Int, minute: Int) {
        store.edit {
            it[reminderEnabledKey(kind)] = enabled
            it[reminderHourKey(kind)] = hour
            it[reminderMinuteKey(kind)] = minute
        }
    }
}

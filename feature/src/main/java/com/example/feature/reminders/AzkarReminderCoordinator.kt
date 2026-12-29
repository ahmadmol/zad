package com.example.feature.reminders

import android.content.Context
import androidx.lifecycle.Observer
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.feature.azkar.data.local.SettingsManager
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.work.await
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/**
 * Daily reminders. Defaults apply only until the user changes a reminder; every kind can be turned
 * off or re-timed on the Reminders screen.
 */
enum class AzkarReminderKind(val defaultHour: Int, val defaultMinute: Int, val defaultEnabled: Boolean = true) {
    MORNING(7, 0),
    EVENING(17, 0),
    /** The Prophet ﷺ urged frequent salawat; a midday nudge. */
    SALAWAT(13, 0),
    /** An evening moment for personal supplication. */
    DUA(21, 0)
}

data class AzkarReminderConfig(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val lastRunAt: Long?,
    val style: ReminderStyle = ReminderStyle.STANDARD,
    val pausedDay: Long? = null,
    val lastEvent: Long? = null,
    val onlyRemaining: Boolean = false
)

data class ReminderRegistration(
    val uniqueName: String,
    val workId: String? = null,
    val state: WorkInfo.State? = null
)

/** Single owner for persisted configuration and WorkManager identities. */
class AzkarReminderCoordinator(
    context: Context,
    private val settings: SettingsManager
) {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    val configs = kotlinx.coroutines.flow.combine(AzkarReminderKind.entries.map(::config)) { it.toList() }

    fun config(kind: AzkarReminderKind) = settings.reminderConfig(kind).distinctUntilChanged()

    suspend fun setOnlyRemaining(kind: AzkarReminderKind, enabled: Boolean) =
        settings.setOnlyRemaining(kind, enabled)

    suspend fun setStyle(kind: AzkarReminderKind, style: ReminderStyle) = settings.setReminderStyle(kind, style)

    suspend fun pauseToday(kind: AzkarReminderKind, pause: Boolean) = lock.withLock {
        settings.pauseReminder(kind, if (pause) java.time.LocalDate.now().toEpochDay() else null)
        if (pause) workManager.cancelUniqueWork(snoozeName(kind)).await()
        schedule(kind, true)
    }

    fun registration(kind: AzkarReminderKind): Flow<ReminderRegistration> = callbackFlow {
        val uniqueName = canonicalName(kind)
        val liveData = workManager.getWorkInfosForUniqueWorkLiveData(uniqueName)
        val observer = Observer<List<WorkInfo>> { infos ->
            val current = infos.maxByOrNull { it.generation }
            trySend(ReminderRegistration(uniqueName, current?.id?.toString(), current?.state))
        }
        liveData.observeForever(observer)
        awaitClose { liveData.removeObserver(observer) }
    }.distinctUntilChanged()

    suspend fun update(kind: AzkarReminderKind, enabled: Boolean, hour: Int, minute: Int) = lock.withLock {
        require(hour in 0..23 && minute in 0..59)
        settings.setReminder(kind.name, enabled, hour, minute)
        workManager.cancelUniqueWork(snoozeName(kind)).await()
        schedule(kind, true)
    }

    suspend fun reconcileAll(force: Boolean = false) {
        LEGACY_UNIQUE_NAMES.forEach(workManager::cancelUniqueWork)
        AzkarReminderKind.entries.forEach { reconcile(it, force) }
    }

    suspend fun reconcile(kind: AzkarReminderKind, force: Boolean = true) = lock.withLock {
        schedule(kind, force)
    }

    // UPDATE from inside the worker changes only the next occurrence. A cold start must never
    // cancel the run that WorkManager is starting, including after an app update.
    internal suspend fun planFollowingRun(kind: AzkarReminderKind, runningId: java.util.UUID) {
        val current = workManager.getWorkInfosForUniqueWorkFlow(canonicalName(kind)).first()
        if (current.any { it.id == runningId && !it.state.isFinished }) schedule(kind, true)
    }

    private suspend fun schedule(kind: AzkarReminderKind, force: Boolean) {
        val config = config(kind).first()
        val uniqueName = canonicalName(kind)
        val zone = ZoneId.systemDefault()
        val next = ReminderPolicy.next(config, Instant.now(), zone)
        if (next == null) {
            workManager.cancelUniqueWork(uniqueName).await()
            workManager.cancelUniqueWork(snoozeName(kind)).await()
            return
        }
        val scheduleTag = "$CANONICAL_TAG:v2:${kind.name}:${config.hour}:${config.minute}:${zone.id}"
        if (!force && workManager.getWorkInfosForUniqueWorkFlow(uniqueName).first()
                .any { !it.state.isFinished && scheduleTag in it.tags }) return
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setNextScheduleTimeOverride(next.toEpochMilli())
            .setInputData(workDataOf(
                ReminderWorker.KEY_KIND to kind.name,
                ReminderWorker.KEY_TIME to next.toEpochMilli(),
                ReminderWorker.KEY_CLOCK to (config.hour * 60 + config.minute),
                ReminderWorker.KEY_ZONE to zone.id
            ))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .addTag(CANONICAL_TAG)
            .addTag(scheduleTag)
            .build()
        // Schedule overrides require UPDATE or KEEP. UPDATE preserves a running occurrence
        // and also replaces the previous override when the user edits the time.
        workManager.enqueueUniquePeriodicWork(uniqueName, ExistingPeriodicWorkPolicy.UPDATE, request).await()
    }

    companion object {
        internal val lock = Mutex()
        internal fun snoozeName(kind: AzkarReminderKind) = "${canonicalName(kind)}.snooze"
        const val CANONICAL_TAG = "ihsan.azkar.reminder"
        fun canonicalName(kind: AzkarReminderKind) = "ihsan.azkar.reminder.${kind.name.lowercase()}"

        private val LEGACY_UNIQUE_NAMES = listOf(
            "azkar_MORNING", "azkar_EVENING", "أذكار الصباح", "أذكار المساء"
        )
    }
}

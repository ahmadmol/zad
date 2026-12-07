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
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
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
    val lastRunAt: Long?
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

    fun config(kind: AzkarReminderKind): Flow<AzkarReminderConfig> = combine(
        settings.reminderEnabledFlow(kind.name, kind.defaultEnabled),
        settings.reminderHourFlow(kind.name, kind.defaultHour),
        settings.reminderMinuteFlow(kind.name, kind.defaultMinute),
        settings.reminderLastRunFlow(kind.name),
        ::AzkarReminderConfig
    ).distinctUntilChanged()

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

    suspend fun update(kind: AzkarReminderKind, enabled: Boolean, hour: Int, minute: Int) {
        require(hour in 0..23 && minute in 0..59)
        settings.setReminder(kind.name, enabled, hour, minute)
        reconcile(kind)
    }

    /**
     * [force] re-enqueues even when an identical schedule is already pending. Process start must not
     * force: WorkManager itself cold-starts the app to run the reminder, and replacing the work there
     * would cancel the very reminder that is about to post. Clock or timezone changes do force, because
     * a periodic request keeps its relative timing.
     */
    suspend fun reconcileAll(force: Boolean = false) {
        LEGACY_UNIQUE_NAMES.forEach(workManager::cancelUniqueWork)
        AzkarReminderKind.entries.forEach { reconcile(it, force) }
    }

    suspend fun reconcile(kind: AzkarReminderKind, force: Boolean = true) {
        val configuration = config(kind).first()
        val uniqueName = canonicalName(kind)
        if (!configuration.enabled) {
            workManager.cancelUniqueWork(uniqueName)
            legacyNames(kind).forEach(workManager::cancelUniqueWork)
            return
        }

        legacyNames(kind).forEach(workManager::cancelUniqueWork)
        val scheduleTag = "$CANONICAL_TAG:${kind.name}:${configuration.hour}:${configuration.minute}"
        if (!force) {
            val alreadyScheduled = workManager.getWorkInfosForUniqueWorkFlow(uniqueName).first()
                .any { !it.state.isFinished && scheduleTag in it.tags }
            if (alreadyScheduled) return
        }
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(nextDelay(configuration.hour, configuration.minute), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_KIND to kind.name))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .addTag(CANONICAL_TAG)
            .addTag(scheduleTag)
            .build()
        workManager.enqueueUniquePeriodicWork(uniqueName, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    private fun nextDelay(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    }

    companion object {
        const val CANONICAL_TAG = "ihsan.azkar.reminder"
        fun canonicalName(kind: AzkarReminderKind) = "ihsan.azkar.reminder.${kind.name.lowercase()}"

        private val LEGACY_UNIQUE_NAMES = listOf(
            "azkar_MORNING", "azkar_EVENING", "أذكار الصباح", "أذكار المساء"
        )

        private fun legacyNames(kind: AzkarReminderKind) = when (kind) {
            AzkarReminderKind.MORNING -> listOf("azkar_MORNING", "أذكار الصباح")
            AzkarReminderKind.EVENING -> listOf("azkar_EVENING", "أذكار المساء")
            else -> emptyList()
        }
    }
}

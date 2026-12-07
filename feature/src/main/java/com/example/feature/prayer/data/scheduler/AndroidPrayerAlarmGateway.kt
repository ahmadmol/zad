package com.example.feature.prayer.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.feature.prayer.domain.model.PrayerAlarmPermissionState
import com.example.feature.prayer.domain.model.PrayerSchedule
import com.example.feature.prayer.domain.model.PrayerScheduleResult
import com.example.feature.prayer.domain.repository.PrayerAlarmGateway
import com.example.feature.prayer.worker.PrayerNotificationReceiver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AndroidPrayerAlarmGateway(
    private val context: Context
) : PrayerAlarmGateway {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val mutex = Mutex()
    private val ledger = context.getSharedPreferences("ihsan_prayer_alarm_ledger", Context.MODE_PRIVATE)
    private val permissionState = MutableStateFlow(readPermissionState())
    private var lastFingerprint: String? = null
    private var lastAlarmIds: Set<Int> = storedAlarmIds()

    private fun storedAlarmIds(): Set<Int> = ledger.getStringSet("alarm_ids", emptySet()).orEmpty()
        .mapNotNull(String::toIntOrNull).toSet()

    private fun storeAlarmIds(ids: Set<Int>) {
        check(ledger.edit().putStringSet("alarm_ids", ids.map(Int::toString).toSet()).commit()) {
            "تعذر حفظ سجل تنبيهات الصلاة"
        }
    }

    override fun observePermissionState(): Flow<PrayerAlarmPermissionState> = permissionState.asStateFlow()

    override fun refreshPermissionState() {
        permissionState.value = readPermissionState()
    }

    override suspend fun replaceSchedule(schedule: PrayerSchedule): PrayerScheduleResult = mutex.withLock {
        refreshPermissionState()
        val permission = permissionState.value
        if (permission is PrayerAlarmPermissionState.NotificationsDenied) {
            cancelTrackedAlarms()
            lastFingerprint = null
            return PrayerScheduleResult.Skipped("notifications_denied")
        }

        // Equal counts/IDs do not imply equal trigger times after offsets, clock or policy changes.
        // Include the grant: alarms set while only inexact delivery was allowed must be re-armed as exact.
        val fingerprint = "$schedule|$permission"
        if (fingerprint == lastFingerprint && schedule.alarms.map { it.stableId }.toSet() == lastAlarmIds) {
            return PrayerScheduleResult.Scheduled(
                scheduledCount = schedule.alarms.size,
                skippedPastCount = 0,
                usedInexactFallback = permission is PrayerAlarmPermissionState.InexactOnly
            )
        }

        cancelTrackedAlarms()

        var scheduled = 0
        var failed = 0
        var usedInexact = false
        val newIds = mutableSetOf<Int>()

        // Persist the planned IDs before calling AlarmManager so a new process can cancel
        // even a schedule interrupted during creation. No personal content is stored here.
        lastAlarmIds = schedule.alarms.map { it.stableId }.toSet()
        storeAlarmIds(lastAlarmIds)

        schedule.alarms.forEach { alarm ->
            val ok = scheduleAlarm(
                alarm.stableId, alarm.triggerEpochMillis, alarm.title, alarm.message,
                useAlarmClock = alarm.kind == com.example.feature.prayer.domain.model.PrayerAlarmKind.EXACT
            )
            if (ok.scheduled) {
                scheduled++
                newIds += alarm.stableId
                if (ok.inexact) usedInexact = true
            } else {
                failed++
            }
        }

        lastFingerprint = fingerprint
        lastAlarmIds = newIds
        storeAlarmIds(lastAlarmIds)

        return if (failed > 0 && scheduled == 0) {
            PrayerScheduleResult.Failed("all_alarms_failed")
        } else if (failed > 0) {
            PrayerScheduleResult.Failed("partial_failure:$failed")
        } else {
            PrayerScheduleResult.Scheduled(
                scheduledCount = scheduled,
                skippedPastCount = 0,
                usedInexactFallback = usedInexact || permission is PrayerAlarmPermissionState.InexactOnly
            )
        }
    }

    override suspend fun cancelAll(): Result<Unit> = mutex.withLock {
        runCatching {
            cancelTrackedAlarms()
            lastFingerprint = null
        }
    }

    private fun cancelTrackedAlarms() {
        (lastAlarmIds + storedAlarmIds()).forEach { id ->
            val intent = Intent(context, PrayerNotificationReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
        lastAlarmIds = emptySet()
        storeAlarmIds(emptySet())
    }

    /** Puts the same alarm id back when a broadcast arrived early. Does not add another id. */
    fun rearmFutureAlarm(id: Int, triggerTime: Long, title: String, message: String): Boolean {
        if (id == 0 || triggerTime <= System.currentTimeMillis()) return false
        return scheduleAlarm(id, triggerTime, title, message, useAlarmClock = true).scheduled
    }

    private data class ScheduleOutcome(val scheduled: Boolean, val inexact: Boolean)

    /**
     * The adhan itself uses setAlarmClock: it is never deferred or rate-limited by Doze, so it fires on
     * the minute. setExactAndAllowWhileIdle is quota-limited while idle and can slip an adhan that
     * follows a pre-prayer reminder by a few minutes; reminders keep it.
     */
    private fun scheduleAlarm(
        id: Int, triggerTime: Long, title: String, message: String, useAlarmClock: Boolean = false
    ): ScheduleOutcome {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("message", message)
            putExtra("alarm_id", id)
            putExtra("trigger_epoch", triggerTime)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                if (useAlarmClock) {
                    val show = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                        PendingIntent.getActivity(context, id, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    }
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerTime, show), pendingIntent)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                } else {
                    @Suppress("DEPRECATION")
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
                ScheduleOutcome(scheduled = true, inexact = false)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                ScheduleOutcome(scheduled = true, inexact = true)
            }
        } catch (_: SecurityException) {
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                ScheduleOutcome(scheduled = true, inexact = true)
            } catch (_: Exception) {
                ScheduleOutcome(scheduled = false, inexact = true)
            }
        } catch (_: Exception) {
            ScheduleOutcome(scheduled = false, inexact = false)
        }
    }

    private fun readPermissionState(): PrayerAlarmPermissionState {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notificationsEnabled) return PrayerAlarmPermissionState.NotificationsDenied
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                PrayerAlarmPermissionState.GrantedExact
            } else {
                PrayerAlarmPermissionState.InexactOnly
            }
        } else {
            PrayerAlarmPermissionState.GrantedExact
        }
    }
}

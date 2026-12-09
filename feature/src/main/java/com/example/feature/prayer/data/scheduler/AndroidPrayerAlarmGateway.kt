package com.example.feature.prayer.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.feature.prayer.domain.model.PrayerAlarmPermissionState
import com.example.feature.prayer.domain.model.PrayerAlarmKind
import com.example.feature.prayer.domain.model.PrayerAlarmRequest
import com.example.feature.prayer.domain.model.PrayerSchedule
import com.example.feature.prayer.domain.model.PrayerScheduleResult
import com.example.feature.prayer.domain.repository.PrayerAlarmGateway
import com.example.feature.prayer.worker.PrayerNotificationReceiver
import com.example.feature.prayer.worker.putPrayerAlarm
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

    private fun storeAlarmIds(ids: Set<Int>, alarms: List<PrayerAlarmRequest> = emptyList()) {
        val triggers = alarms.filter { it.stableId in ids }.map(::deliveryKey).toSet()
        check(ledger.edit()
            .putStringSet("alarm_ids", ids.map(Int::toString).toSet())
            .putStringSet("alarm_triggers", triggers)
            .commit()) {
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
        storeAlarmIds(lastAlarmIds, schedule.alarms)

        schedule.alarms.forEach { alarm ->
            val ok = scheduleAlarm(alarm)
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
        storeAlarmIds(lastAlarmIds, schedule.alarms)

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
    fun rearmFutureAlarm(alarm: PrayerAlarmRequest): Boolean {
        if (alarm.triggerEpochMillis <= System.currentTimeMillis() || !isScheduled(alarm)) return false
        return scheduleAlarm(alarm).scheduled
    }

    fun claimDelivery(alarm: PrayerAlarmRequest, now: Long): Boolean = synchronized(deliveryLock) {
        if (!isScheduled(alarm)) return@synchronized false
        claim("delivered_alarms", deliveryKey(alarm), alarm.triggerEpochMillis, now)
    }

    fun claimAdhan(alarm: PrayerAlarmRequest, now: Long): Boolean = synchronized(deliveryLock) {
        val occurrence = alarm.prayerDateEpochDay?.toString() ?: "epoch:${alarm.prayerEpochMillis}"
        claim("played_adhan", "${alarm.prayerName.name}:$occurrence", alarm.prayerEpochMillis, now)
    }

    private fun claim(ledgerKey: String, key: String, timestamp: Long, now: Long): Boolean {
        val delivered = ledger.getStringSet(ledgerKey, emptySet()).orEmpty()
        if (delivered.any { it.substringBeforeLast('|') == key }) return false
        val recent = delivered.filterTo(mutableSetOf()) {
            val epoch = it.substringAfterLast('|', "").toLongOrNull()
            epoch != null && epoch >= now - 86_400_000L
        }
        return ledger.edit().putStringSet(ledgerKey, recent + "$key|$timestamp").commit()
    }

    private fun isScheduled(alarm: PrayerAlarmRequest): Boolean =
        deliveryKey(alarm) in ledger.getStringSet("alarm_triggers", emptySet()).orEmpty()

    private fun deliveryKey(alarm: PrayerAlarmRequest): String = "${alarm.stableId}:${alarm.triggerEpochMillis}"

    private data class ScheduleOutcome(val scheduled: Boolean, val inexact: Boolean)

    /**
     * The adhan itself uses setAlarmClock: it is never deferred or rate-limited by Doze, so it fires on
     * the minute. setExactAndAllowWhileIdle is quota-limited while idle and can slip an adhan that
     * follows a pre-prayer reminder by a few minutes; reminders keep it.
     */
    private fun scheduleAlarm(alarm: PrayerAlarmRequest): ScheduleOutcome {
        val id = alarm.stableId
        val triggerTime = alarm.triggerEpochMillis
        val useAlarmClock = alarm.kind == PrayerAlarmKind.EXACT && alarm.prayerName.isNotifiable
        val intent = Intent(context, PrayerNotificationReceiver::class.java).putPrayerAlarm(alarm)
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

    private companion object {
        val deliveryLock = Any()
    }
}

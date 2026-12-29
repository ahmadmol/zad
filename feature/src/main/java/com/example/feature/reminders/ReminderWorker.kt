package com.example.feature.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.azkar.domain.repository.AzkarRepository
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import org.koin.core.context.GlobalContext

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = AzkarReminderKind.entries.find { it.name == inputData.getString(KEY_KIND) }
            ?: return Result.failure()
        val settings = SettingsManager(applicationContext)
        val coordinator = AzkarReminderCoordinator(applicationContext, settings)
        val scheduled = inputData.getLong(KEY_TIME, 0L)
        val snoozed = inputData.getBoolean(KEY_SNOOZE, false)
        return try {
            AzkarReminderCoordinator.lock.withLock {
                val config = coordinator.config(kind).first()
                val now = Instant.now()
                val zone = ZoneId.systemDefault()
                val day = now.atZone(zone).toLocalDate()
                val valid = ReminderPolicy.eligible(config, now, scheduled, zone) &&
                    inputData.getInt(KEY_CLOCK, config.hour * 60 + config.minute) == config.hour * 60 + config.minute &&
                    (inputData.getString(KEY_ZONE) ?: zone.id) == zone.id &&
                    inputData.getLong(KEY_DAY, day.toEpochDay()) == day.toEpochDay()
                if (valid && !isStopped && ReminderNotifications.allowed(applicationContext)) {
                    val count = remaining(kind)
                    if ((!config.onlyRemaining || count != 0) && !isStopped && ReminderNotifications.post(
                            applicationContext, kind, config.style, ReminderPolicy.message(kind, day, count),
                            snoozed = snoozed
                        )) {
                        settings.recordNotification(kind, scheduled, System.currentTimeMillis())
                    }
                }
                if (!snoozed && scheduled != 0L && !isStopped) coordinator.planFollowingRun(kind, id)
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            android.util.Log.w("IhsanReminders", "Unable to complete reminder", error)
            Result.retry()
        }
    }

    private suspend fun remaining(kind: AzkarReminderKind): Int? {
        val category = when (kind) {
            AzkarReminderKind.MORNING -> "أذكار الصباح"
            AzkarReminderKind.EVENING -> "أذكار المساء"
            else -> return null
        }
        return try {
            GlobalContext.getOrNull()?.get<AzkarRepository>()?.getAzkarByCategory(category)?.first()
                ?.filter { it.targetCount > 0 }?.takeIf { it.isNotEmpty() }?.count { !it.isCompleted }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { null } // A missing count should not block the reminder.
    }

    companion object {
        const val KEY_KIND = "reminder_kind"
        internal const val KEY_TIME = "scheduled_epoch"
        internal const val KEY_CLOCK = "clock_minutes"
        internal const val KEY_ZONE = "time_zone"
        internal const val KEY_DAY = "original_day"
        internal const val KEY_SNOOZE = "snoozed"
    }
}

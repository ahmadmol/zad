package com.example.feature.reminders

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.example.feature.azkar.data.local.SettingsManager
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = AzkarReminderKind.entries.find { it.name == intent.getStringExtra(ReminderWorker.KEY_KIND) } ?: return
        val day = intent.getLongExtra(ReminderWorker.KEY_DAY, Long.MIN_VALUE)
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (day != LocalDate.now().toEpochDay()) return@launch
                val coordinator = AzkarReminderCoordinator(app, SettingsManager(app))
                if (kind == AzkarReminderKind.SALAWAT) coordinator.pauseToday(kind, true)
                else AzkarReminderCoordinator.lock.withLock {
                    val config = coordinator.config(kind).first()
                    if (!config.enabled || config.pausedDay == day) return@withLock
                    val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                        .setInitialDelay(10, TimeUnit.MINUTES)
                        .setInputData(workDataOf(
                            ReminderWorker.KEY_KIND to kind.name,
                            ReminderWorker.KEY_DAY to day,
                            ReminderWorker.KEY_SNOOZE to true,
                            ReminderWorker.KEY_CLOCK to config.hour * 60 + config.minute,
                            ReminderWorker.KEY_TIME to (System.currentTimeMillis() + 600_000L)
                        )).build()
                    WorkManager.getInstance(app).enqueueUniqueWork(
                        AzkarReminderCoordinator.snoozeName(kind), ExistingWorkPolicy.KEEP, request
                    ).await()
                }
                app.getSystemService(NotificationManager::class.java).cancel(kind.name.hashCode())
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (error: Exception) { android.util.Log.w("IhsanReminders", "Reminder action unavailable", error) }
            finally { pending.finish() }
        }
    }
}

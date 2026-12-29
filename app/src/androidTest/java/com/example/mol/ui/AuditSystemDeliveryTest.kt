package com.example.mol.ui

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.*
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.prayer.data.scheduler.AndroidPrayerAlarmGateway
import com.example.feature.prayer.domain.model.*
import com.example.feature.reminders.ReminderWorker
import com.example.feature.reminders.AzkarReminderKind
import com.example.feature.reminders.AzkarReminderCoordinator
import com.example.feature.reminders.ReminderStyle
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Runs only in the isolated QA package, with notification/exact-alarm grants. */
class AuditSystemDeliveryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext.also {
        check(it.packageName == "com.ihsan.app.referenceqa") { "Requires an isolated QA installation" }
    }
    @Test fun quietChannelAndPauseActionRespectUserChoices() = runBlocking {
        val settings = SettingsManager(context)
        val coordinator = AzkarReminderCoordinator(context, settings)
        val kind = AzkarReminderKind.SALAWAT
        val old = coordinator.config(kind).first()
        val manager = context.getSystemService(NotificationManager::class.java)
        val work = WorkManager.getInstance(context)
        val id = kind.name.hashCode()
        val day = java.time.LocalDate.now().toEpochDay()
        suspend fun deliver() {
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInputData(workDataOf(ReminderWorker.KEY_KIND to kind.name)).build()
            work.enqueue(request)
            val info = withTimeout(30_000) { work.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true } }
            assertEquals(WorkInfo.State.SUCCEEDED, info?.state)
        }
        try {
            manager.cancel(id)
            settings.setReminderStyle(kind, ReminderStyle.QUIET)
            settings.pauseReminder(kind, null)
            coordinator.update(kind, true, old.hour, old.minute)
            deliver()
            val notification = withTimeout(10_000) {
                while (manager.activeNotifications.none { it.id == id }) delay(100)
                manager.activeNotifications.single { it.id == id }.notification
            }
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                val channel = manager.getNotificationChannel(notification.channelId)
                assertNull(channel.sound)
                assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
            }
            assertEquals("إيقاف اليوم", notification.actions.last().title)
            notification.actions.last().actionIntent.send()
            withTimeout(15_000) {
                coordinator.config(kind).first { it.pausedDay == day }
                while (manager.activeNotifications.any { it.id == id }) delay(100)
            }
            deliver()
            assertTrue(coordinator.config(kind).first().enabled)
            assertFalse(manager.activeNotifications.any { it.id == id })
        } finally {
            settings.pauseReminder(kind, old.pausedDay)
            settings.setReminderStyle(kind, old.style)
            coordinator.update(kind, old.enabled, old.hour, old.minute)
            manager.cancel(id)
        }
    }

    @Test fun configuredReminderActuallyWaitsForSelectedMinuteThenPosts() = runBlocking {
        val settings = SettingsManager(context)
        val enabled = settings.morningReminderEnabledFlow.first()
        val hour = settings.morningReminderHourFlow.first()
        val minute = settings.morningReminderMinuteFlow.first()
        val coordinator = AzkarReminderCoordinator(context, settings)
        val kind = AzkarReminderKind.MORNING
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = kind.name.hashCode()
        val target = java.util.Calendar.getInstance().apply {
            // Leave at least 15 seconds for persisted configuration and actual JobScheduler registration.
            add(java.util.Calendar.MINUTE, if (get(java.util.Calendar.SECOND) > 44) 2 else 1)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        try {
            manager.cancel(notificationId)
            coordinator.update(kind, true, target.get(java.util.Calendar.HOUR_OF_DAY), target.get(java.util.Calendar.MINUTE))
            val work = WorkManager.getInstance(context)
            withTimeout(10_000) {
                work.getWorkInfosForUniqueWorkFlow(AzkarReminderCoordinator.canonicalName(kind))
                    .first { infos -> infos.any { it.state == WorkInfo.State.ENQUEUED } }
            }
            assertFalse("Reminder must not execute immediately instead of respecting the selected time", manager.activeNotifications.any { it.id == notificationId })
            val delivered = withTimeout(150_000) {
                while (true) {
                    val lastRun = settings.morningReminderLastRunFlow.first()
                    if (lastRun != null && lastRun >= target.timeInMillis - 1000 && manager.activeNotifications.any { it.id == notificationId }) break
                    delay(250)
                }
                settings.morningReminderLastRunFlow.first()!!
            }
            assertTrue(delivered >= target.timeInMillis - 1000)
            val name = AzkarReminderCoordinator.canonicalName(kind)
            val next = withTimeout(15_000) {
                work.getWorkInfosForUniqueWorkFlow(name).first { infos ->
                    infos.any { it.state == WorkInfo.State.ENQUEUED && it.generation > 0 }
                }.single { !it.state.isFinished }
            }
            val tomorrow = (target.clone() as java.util.Calendar).apply { add(java.util.Calendar.DATE, 1) }
            assertEquals("Must re-anchor to tomorrow's local clock", tomorrow.timeInMillis, next.nextScheduleTimeMillis)
            File(context.getExternalFilesDir(null), "audit-reminder-scheduled-delivery.txt").writeText(
                "PASS actual production coordinator -> persisted selected time -> unique periodic WorkManager/JobScheduler -> notification. target=${target.timeInMillis}; delivered=$delivered; latenessMs=${delivered-target.timeInMillis}\n")
        } finally {
            coordinator.update(kind, enabled, hour, minute)
            manager.cancel(notificationId)
        }
    }
    @Test fun scheduledAlarmActuallyReachesReceiverAndPostsNotification() = runBlocking {
        val settings = SettingsManager(context)
        val priorSound = settings.notificationSoundTypeFlow.first()
        val priorEnabled = settings.prayerNotificationsEnabledFlow.first()
        // The production receiver validates each alarm against the application's own ledger.
        // Run only on a clean QA install so replacing the schedule cannot displace real alarms.
        val ledger = context.getSharedPreferences("ihsan_prayer_alarm_ledger", Context.MODE_PRIVATE)
        check(ledger.getStringSet("alarm_ids", emptySet()).isNullOrEmpty()) { "Use a QA device without a prayer schedule" }
        val gateway = AndroidPrayerAlarmGateway(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val title = "اختبار موعد محلي ${System.nanoTime()}"
        try {
            check(manager.areNotificationsEnabled()) { "This test requires notifications to be allowed for the QA app" }
            settings.setPrayerNotificationsEnabled(true)
            settings.setNotificationSoundType("SILENT")
            val request = PrayerAlarmRequest(945817, PrayerName.DHUHR, PrayerAlarmKind.EXACT,
                System.currentTimeMillis() + 5000, title, "اختبار إشعار آلي؛ ليس موعد صلاة حقيقيًا")
            val result = gateway.replaceSchedule(PrayerSchedule(java.time.LocalDate.now().toEpochDay(),
                "Asia/Damascus", PrayerLocation(36.2, 37.1, "حلب"), title, PrayerSchedulePolicy(), listOf(request)))
            assertTrue(result.toString(), result is PrayerScheduleResult.Scheduled)
            assertFalse("This scenario requires an exact-alarm grant", (result as PrayerScheduleResult.Scheduled).usedInexactFallback)
            withTimeout(30_000) {
                while (manager.activeNotifications.none { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }) delay(250)
            }
            val posted = manager.activeNotifications.single { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }.notification
            assertNotNull(posted.contentIntent)
            assertTrue(posted.actions.any { it.title == "دعاء النداء" })
            assertNotNull(posted.getLargeIcon())
            File(context.getExternalFilesDir(null), "audit-alarm-delivery.txt").writeText(
                "PASS: AlarmManager → PrayerNotificationReceiver → active notification; API ${android.os.Build.VERSION.SDK_INT}; 5-second synthetic schedule\n"
            )
        } finally {
            gateway.cancelAll()
            manager.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }.forEach { manager.cancel(it.id) }
            settings.setNotificationSoundType(priorSound)
            settings.setPrayerNotificationsEnabled(priorEnabled)
        }
    }
    @Test fun realWorkManagerReminderPostsAndDisabledReminderDoesNotPost() = runBlocking {
        val settings = SettingsManager(context)
        val enabled = settings.morningReminderEnabledFlow.first()
        val hour = settings.morningReminderHourFlow.first()
        val minute = settings.morningReminderMinuteFlow.first()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val work = WorkManager.getInstance(context)
        val id = "MORNING".hashCode()
        suspend fun runWorker() {
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInputData(workDataOf(ReminderWorker.KEY_KIND to "MORNING")).build()
            work.enqueue(request)
            val finished = withTimeout(30_000) {
                work.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true }
            }
            assertEquals(WorkInfo.State.SUCCEEDED, finished!!.state)
        }
        try {
            settings.setMorningReminder(true, hour, minute)
            manager.cancel(id)
            runWorker()
            assertTrue(manager.activeNotifications.any { it.id == id })
            assertNotNull(settings.morningReminderLastRunFlow.first())
            val alert = manager.activeNotifications.single { it.id == id }.notification
            assertNotNull(alert.getLargeIcon())
            assertNotNull(alert.contentIntent)
            assertEquals(Notification.VISIBILITY_PRIVATE, alert.visibility)
            assertNotNull(alert.publicVersion)
            assertEquals(2, alert.actions.size)
            assertEquals(alert.contentIntent, alert.actions.first().actionIntent)
            alert.actions.last().actionIntent.send()
            val name = AzkarReminderCoordinator.canonicalName(
                AzkarReminderKind.MORNING
            ) + ".snooze"
            withTimeout(15_000) {
                work.getWorkInfosForUniqueWorkFlow(name).first { items ->
                    items.count { it.state == WorkInfo.State.ENQUEUED } == 1
                }
            }
            val coordinator = AzkarReminderCoordinator(context, settings)
            coordinator.update(AzkarReminderKind.MORNING, false, hour, minute)
            assertTrue(work.getWorkInfosForUniqueWorkFlow(name).first().all { it.state.isFinished })
            manager.cancel(id)
            settings.setMorningReminder(false, hour, minute)
            runWorker()
            assertFalse(manager.activeNotifications.any { it.id == id })
            File(context.getExternalFilesDir(null), "audit-reminder-delivery.txt").writeText("PASS: actual WorkManager worker delivery and disabled-setting suppression; API ${android.os.Build.VERSION.SDK_INT}\n")
        } finally {
            AzkarReminderCoordinator(context, settings)
                .update(AzkarReminderKind.MORNING, enabled, hour, minute)
            manager.cancel(id)
        }
    }
}

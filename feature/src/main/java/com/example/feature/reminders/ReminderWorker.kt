package com.example.feature.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.feature.azkar.data.local.SettingsManager
import kotlinx.coroutines.flow.first

class ReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val kind = inputData.getString(KEY_KIND)
            ?.let { raw -> AzkarReminderKind.entries.firstOrNull { it.name == raw } }
            ?: return Result.failure()
        val settings = SettingsManager(applicationContext)
        val enabled = settings.reminderEnabledFlow(kind.name, kind.defaultEnabled).first()
        if (!enabled) return Result.success() // A cancelled/running stale request must not notify.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.failure()
        }
        val content = ReminderContent.forKind(kind, dayIndex = (System.currentTimeMillis() / DAY_MILLIS).toInt())
        return try {
            showNotification(kind, content)
            settings.recordReminderRun(kind.name, System.currentTimeMillis())
            Result.success()
        } catch (_: SecurityException) {
            Result.failure()
        }
    }

    private fun showNotification(kind: AzkarReminderKind, content: ReminderContent.Message) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "تذكيرات الأذكار والدعاء", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "أذكار الصباح والمساء، والصلاة على النبي ﷺ، ولحظة الدعاء"
                }
            )
        }
        // Tapping the reminder opens the app (previously the notification had no action).
        val open = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            ?.let { PendingIntent.getActivity(applicationContext, kind.ordinal, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        manager.notify(
            kind.name.hashCode(),
            NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setContentTitle(content.title)
                .setContentText(content.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }

    companion object {
        const val KEY_KIND = "reminder_kind"
        private const val CHANNEL_ID = "azkar_reminders"
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}

/** Reminder wording. Every quoted text is an authentic narration with its source named. */
object ReminderContent {
    data class Message(val title: String, val text: String)

    private val salawat = listOf(
        "«مَن صلّى عليَّ صلاةً صلّى الله عليه بها عشرًا» — رواه مسلم",
        "«البخيلُ مَن ذُكِرتُ عنده فلم يُصلِّ عليَّ» — رواه الترمذي وقال: حسن صحيح",
        "اللهم صلِّ وسلِّم وبارك على نبينا محمد وعلى آله وصحبه أجمعين"
    )
    private val dua = listOf(
        "«الدعاء هو العبادة» — رواه أبو داود والترمذي. ادعُ الله الآن بما تحب.",
        "«ليس شيءٌ أكرمَ على الله من الدعاء» — رواه الترمذي وابن ماجه",
        "﴿وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ﴾ — غافر: ٦٠"
    )

    fun forKind(kind: AzkarReminderKind, dayIndex: Int): Message = when (kind) {
        AzkarReminderKind.MORNING -> Message("أذكار الصباح", "ابدأ صباحك بذكر الله")
        AzkarReminderKind.EVENING -> Message("أذكار المساء", "اختم مساءك بذكر الله")
        AzkarReminderKind.SALAWAT -> Message("الصلاة على النبي ﷺ", salawat[Math.floorMod(dayIndex, salawat.size)])
        AzkarReminderKind.DUA -> Message("لحظة دعاء", dua[Math.floorMod(dayIndex, dua.size)])
    }
}

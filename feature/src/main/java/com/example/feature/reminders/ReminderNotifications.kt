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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.feature.R
import java.time.LocalDate

internal val AzkarReminderKind.art: Int get() = when (this) {
    AzkarReminderKind.MORNING -> R.drawable.notice_morning
    AzkarReminderKind.EVENING -> R.drawable.notice_evening
    AzkarReminderKind.SALAWAT -> R.drawable.notice_salawat
    AzkarReminderKind.DUA -> R.drawable.notice_dua
}

internal val AzkarReminderKind.openLabel: Int get() = when (this) {
    AzkarReminderKind.MORNING, AzkarReminderKind.EVENING -> R.string.notice_continue
    AzkarReminderKind.SALAWAT -> R.string.notice_salawat_action
    AzkarReminderKind.DUA -> R.string.notice_dua_action
}

object ReminderNotifications {
    internal val quietMessages = kotlinx.coroutines.flow.MutableSharedFlow<Pair<AzkarReminderKind, ReminderMessage>>(
        extraBufferCapacity = 1, onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )

    const val OPEN = "com.ihsan.app.OPEN_REMINDER"
    const val TARGET = "reminder_target"
    const val DUA_ID = "reminder_dua"
    private const val LEGACY = "azkar_reminders"
    private const val PREVIEW_ID = 739041

    fun open(context: Context, id: Int, target: ReminderTarget, duaId: Long? = null): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.action = OPEN
        launch.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        launch.putExtra(TARGET, target.name).putExtra(DUA_ID, duaId ?: -1L)
        return PendingIntent.getActivity(context, id, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun allowed(context: Context) =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context,
            Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    internal fun channelId(style: ReminderStyle) = when (style) {
        ReminderStyle.STANDARD -> LEGACY
        ReminderStyle.PROMINENT -> "ihsan_reminders_prominent"
        ReminderStyle.QUIET -> "ihsan_reminders_quiet"
    }

    // Never route around a channel that the user has explicitly disabled.
    internal fun blockedChannel(context: Context, style: ReminderStyle): String? {
        if (Build.VERSION.SDK_INT < 26) return null
        val manager = context.getSystemService(NotificationManager::class.java)
        return listOf(LEGACY, channelId(style)).firstOrNull {
            manager.getNotificationChannel(it)?.importance == NotificationManager.IMPORTANCE_NONE
        }
    }

    internal fun ensureChannel(context: Context, style: ReminderStyle) {
        if (Build.VERSION.SDK_INT < 26) return
        val (name, importance) = when (style) {
            ReminderStyle.STANDARD -> R.string.notice_standard_channel to NotificationManager.IMPORTANCE_DEFAULT
            ReminderStyle.PROMINENT -> R.string.notice_prominent_channel to NotificationManager.IMPORTANCE_HIGH
            ReminderStyle.QUIET -> R.string.notice_quiet_channel to NotificationManager.IMPORTANCE_LOW
        }
        val channel = NotificationChannel(channelId(style), context.getString(name), importance)
        if (style == ReminderStyle.QUIET) channel.setSound(null, null)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    internal fun decorate(context: Context, builder: NotificationCompat.Builder, channel: String, art: Int) {
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_ihsan_notice)
            .setContentTitle(context.getString(R.string.notice_private))
            .build()
        builder.setSmallIcon(R.drawable.ic_ihsan_notice)
            .setColor(0xff096653.toInt())
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
        ContextCompat.getDrawable(context, art)?.let { builder.setLargeIcon(it.toBitmap(144, 144)) }
    }

    internal fun post(
        context: Context, kind: AzkarReminderKind, style: ReminderStyle,
        message: ReminderMessage, preview: Boolean = false, snoozed: Boolean = false
    ): Boolean {
        if (!allowed(context) || blockedChannel(context, style) != null) return false
        ensureChannel(context, style)
        val id = if (preview) PREVIEW_ID else kind.name.hashCode()
        val channel = channelId(style)
        val launch = open(context, id, message.target, message.duaId) ?: return false
        val builder = NotificationCompat.Builder(context, channel)
            .setContentTitle(if (preview) context.getString(R.string.notice_sample, message.title) else message.title)
            .setContentText(message.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.body))
            .setContentIntent(launch)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(!preview)
            .addAction(0, context.getString(kind.openLabel), launch)
        decorate(context, builder, channel, kind.art)
        when (style) {
            ReminderStyle.PROMINENT -> builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            ReminderStyle.QUIET -> builder.setSilent(true).setPriority(NotificationCompat.PRIORITY_LOW)
            ReminderStyle.STANDARD -> builder.setPriority(NotificationCompat.PRIORITY_DEFAULT)
        }
        if (preview) builder.setTimeoutAfter(60_000L)
        else if (!snoozed) {
            val pause = kind == AzkarReminderKind.SALAWAT
            val intent = Intent(context, ReminderActionReceiver::class.java)
                .putExtra(ReminderWorker.KEY_KIND, kind.name)
                .putExtra(ReminderWorker.KEY_DAY, LocalDate.now().toEpochDay())
            val action = PendingIntent.getBroadcast(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            builder.addAction(0, context.getString(if (pause) R.string.notice_pause else R.string.notice_later), action)
        }
        return try {
            context.getSystemService(NotificationManager::class.java).notify(id, builder.build())
            if (!preview && style == ReminderStyle.QUIET) quietMessages.tryEmit(kind to message)
            true
        } catch (_: SecurityException) { false }
    }
}

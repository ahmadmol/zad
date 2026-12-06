package com.example.feature.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/**
 * Short, in-app feedback for user actions ("copied", "could not open the source", ...).
 *
 * Feedback is shown as a Toast on the main thread. It used to be posted to the notification
 * shade, which piled up one notification per tap and showed nothing at all when the
 * notification permission was denied. Real alerts (adhan, reminders) use their own channels.
 */
object UserMessageNotifier {

    const val CHANNEL_ID = "ihsan_app_messages"
    private const val CHANNEL_NAME = "رسائل التطبيق"

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var current: Toast? = null

    /** Kept for installs that already own the channel; no new messages are posted to it. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW).apply {
                description = "رسائل قصيرة من التطبيق"
            }
        )
    }

    @Suppress("UNUSED_PARAMETER")
    fun notify(
        context: Context,
        message: String,
        title: String = ""
    ) {
        if (message.isBlank()) return
        val appContext = context.applicationContext
        val show = {
            runCatching {
                // Replace rather than queue: rapid taps should show the latest result, not a backlog.
                current?.cancel()
                current = Toast.makeText(appContext, message, Toast.LENGTH_SHORT).also(Toast::show)
            }
            Unit
        }
        if (Looper.myLooper() == Looper.getMainLooper()) show() else mainHandler.post(show)
    }
}

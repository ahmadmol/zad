package com.example.feature.prayer.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.feature.azkar.data.local.SettingsManager
import com.example.feature.core.preferences.UserPreferences
import com.example.feature.prayer.data.scheduler.AndroidPrayerAlarmGateway
import com.example.feature.prayer.domain.model.ManualPrayerStatus
import com.example.feature.prayer.domain.model.PrayerAlarmKind
import com.example.feature.prayer.domain.model.PrayerAlarmRequest
import com.example.feature.prayer.domain.model.PrayerName
import com.example.feature.prayer.domain.repository.ManualPrayerLogRepository
import com.example.feature.prayer.domain.scheduler.PrayerAlarmDeliveryPolicy
import com.example.feature.prayer.domain.scheduler.PrayerAlarmDeliveryPolicy.DeliveryDecision
import com.example.feature.prayer.util.AdhanNotificationChannelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.time.LocalDate

class PrayerNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarm = intent.readPrayerAlarm() ?: return
        val pendingResult = goAsync()

        val settingsManager = SettingsManager(context)
        val gateway = AndroidPrayerAlarmGateway(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (PrayerAlarmDeliveryPolicy.decide(alarm.triggerEpochMillis, System.currentTimeMillis())) {
                    is DeliveryDecision.Rearm -> {
                        gateway.rearmFutureAlarm(alarm)
                        return@launch
                    }
                    DeliveryDecision.Drop -> return@launch
                    DeliveryDecision.Deliver -> Unit
                }
                if (!settingsManager.prayerNotificationsEnabledFlow.first()) return@launch
                if (alarm.kind == PrayerAlarmKind.EXACT &&
                    settingsManager.prayerNotificationModesFlow.first().isMuted(alarm.prayerName)
                ) return@launch
                val previous = alarm.previousPrayer
                val previousDate = alarm.previousPrayerDateEpochDay
                if (alarm.kind == PrayerAlarmKind.PRE_PRAYER && previous != null && previousDate != null) {
                    val log = GlobalContext.getOrNull()?.get<ManualPrayerLogRepository>()
                    val status = log?.observeDay(LocalDate.ofEpochDay(previousDate))?.first()?.logs?.get(previous)
                    if (status == ManualPrayerStatus.PERFORMED || status == ManualPrayerStatus.LATE) return@launch
                }
                val preferredSound = settingsManager.notificationSoundTypeFlow.first()
                val earlyAdhan = alarm.kind == PrayerAlarmKind.PRE_PRAYER && settingsManager.adhanAtReminderFlow.first()
                val now = System.currentTimeMillis()
                if (PrayerAlarmDeliveryPolicy.isExpiredReminder(alarm, now) ||
                    !PrayerAlarmDeliveryPolicy.shouldDeliver(alarm.triggerEpochMillis, now) ||
                    !gateway.claimDelivery(alarm, now)
                ) return@launch
                val requestedSound = PrayerAlarmDeliveryPolicy.soundType(alarm, now, preferredSound, earlyAdhan)
                val soundType = if (PrayerAlarmDeliveryPolicy.isAdhan(requestedSound) && !gateway.claimAdhan(alarm, now)) {
                    "NOTICE"
                } else requestedSound
                val customAdhanUri = if (soundType == "DEFAULT_ATHAN") {
                    UserPreferences(context).adhanSoundUri.first()
                } else null
                AdhanNotificationChannelFactory.showNotification(
                    context = context,
                    title = alarm.title,
                    message = alarm.message,
                    soundType = soundType,
                    customAdhanUri = customAdhanUri,
                    notificationId = alarm.stableId,
                    showAdhanDua = alarm.kind == PrayerAlarmKind.EXACT && alarm.prayerName.isNotifiable
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.e("PrayerNotificationReceiver", "Unable to deliver prayer notification", failure)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

internal fun Intent.putPrayerAlarm(alarm: PrayerAlarmRequest): Intent = apply {
    putExtra("title", alarm.title)
    putExtra("message", alarm.message)
    putExtra("alarm_id", alarm.stableId)
    putExtra("trigger_epoch", alarm.triggerEpochMillis)
    putExtra("kind", alarm.kind.name)
    putExtra("prayer", alarm.prayerName.name)
    putExtra("prayer_epoch", alarm.prayerEpochMillis)
    alarm.prayerDateEpochDay?.let { putExtra("prayer_day", it) }
    alarm.previousPrayer?.let { putExtra("previous_prayer", it.name) }
    alarm.previousPrayerDateEpochDay?.let { putExtra("previous_day", it) }
}

private fun Intent.readPrayerAlarm(): PrayerAlarmRequest? {
    val kind = PrayerAlarmKind.entries.firstOrNull { it.name == getStringExtra("kind") } ?: return null
    val prayer = PrayerName.entries.firstOrNull { it.name == getStringExtra("prayer") } ?: return null
    val trigger = getLongExtra("trigger_epoch", 0L)
    return PrayerAlarmRequest(
        stableId = getIntExtra("alarm_id", 0),
        prayerName = prayer,
        kind = kind,
        triggerEpochMillis = trigger,
        title = getStringExtra("title") ?: return null,
        message = getStringExtra("message").orEmpty(),
        previousPrayer = PrayerName.entries.firstOrNull { it.name == getStringExtra("previous_prayer") },
        previousPrayerDateEpochDay = getLongExtra("previous_day", Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE },
        prayerEpochMillis = getLongExtra("prayer_epoch", trigger),
        prayerDateEpochDay = getLongExtra("prayer_day", Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE }
    )
}

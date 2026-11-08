package com.example.feature.core.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

object CurrentDateProvider {

    /**
     * Emits the current [LocalDate] whenever:
     * - The date transitions across midnight (scheduled accurately without 1-second polling)
     * - The device timezone changes (ACTION_TIMEZONE_CHANGED)
     * - The device date/time changes (ACTION_DATE_CHANGED, ACTION_TIME_CHANGED)
     * - The lifecycle resumes (if a [lifecycle] is provided)
     */
    fun observeCurrentDate(
        context: Context,
        lifecycle: Lifecycle? = null
    ): Flow<LocalDate> = callbackFlow {
        var lastEmittedDate = LocalDate.now()
        trySend(lastEmittedDate)

        fun checkAndEmit() {
            val now = LocalDate.now()
            if (now != lastEmittedDate) {
                lastEmittedDate = now
                trySend(now)
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                checkAndEmit()
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        context.registerReceiver(receiver, filter)

        val lifecycleObserver = lifecycle?.let { lc ->
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    checkAndEmit()
                }
            }.also { observer ->
                lc.addObserver(observer)
            }
        }

        // Accurately delay until next midnight without continuous polling
        val midnightJob = launch {
            while (isActive) {
                val now = ZonedDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                val delayMillis = Duration.between(now, nextMidnight).toMillis() + 100L
                delay(delayMillis.coerceAtLeast(1_000L))
                checkAndEmit()
            }
        }

        awaitClose {
            midnightJob.cancel()
            lifecycleObserver?.let { lifecycle.removeObserver(it) }
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
}

@Composable
fun rememberCurrentDate(): State<LocalDate> {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val dateFlow = remember(context, lifecycle) {
        CurrentDateProvider.observeCurrentDate(context, lifecycle)
    }
    return dateFlow.collectAsStateWithLifecycle(
        initialValue = LocalDate.now(),
        lifecycle = lifecycle
    )
}

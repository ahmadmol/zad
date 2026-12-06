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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import java.time.Clock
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
        lifecycle: Lifecycle? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): Flow<LocalDate> = callbackFlow {
        var lastEmittedDate = LocalDate.now(clock)
        trySend(lastEmittedDate)

        fun checkAndEmit() {
            val now = LocalDate.now(clock)
            if (now != lastEmittedDate) {
                lastEmittedDate = now
                trySend(now)
            }
        }

        val deadline = MidnightDeadline(clock)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_DATE_CHANGED -> deadline.onClockChanged()
                }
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
                    deadline.onClockChanged()
                    checkAndEmit()
                }
            }.also { observer ->
                lc.addObserver(observer)
            }
        }

        // One wait, recomputed after a clock or zone change. Cancelled with the flow.
        val midnightJob = launch {
            while (isActive) {
                deadline.awaitNextMidnight()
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

/**
 * Waits until the next local midnight. A clock or zone change aborts the current wait
 * and computes the deadline again from the injected clock.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class MidnightDeadline(
    private val clock: Clock
) {
    private val disruptions = Channel<Unit>(Channel.CONFLATED)

    fun onClockChanged() {
        disruptions.trySend(Unit)
    }

    suspend fun awaitNextMidnight() {
        while (currentCoroutineContext().isActive) {
            val wait = millisUntilNextMidnight(ZonedDateTime.now(clock))
            val disrupted = select<Boolean> {
                disruptions.onReceive { true }
                onTimeout(wait) { false }
            }
            if (!disrupted) return
        }
    }
}

internal fun millisUntilNextMidnight(now: ZonedDateTime): Long {
    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return (Duration.between(now, nextMidnight).toMillis() + 100L).coerceAtLeast(1_000L)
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

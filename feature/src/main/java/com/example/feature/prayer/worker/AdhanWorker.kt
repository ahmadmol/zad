package com.example.feature.prayer.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.feature.prayer.domain.model.PrayerReconciliationReason
import com.example.feature.prayer.domain.usecase.ReconcilePrayerScheduleUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Periodic worker that reconciles prayer alarms through the shared use case.
 * Stale named work requests from older versions have no verified trigger time.
 */
class AdhanWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams), KoinComponent {

    private val reconcileUseCase: ReconcilePrayerScheduleUseCase by inject()

    override suspend fun doWork(): Result {
        return try { performWork() }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { Result.retry() }
    }

    private suspend fun performWork(): Result {
        val prayerName = inputData.getString("prayer_name")

        if (prayerName != null) return Result.success()
        return when (reconcileUseCase(PrayerReconciliationReason.ApplicationStart)) {
            is com.example.feature.prayer.domain.model.PrayerScheduleResult.Failed -> Result.retry()
            else -> Result.success()
        }
    }
}

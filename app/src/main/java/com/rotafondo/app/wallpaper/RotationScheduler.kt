package com.rotafondo.app.wallpaper

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.rotafondo.app.data.AppSettings
import java.util.concurrent.TimeUnit

object RotationScheduler {

    private const val WORK_NAME = "rotafondo_rotation"

    fun sync(context: Context, settings: AppSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.rotationEnabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val minutes = settings.intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<RotationWorker>(minutes, TimeUnit.MINUTES)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

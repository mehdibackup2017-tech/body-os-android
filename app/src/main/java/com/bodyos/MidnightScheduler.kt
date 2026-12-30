package com.bodyos

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.glance.appwidget.updateAll
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

class MidnightWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        runBlocking {
            com.bodyos.data.BodyRepository(applicationContext).update { it }
            com.bodyos.widget.BodyOsWidget().updateAll(applicationContext)
            com.bodyos.widget.BodyOsMediumWidget().updateAll(applicationContext)
            com.bodyos.widget.BodyOsLargeWidget().updateAll(applicationContext)
        }
        MidnightScheduler.schedule(applicationContext)
        return Result.success()
    }
}

object MidnightScheduler {
    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        val next = now.toLocalDate().plusDays(1).atTime(LocalTime.MIDNIGHT)
        val delay = Duration.between(now, next).toMillis().coerceAtLeast(1)
        val request = OneTimeWorkRequestBuilder<MidnightWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "body-os-midnight",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

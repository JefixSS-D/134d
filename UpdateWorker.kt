package com.example.schoolwidget.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.schoolwidget.data.BusRepository
import com.example.schoolwidget.data.Prefs
import java.util.concurrent.TimeUnit

class UpdateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        Prefs.setBusText(c, BusRepository.load(c).toText())
        WidgetRenderer.updateAll(c)
        return Result.success()
    }

    companion object {
        private const val PERIODIC = "school_widget_periodic"
        private const val NOW = "school_widget_now"

        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<UpdateWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(c)
                .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun runNow(c: Context) {
            WorkManager.getInstance(c).enqueueUniqueWork(
                NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<UpdateWorker>().build()
            )
        }

        fun cancel(c: Context) = WorkManager.getInstance(c).cancelUniqueWork(PERIODIC)
    }
}

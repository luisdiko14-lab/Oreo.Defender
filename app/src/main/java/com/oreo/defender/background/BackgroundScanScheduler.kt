package com.oreo.defender.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BackgroundScanScheduler {
    const val UNIQUE_WORK_NAME = "oreo_defender_daily_scan"
    const val INITIAL_WORK_NAME = "oreo_defender_initial_scan"

    private fun networkConstraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enable(context: Context) {
        val periodic = PeriodicWorkRequestBuilder<BackgroundScanWorker>(
            24, TimeUnit.HOURS
        )
            .setConstraints(networkConstraints())
            .addTag(UNIQUE_WORK_NAME)
            .build()

        val immediate = OneTimeWorkRequestBuilder<BackgroundScanWorker>()
            .setConstraints(networkConstraints())
            .addTag(INITIAL_WORK_NAME)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
        WorkManager.getInstance(context).enqueueUniqueWork(
            INITIAL_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            immediate
        )
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", true).apply()
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<BackgroundScanWorker>()
            .setConstraints(networkConstraints())
            .addTag(INITIAL_WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(INITIAL_WORK_NAME)
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", false).apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .getBoolean("enabled", false)
}

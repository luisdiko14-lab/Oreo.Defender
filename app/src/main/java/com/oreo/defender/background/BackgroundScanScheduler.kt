package com.oreo.defender.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BackgroundScanScheduler {
    const val UNIQUE_WORK_NAME = "oreo_defender_daily_scan"

    fun enable(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<BackgroundScanWorker>(
            24, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .addTag(UNIQUE_WORK_NAME)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", true).apply()
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", false).apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("oreo_background", Context.MODE_PRIVATE)
            .getBoolean("enabled", false)
}

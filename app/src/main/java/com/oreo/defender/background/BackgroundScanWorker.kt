package com.oreo.defender.background

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.oreo.defender.scanner.FileScanner
import java.text.DateFormat
import java.util.Date

class BackgroundScanWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(
            "oreo_background", Context.MODE_PRIVATE
        )
        val targets = prefs.getStringSet("targets", emptySet()).orEmpty().toList()
        if (targets.isEmpty()) {
            saveHistory("BACKGROUND: No saved scan targets. Select files in the app first.")
            return Result.success()
        }

        val scanner = FileScanner(applicationContext.contentResolver)
        var checked = 0
        var errors = 0
        val findings = mutableListOf<String>()

        for (rawUri in targets) {
            if (isStopped) return Result.retry()
            try {
                val uri = Uri.parse(rawUri)
                val name = prefs.getString("name:$rawUri", "Saved file") ?: "Saved file"
                val finding = scanner.scan(uri, name)
                checked++
                if (finding.status == "ERROR") errors++
                findings += "${finding.status}: ${finding.displayName} — ${finding.detail}"
            } catch (security: SecurityException) {
                errors++
                findings += "ERROR: A saved file permission is no longer available."
            } catch (failure: Exception) {
                errors++
                findings += "ERROR: A saved file could not be scanned."
            }
        }

        findings.forEach { saveHistory("BACKGROUND: $it") }
        val summary = "Checked $checked saved file(s); $errors error(s)."
        saveHistory("BACKGROUND: $summary")
        postNotification(summary)
        return Result.success()
    }

    private fun saveHistory(line: String) {
        val prefs = applicationContext.getSharedPreferences("scan_history", Context.MODE_PRIVATE)
        val old = prefs.getString("items", "").orEmpty()
        val timestamp = DateFormat.getDateTimeInstance().format(Date())
        prefs.edit().putString("items", "[$timestamp] $line\n$old".take(12000)).apply()
    }

    private fun postNotification(message: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        val channelId = "oreo_background_scans"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Background scan results",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(applicationContext, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(applicationContext)
        }.setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Oreo Defender background scan")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(
                "$message A result of NO MATCH is not proof that a file is safe."
            ))
            .setAutoCancel(true)
            .build()
        manager.notify(2201, notification)
    }
}

package com.oreo.defender

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.oreo.defender.background.BackgroundScanScheduler
import com.oreo.defender.scanner.FileScanner
import com.oreo.defender.scanner.ScanFinding
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private val pickerRequest = 4101
    private val notificationRequest = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildDashboard()
    }

    private fun buildDashboard() {
        val scroll = ScrollView(this).apply { setBackgroundColor(0xFF050505.toInt()) }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 34, 28, 28)
        }
        scroll.addView(content)
        setContentView(scroll)

        text("OREO DEFENDER", 13, 0xFFBDBDBD.toInt(), true)
        text("Your security,\nunder control.", 32, 0xFFFFFFFF.toInt(), true)
        text("ANDROID SECURITY • VERSION 0.2.0", 11, 0xFF858585.toInt(), false)

        val shield = TextView(this).apply {
            text = "◈"
            textSize = 76f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 24, 0, 12)
        }
        content.addView(shield, matchWrap())

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(0xFF171717.toInt())
        }
        content.addView(panel, matchWrap())
        panel.addView(TextView(this).apply {
            text = "PROTECTION STATUS"
            textSize = 12f
            setTextColor(0xFFAAAAAA.toInt())
        })
        status = TextView(this).apply {
            text = "Ready to scan selected files"
            textSize = 19f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 12, 0, 8)
        }
        panel.addView(status)
        panel.addView(TextView(this).apply {
            text = "A missing signature match is not a clean bill of health."
            textSize = 13f
            setTextColor(0xFFAAAAAA.toInt())
        })

        val targets = savedTargets().size
        text("SAVED BACKGROUND SCAN TARGETS: $targets", 12, 0xFFBDBDBD.toInt(), true)
        text(
            if (BackgroundScanScheduler.isEnabled(this))
                "Daily background scans are enabled."
            else "Daily background scans are disabled.",
            13, 0xFFAAAAAA.toInt(), false
        )

        button("SCAN SELECTED FILES") { openPicker() }
        button("ENABLE DAILY BACKGROUND SCANS") { enableBackgroundScans() }
        button("RUN BACKGROUND SCAN NOW") {
            if (savedTargets().isEmpty()) {
                status.text = "Select files first."
            } else {
                BackgroundScanScheduler.runNow(this)
                status.text = "Background scan queued."
            }
        }
        button("DISABLE BACKGROUND SCANS") {
            BackgroundScanScheduler.disable(this)
            buildDashboard()
        }
        button("SCAN HISTORY") { showHistory() }
        button("ABOUT & LIMITATIONS") { showAbout() }
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) {
        content.addView(TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 8)
        }, matchWrap())
    }

    private fun button(label: String, action: () -> Unit) {
        val view = Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(0xFF050505.toInt())
            setBackgroundColor(0xFFFFFFFF.toInt())
            setOnClickListener { action() }
        }
        content.addView(view, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 })
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun openPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, pickerRequest)
    }

    @Deprecated("Uses platform document picker for Android 12+ compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickerRequest || resultCode != RESULT_OK || data == null) return

        val uris = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
        }
        data.data?.let { if (uris.isEmpty()) uris.add(it) }
        if (uris.isEmpty()) return

        saveBackgroundTargets(uris, data.flags)
        status.text = "Scanning ${uris.size} selected file(s)…"
        executor.execute {
            val scanner = FileScanner(contentResolver)
            val findings = uris.mapIndexed { index, uri ->
                val name = queryDisplayName(uri) ?: "Selected file ${index + 1}"
                runCatching { scanner.scan(uri, name) }.getOrElse {
                    ScanFinding(name, "", "ERROR", it.message ?: "Scan failed")
                }
            }
            runOnUiThread { showResults(findings) }
        }
    }

    private fun saveBackgroundTargets(uris: List<Uri>, flags: Int) {
        val prefs = getSharedPreferences("oreo_background", MODE_PRIVATE)
        val saved = prefs.getStringSet("targets", emptySet()).orEmpty().toMutableSet()
        uris.forEach { uri ->
            try {
                val grantFlags = flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
                if (grantFlags != 0) contentResolver.takePersistableUriPermission(uri, grantFlags)
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable grants.
            } catch (_: IllegalArgumentException) {
                // Provider did not return a persistable document URI.
            }
            val key = uri.toString()
            saved.add(key)
            prefs.edit().putString("name:$key", queryDisplayName(uri) ?: "Saved file").apply()
        }
        prefs.edit().putStringSet("targets", saved).apply()
    }

    private fun savedTargets(): Set<String> =
        getSharedPreferences("oreo_background", MODE_PRIVATE)
            .getStringSet("targets", emptySet()).orEmpty()

    private fun enableBackgroundScans() {
        if (savedTargets().isEmpty()) {
            status.text = "Select files first so Oreo Defender knows what to scan."
            return
        }
        BackgroundScanScheduler.enable(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), notificationRequest)
        }
        buildDashboard()
    }

    private fun queryDisplayName(uri: Uri): String? =
        contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    private fun showResults(findings: List<ScanFinding>) {
        content.removeAllViews()
        text("SCAN RESULTS", 25, 0xFFFFFFFF.toInt(), true)
        text("Files checked: ${findings.size}", 14, 0xFFAAAAAA.toInt(), false)
        findings.forEach { finding ->
            text("${finding.status} • ${finding.displayName}", 16, 0xFFFFFFFF.toInt(), true)
            text(finding.detail, 12, 0xFFAAAAAA.toInt(), false)
            if (finding.sha256.isNotBlank()) {
                text("SHA-256: ${finding.sha256}", 10, 0xFF777777.toInt(), false)
            }
            appendHistory("${finding.status}: ${finding.displayName}")
        }
        button("BACK TO DASHBOARD") { buildDashboard() }
    }

    private fun appendHistory(line: String) {
        val prefs = getSharedPreferences("scan_history", MODE_PRIVATE)
        val old = prefs.getString("items", "").orEmpty()
        val timestamp = DateFormat.getDateTimeInstance().format(Date())
        prefs.edit().putString("items", "[$timestamp] $line\n$old".take(12000)).apply()
    }

    private fun showHistory() {
        val history = getSharedPreferences("scan_history", MODE_PRIVATE)
            .getString("items", "").orEmpty()
        content.removeAllViews()
        text("SCAN HISTORY", 25, 0xFFFFFFFF.toInt(), true)
        text(if (history.isBlank()) "No scans recorded yet." else history, 13, 0xFFCCCCCC.toInt(), false)
        button("BACK") { buildDashboard() }
    }

    private fun showAbout() {
        content.removeAllViews()
        text("ABOUT OREO DEFENDER", 24, 0xFFFFFFFF.toInt(), true)
        text(
            "This build scans files selected through Android's document picker using SHA-256. " +
                "The local signature set is currently empty, so NO MATCH is not proof of safety. " +
                "Daily background scans can re-check saved file selections while the app is closed. " +
                "Android may defer their execution to preserve battery. Full-device scanning, " +
                "cloud reputation, heuristic malware classification, live filesystem monitoring, " +
                "and guaranteed malware removal are not implemented yet.",
            14, 0xFFCCCCCC.toInt(), false
        )
        button("BACK") { buildDashboard() }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}

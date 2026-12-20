# Oreo Defender

Native Android security app built with Kotlin + Java.

- Package: `com.oreo.defender`
- Minimum Android: Android 12 (API 31)
- Build: GitHub Actions
- Distribution: debug APK artifacts; tagged test releases

## Implemented in the current prototype

- Android Gradle project foundation (Java 17, Kotlin, Android Gradle Plugin).
- Monochrome black dashboard.
- Android Storage Access Framework document picker.
- SHA-256 file hashing implemented in Java and called from Kotlin.
- Immediate scan results and local scan history.
- User-selected file targets can be saved with persistable document-provider access where supported.
- Opt-in daily background scan using AndroidX WorkManager.
- Background work is persisted by WorkManager and can be rescheduled after app/device restarts.
- Background scanning requires network connectivity (current online-mode scheduling gate).
- Background scan result notifications when Android notification permission is granted.
- User controls to enable or disable scheduled background scans.
- A manual Run Background Scan Now action queues an immediate background worker run.
- Least-privilege manifest: no broad file access, accessibility, overlay, VPN, package-wide visibility or device-admin permission requested.

## Background execution details

The app does **not** run an invisible always-on process. It schedules a daily WorkManager job, which Android runs when system constraints and battery policy allow. WorkManager persists scheduled work across app restarts and device reboots. Android may delay execution due to Doze, battery saver, network availability, or manufacturer restrictions.

Only files the user selected and whose URI permissions remain valid are scanned. This is scheduled re-scanning, not real-time filesystem monitoring. The app does not inspect other apps' private data.

## Detection status and limitations

**This is an early prototype, not a complete antivirus product.**

The local hash signature set is currently empty. A result of **NO MATCH** means only that the current local signature set did not identify the hash; it does **not** mean that the file is safe. There is no populated malware signature feed, validated heuristic engine, behavior detection engine, cloud reputation API, phishing service, live file monitoring, VPN protection, quarantine, or guaranteed malware removal yet.

Background scans currently repeat SHA-256 checks on user-selected files. The worker records scan outcomes and can show a notification, but it cannot identify unknown malware without a trusted detection engine and current intelligence data.

## Permission and privacy policy

Permissions are added only when a real feature needs them. The current prototype uses internet/network state and notification permissions. Broad storage access, package-wide visibility, install packages, overlays, exact alarms, battery exemption, accessibility, notification listener, VPN consent and device-admin activation are not requested.

Device Owner provisioning is enterprise managed-device setup, not a normal permission prompt. Accessibility and notification-listener services will not be used as generic antivirus surveillance mechanisms.

## Build

Workflow: `.github/workflows/android-ci.yml`

The workflow installs Android SDK platform 35/build tools 35.0.0, then runs:

```bash
gradle --no-daemon assembleDebug
```

It uploads the debug APK as an Actions artifact. A tag such as `v0.2.0` publishes the debug APK to GitHub Releases. Production distribution requires secure release signing, tests, dependency review, and security validation.

## Remaining implementation milestones

1. Populate a signed, versioned malware hash/signature feed and implement safe update verification.
2. Add APK parsing and tested heuristic checks with explainable findings.
3. Implement quarantine using app-private storage, integrity checks, restore and delete.
4. Add app inventory and permission-risk analysis within Android package visibility rules.
5. Add cloud reputation and phishing checks using a real backend/API.
6. Implement user-approved VPN network filtering.
7. Build a tested behavior-monitoring approach that respects Android sandbox boundaries.
8. Add biometric app lock, 3D shield/mascot UI, widgets, localization and accessibility testing.
9. Add automated unit/instrumentation tests and signed production release.

Repository: https://github.com/luisdiko14-lab/Oreo.Defender

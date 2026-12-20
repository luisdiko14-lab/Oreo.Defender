# Oreo Defender

A native Android security application built with **Kotlin + Java**.

- **Package:** `com.oreo.defender`
- **Minimum Android:** Android 12 (API 31)
- **UI direction:** monochrome black-and-white, premium 3D-inspired design
- **Build:** GitHub Actions
- **Distribution:** installable debug APK artifacts and tagged GitHub Releases during early development

## Current implementation

- Android Gradle project foundation (Java 17, Kotlin, Android Gradle Plugin).
- Dark monochrome dashboard.
- Android document-picker integration for user-selected files.
- SHA-256 hashing implemented in Java and called from Kotlin.
- Scan result display and basic local scan history.
- Least-privilege manifest for the current prototype.
- GitHub Actions workflow builds and uploads a debug APK; tags beginning with `v` publish that debug APK to GitHub Releases.

## Important security status

**This is an early prototype, not a complete antivirus product.**

The local hash signature set is currently empty. A result of **NO MATCH** means only that the current local signature set did not identify the hash; it does **not** mean the file is safe. No cloud reputation feed, heuristic malware classifier, behavior engine, real-time protection, VPN protection, quarantine, or guaranteed malware removal is implemented yet.

The current scanner reads only files the user explicitly selects through Android's Storage Access Framework. It does not inspect other apps' private data or silently scan the entire device.

## Android permission policy

Permissions are added only when their feature is implemented and the user has a clear reason to grant them. The prototype does not request broad storage access, package-wide visibility, accessibility access, notification-listener access, overlay access, VPN consent, or device-admin activation.

Device Owner provisioning is an enterprise-managed-device setup, not a normal runtime permission. Accessibility and notification-listener services will not be used as generic antivirus surveillance mechanisms.

## Build

The GitHub Actions workflow at `.github/workflows/android-ci.yml` runs:

```bash
gradle --no-daemon assembleDebug
```

The installable debug APK is uploaded as a workflow artifact. A tag such as `v0.1.0` publishes the debug APK to GitHub Releases for testing. A production release needs a separately configured signing process and security review.

## Planned milestones

1. Signature database format, trusted updates, and scanner tests.
2. APK structure inspection and conservative heuristic rules.
3. Quarantine with integrity checks and explicit restore/delete actions.
4. Persistent scan history and security reports.
5. App inventory and permission-risk analysis within Android package visibility rules.
6. Opt-in scheduled scanning and notifications.
7. VPN-based network threat protection with explicit Android consent.
8. Cloud reputation service, phishing checks, and definition updates.
9. 3D shield and Oreo mascot UI, biometric lock, widgets, translations, and accessibility improvements.

## Repository

https://github.com/luisdiko14-lab/Oreo.Defender
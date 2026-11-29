<div align="center">

# FarmHisab

**Offline-first Android ledger for farm labor attendance, cash advances, and multi-month payroll (*Hisab*).**

[![Release](https://img.shields.io/badge/Release-v2.2-11382B?style=flat-square)](https://github.com/sakhanamit/FarmHisab/releases/tag/v2.2)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-1F5C46?style=flat-square&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-196F4E?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Room](https://img.shields.io/badge/Database-Room%20SQLite-C26D1F?style=flat-square)](https://developer.android.com/training/data-storage/room)

[**Download v2.2 APK (1.2 MB)**](https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk) &nbsp;•&nbsp; [**Live Project Page**](https://sakhanamit.github.io/FarmHisab/) &nbsp;•&nbsp; [**Source Code**](https://github.com/sakhanamit/FarmHisab)

</div>

---

## Why FarmHisab?

Managing farm labor across permanent staff and daily-wage workers shouldn't require spreadsheets or internet access in the field. **FarmHisab** keeps attendance, advances, and payroll calculations local on your device with instant WhatsApp and CSV reporting.

---

## Key Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Welcome &amp; Home</h3>
      <ul>
        <li>Fresh-install <strong>How FarmHisab Works</strong> guide &amp; thank-you note</li>
        <li>Live <strong>Present Today</strong> and <strong>Month Net Due</strong> metrics</li>
        <li>One-tap <strong>Quick Access</strong> tiles &amp; empty-crew onboarding</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Daily Attendance &amp; Advances</h3>
      <ul>
        <li>1-tap <code>P</code> (Full) / <code>½</code> (Half) / <code>A</code> (Absent) segmented controls</li>
        <li>Cash advance dialog with quick chips (<code>+₹100</code> to <code>+₹1000</code>)</li>
        <li>Filter by <strong>All Crew</strong>, <strong>Permanent</strong>, or <strong>Daily Wage</strong></li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Monthly Hisab &amp; Registers</h3>
      <ul>
        <li>Automatic pro-rata (Permanent) &amp; daily-wage salary math</li>
        <li>Per-worker day-by-day attendance &amp; advance register</li>
        <li>Direct <strong>WhatsApp</strong> balance sharing</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Per-Worker Reports (PDF &amp; Excel)</h3>
      <ul>
        <li>Select any worker from your crew and choose 1 or more months</li>
        <li><strong>Brief Summary</strong>: Total Present, Absent, Half Days &amp; Payments</li>
        <li><strong>Detailed Report</strong>: Summary + Absent dates, Half-Day dates &amp; Payments in ascending date order</li>
        <li>Export and share directly as <strong>PDF</strong> or <strong>Excel (CSV)</strong></li>
      </ul>
    </td>
  </tr>
</table>

---

## Reminders, Updates & Security

- **Daily Entry Reminder**: Inexact 7:00 PM notification reminder via `AlarmManager` + `NotificationChannel` (toggleable in the three-dot menu).
- **In-App Update Check**: Three-dot menu checks GitHub Releases over HTTPS against `BuildConfig.VERSION_NAME`.
- **Offline & Hardened**:
  - `android:allowBackup="false"` and `android:usesCleartextTraffic="false"`
  - `DailyReminderReceiver` is non-exported (`android:exported="false"`)
  - Parameterized Room DAO queries and `FLAG_IMMUTABLE` `PendingIntent`s

---

## Project Structure

```text
app/src/main/java/com/farm/hisab/
├── FarmDatabase.kt                  # Worker & DailyLog entities + Room DAO
├── FarmViewModel.kt                 # Reactive StateFlows & multi-month payroll math
├── DailyReminderReceiver.kt         # Daily 7 PM reminder receiver & scheduler
├── MainActivity.kt                  # Navigation, 3-dot update menu & scaffold
└── ui/
    ├── theme/Theme.kt               # Editorial palette & serif/sans typography
    ├── components/CommonComponents.kt # Reusable cards, pickers & dialogs
    └── screens/
        ├── WelcomeScreen.kt         # Launch welcome & thank-you screen
        ├── LandingScreen.kt         # Home overview & quick access
        ├── TodayScreen.kt           # Daily attendance & cash advances
        ├── HisabScreen.kt           # Monthly payroll ledger
        ├── CrewScreen.kt            # Worker directory
        ├── ReportsScreen.kt         # Multi-month charts, filters, sorting & CSV
        └── WorkerScreens.kt         # Per-worker register & multi-month report
```

---

## Build & Install

**Requirements:** Android Studio / JDK 17 • Android SDK (`minSdk = 26`, `targetSdk = 35`)

```bash
# Build signed release APK (also saved as FarmHisab-release.apk)
./gradlew assembleRelease

# Install onto a connected Android device
adb install -r FarmHisab-release.apk
```

---

## Release Notes (v2.2)

- **1-Page Compact PDF Reports**: Multi-column grid layout fits Detailed Reports (Absent dates, Half-Day dates, and Payments) on a single A4 page to minimize paper wastage.
- **Per-Worker Reports (PDF & Excel)**: Select a worker, choose months, pick **Brief Summary** or **Detailed Report**, and share as **PDF** or **Excel (CSV)**.
- **Fresh-Install Guide & Clean Start**: Starts with an empty crew list and guides new users with a 4-step **How FarmHisab Works** overview.

See [RELEASE_NOTES.md](RELEASE_NOTES.md) for full details.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose &amp; Room • <a href="https://sakhanamit.github.io/FarmHisab/">sakhanamit.github.io/FarmHisab</a></sub>
</div>

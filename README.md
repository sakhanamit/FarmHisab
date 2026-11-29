<div align="center">

# FarmHisab

**Offline-first Android ledger for farm labor attendance, cash advances, and multi-month payroll (*Hisab*).**

[![Release](https://img.shields.io/badge/Release-v2.1-11382B?style=flat-square)](https://github.com/sakhanamit/FarmHisab/releases/tag/v2.1)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-1F5C46?style=flat-square&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-196F4E?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Room](https://img.shields.io/badge/Database-Room%20SQLite-C26D1F?style=flat-square)](https://developer.android.com/training/data-storage/room)

[**Download v2.1 APK (1.2 MB)**](https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk) &nbsp;•&nbsp; [**Live Project Page**](https://sakhanamit.github.io/FarmHisab/) &nbsp;•&nbsp; [**Source Code**](https://github.com/sakhanamit/FarmHisab)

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
        <li>Warm launch <strong>Welcome</strong> screen with thank-you note</li>
        <li>Live <strong>Present Today</strong> and <strong>Month Net Due</strong> metrics</li>
        <li>One-tap <strong>Quick Access</strong> tiles &amp; active crew preview</li>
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
      <h3>Multi-Month Reports</h3>
      <ul>
        <li>12-month toggle grid &amp; quick presets (<code>1M</code>, <code>3M</code>, <code>6M</code>, <code>Year</code>)</li>
        <li><strong>Date-wise Logs</strong> &amp; <strong>By Worker</strong> views with <strong>Date / Attendance / Advance</strong> sorting</li>
        <li>Filter by <strong>Present</strong>, <strong>Half Day</strong>, <strong>Absent</strong>, or <strong>Payments</strong></li>
        <li>Wages vs. Advances bar chart &amp; <strong>Text / CSV</strong> export</li>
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

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose &amp; Room • <a href="https://sakhanamit.github.io/FarmHisab/">sakhanamit.github.io/FarmHisab</a></sub>
</div>

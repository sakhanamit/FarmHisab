<div align="center">

# FarmHisab

**Offline-first farm labor attendance, cash advance, and multi-month payroll ledger for Android.**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2026%2B)-11382B?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Version](https://img.shields.io/badge/Release-v2.1-1F5C46?style=for-the-badge)](https://github.com/sakhanamit/FarmHisab/releases/tag/v2.1)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-196F4E?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Database](https://img.shields.io/badge/Storage-Room%20SQLite-C26D1F?style=for-the-badge)](https://github.com/sakhanamit/FarmHisab)
[![Download APK](https://img.shields.io/badge/Download-v2.1%20APK%20(1.2%20MB)-15803D?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk)

</div>

---

## Overview

**FarmHisab** helps farm owners and supervisors track daily worker attendance, record cash advances on the spot, settle monthly *Hisab* (payroll), and generate date-wise multi-month reports — all offline with Room SQLite and daily entry reminder notifications.

---

## App Screens & Capabilities

| Tab / Screen | What It Does |
| :--- | :--- |
| **Welcome** | Launch welcome screen with a thank-you note, offline & reminder highlights, and one-tap entry. |
| **Home** | Editorial landing overview with live **Present Today** and **Month Net Due** metrics, quick-access tiles, and active crew preview. |
| **Today** | Mark daily attendance (`P` Full, `½` Half, `A` Absent) with segmented pills, log cash advances (`+₹100` to `+₹1000` quick chips), filter by **All Crew / Permanent / Daily Wage**, and jump to any date. |
| **Hisab** | Monthly payroll ledger showing **Net Balance Due**, **Gross Earned**, and **Advances Paid** across the farm, plus per-worker day counts and balances. |
| **Crew** | Searchable worker directory supporting **Permanent** (monthly salary) and **Daily Wage** workers with one-tap calling, editing, and removal. |
| **Reports** | **Multi-month report generator** with year switcher, 12-month toggle grid (`Jan`–`Dec`), quick presets (`This Month`, `Last 3M`, `Last 6M`, `Full Year`), **Wages vs. Advances** bar chart, **Attendance Breakdown** ratio bar, **Date-wise Logs / By Worker** views, entry filters (**All / Present / Half Day / Absent / Payments**), sorting by **Date / Attendance / Advance**, and **Share Report / Export CSV**. |
| **Worker Register & Report** | Tap any worker to view or edit their day-by-day monthly register, send their summary via **WhatsApp**, or generate an individual multi-month report. |
| **Menu & Reminders** | Three-dot overflow menu with **Check for App Update**, **Daily Reminder (7 PM)** toggle, and **Welcome & Thank You** shortcut. |

---

## Architecture

```text
app/src/main/java/com/farm/hisab/
├── FarmDatabase.kt                  # Room entities (Worker, DailyLog) & FarmDao
├── FarmViewModel.kt                 # StateFlows, payroll math, multi-month aggregation
├── DailyReminderReceiver.kt         # Daily 7 PM notification reminder & scheduler
├── MainActivity.kt                  # Navigation, 3-dot update menu, top-level Scaffold
└── ui/
    ├── theme/Theme.kt               # Editorial light palette & serif/sans typography
    ├── components/CommonComponents.kt # Cards, segmented controls, month pickers, dialogs
    └── screens/
        ├── WelcomeScreen.kt         # Launch welcome screen & thank-you note
        ├── LandingScreen.kt         # Home landing page & quick actions
        ├── TodayScreen.kt           # Daily attendance & cash advance entry
        ├── HisabScreen.kt           # Monthly payroll ledger
        ├── CrewScreen.kt            # Worker directory
        ├── ReportsScreen.kt         # Multi-month reports, filters, sorting & CSV
        └── WorkerScreens.kt         # WorkerRegisterScreen & WorkerReportScreen
```

---

## Build & Install

### Requirements
- Android Studio / JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)

### Build Release APK
```bash
./gradlew assembleRelease
```
The output APK is generated at `app/build/outputs/apk/release/app-release.apk` (also saved at `FarmHisab-release.apk`).

### Install on Connected Device
```bash
adb install -r FarmHisab-release.apk
```

---

<div align="center">
Made for simple, reliable farm payroll tracking • <a href="https://sakhanamit.github.io/FarmHisab/">Project Page</a>
</div>

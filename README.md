<div align="center">

# 🌾 FarmHisab

**Offline-first farm labor attendance, cash advance, and multi-month payroll ledger for Android.**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2026%2B)-0C3B2E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-196F4E?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Database](https://img.shields.io/badge/Storage-Room%20SQLite-D97706?style=for-the-badge)](https://github.com/sakhanamit/FarmHisab)
[![Download APK](https://img.shields.io/badge/Download-Release%20APK%20(1.2%20MB)-15803D?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk)

</div>

---

## ✨ Overview

**FarmHisab** helps farm owners and supervisors track daily worker attendance, record cash advances on the spot, settle monthly *Hisab* (payroll), and generate multi-month reports — all 100% offline with Room SQLite.

---

## 📱 App Screens & Capabilities

| Tab / Screen | What It Does |
| :--- | :--- |
| **Today** | Mark daily attendance (`P` Full, `½` Half, `A` Absent) with segmented pills, log cash advances (`+₹100` to `+₹1000` quick chips), filter by **All Crew / Permanent / Daily Wage**, and jump to any date. |
| **Hisab** | Monthly payroll ledger showing **Net Balance Due**, **Gross Earned**, and **Advances Paid** across the farm, plus per-worker day counts and balances. |
| **Crew** | Searchable worker directory supporting **Permanent** (monthly salary) and **Daily Wage** workers with one-tap calling, editing, and removal. |
| **Reports** | **Multi-month report generator** with year switcher, 12-month toggle grid (`Jan`–`Dec`), quick presets (`This Month`, `Last 3M`, `Last 6M`, `Full Year`), **Wages vs. Advances** bar chart, **Attendance Breakdown** ratio bar, and **Share Report / Export CSV**. |
| **Worker Register & Report** | Tap any worker to view or edit their day-by-day monthly register, send their summary via **WhatsApp**, or generate an individual multi-month report. |

---

## 🧱 Architecture

```text
app/src/main/java/com/farm/hisab/
├── FarmDatabase.kt                  # Room entities (Worker, DailyLog) & FarmDao
├── FarmViewModel.kt                 # StateFlows, payroll math, multi-month aggregation
├── MainActivity.kt                  # Navigation & top-level Scaffold
└── ui/
    ├── theme/Theme.kt               # Clean Fintech light palette & typography
    ├── components/CommonComponents.kt # Cards, segmented controls, month pickers, dialogs
    └── screens/
        ├── TodayScreen.kt           # Daily attendance & cash advance entry
        ├── HisabScreen.kt           # Monthly payroll ledger
        ├── CrewScreen.kt            # Worker directory
        ├── ReportsScreen.kt         # Multi-month reports, bar chart & CSV export
        └── WorkerScreens.kt         # WorkerRegisterScreen & WorkerReportScreen
```

---

## 🚀 Build & Install

### Requirements
- Android Studio / JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)

### Build Debug APK
```bash
./gradlew assembleDebug
```
The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Install on Connected Device
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

<div align="center">
Made for simple, reliable farm payroll tracking • <a href="https://sakhanamit.github.io/FarmHisab/">Project Page</a>
</div>

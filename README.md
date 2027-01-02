<div align="center">

# FarmHisab

**Complete offline-first Android ledger for farm income, expenses, crops, contracts, party khata, and labour payroll.**

[![Release](https://img.shields.io/badge/Release-v4.8-235D3A?style=flat-square)](https://github.com/sakhanamit/FarmHisab/releases/tag/v4.8)
[![Platform](https://img.shields.io/badge/Android-API%2026%2B-0F766E?style=flat-square&logo=android&logoColor=white)](https://github.com/sakhanamit/FarmHisab)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-2E7D4F?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Room](https://img.shields.io/badge/Database-Room%20SQLite-D99B26?style=flat-square)](https://developer.android.com/training/data-storage/room)

[**Download v4.8 APK (5.4 MB)**](https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk) &nbsp;•&nbsp; [**Live Project Page**](https://sakhanamit.github.io/FarmHisab/) &nbsp;•&nbsp; [**Source Code**](https://github.com/sakhanamit/FarmHisab)

</div>

---

## Your Data Stays With You

**FarmHisab** works 100% offline with Room SQLite — no account or login required. Use it in your farm or village without internet. Internet is only needed when you choose Google Drive backup or check for app updates.

---

## What's New in v4.8

- **Permanent Labour Date of Joining (`MIGRATION_10_11`, Room v11)**: Added optional **`Date of Joining`** to Add/Edit Worker forms for Permanent staff. Attendance dates before the joining date are hidden from the Worker Register (no pre-joining absent marks), and both in-app salaries and generated PDF/CSV reports calculate strictly from the joining date onward.
- **Combined Absences & Half-Days + Present Includes Half Days**: **`Present`** now includes half-day attendance (`totalDaysWorked`) cleanly without `F+H` clutter. Both in-app Worker Reports and PDF/CSV exports merge **`Full Day`** and **`Half Day`** absences into one chronological **`ABSENCES & HALF-DAYS`** section with compact, professional spacing that fits more rows per page.
- **Smooth Welcome Screen**: Removed the heavy continuous 360° rotating `Canvas` starburst loop on the folded-hand hero screen and replaced it with a crisp static aura and lightweight 1-shot `550ms` fade/scale entrance.
- **Security Hardening & Dedicated Release Signing**: Compiled and verified AES-256 backup encryption (`BackupCrypto`), PIN/biometric app lock (`AppLockManager`), `SecurityHardeningTest`, and signed the release APK with a dedicated release keystore (gitignored).

---

## What's New in v4.7

- **Layered Glassmorphic UI & Ambient Background Lighting**: Added `AmbientGlassBackground` with diffused radial forest-green, sunlit amber, and sage/teal ambient glow orbs (with native Android 12+ `RenderEffect` blur softening and graceful fallback on Android 8–11). Upgraded `LedgerCard` surfaces to translucent frosted glass with hairline specular borders and soft floating shadows.
- **Strict 8-Point Grid & 4-Font-Size Typography**: Added `GridSpacing` (`8 / 16 / 24 / 32dp`, `24dp` card radius, `16dp` tile radius) and restricted Material typography across the design system to strictly 4 font sizes (**`32sp`** Hero KPI, **`20sp`** Heading, **`15sp`** Body/Item, **`12sp`** Caption/Pill).
- **Floating Glass Capsule Bottom Navigation**: Replaced the flat bottom bar with a detached `32dp` frosted-glass pill hovering above the bottom edge with a solid forest-green active tab capsule across **Home, Khata, Farms, and Labour**.
- **Swipeable Home Hero Card (Balance | Live Weather)**: Turned the Home hero card into a 2-page `HorizontalPager` with indicator dots — swipe between **Net Farm Balance** and **Local Weather • Live** (Open-Meteo temperature range, rain mm, `Field Ready / Rain / Frost / Heat` badge, and 1-tap **Refresh**).
- **Live Weather in Smart Notifications**: Automatically fetches and updates local weather on Home load and surfaces live weather alerts (`Rain Alert`, `Frost Warning`, `Heatwave Alert`, or `Local Weather: min°–max°C`) right at the top of the **Smart Notifications** dialog.

---

## What's New in v4.6

- **Permanent Labour & Farm Labour Split + Crew Sub-Tab (`MIGRATION_9_10`, Room v10)**: Organized the **Labour** tab into **`Permanent Labour`** (**`Attendance | Hisab | Crew`**) and **`Farm Labour`** (daily group/gang-leader wages), with farm-linked daily wage logs (`farm_id`, `activity_type`, `linked_tx_id`).
- **Complete Labour Reports**: Added a 3-way selector (**`Permanent | Daily Wages | Farm Labour`**) in **Labour Reports** with leader filtering, multi-month rollups, activity breakdowns, and PDF/CSV export & share for every labour type.
- **Crop-Free Land Preparation & Farm Activity Logging**: Log **Land Preparation** or other plot activities before registering an active crop using the **`No Crop / Land Prep`** option in `FarmActivityDialog`.
- **Daily Wage Logs Visible in Farm Detail**: Daily wage worker entries tagged to a farm (including entries with no advance) now appear directly inside that farm's **7-phase Activity Log** and **Activities** KPI count without double-counting Khata totals. Generic/unmatched tasks now group under **`General Work`**.
- **Delete Farm Land Option**: Added a **Delete Farm** button in the **Farm Detail** top bar with a confirmation dialog (linked transactions and logs remain safely in history).
- **Hardened Backup & Restore**: Added missing backup/restore coverage for **`group_labour_entries`**, **`expense_categories`**, `tenure`, `sharePercent`, `yieldQuintals`, `fieldScoutedFlag`, and `attachmentPath`; atomic Room transaction rollback on error; UTF-8 BOM stripping; null-safe JSON parsing; improved Google Drive file picker MIME types; and protection against overwriting a writable backup URI with a read-only restore URI.

---

## What's New in v4.5

- **Daily Group Attendance / Gang Leader Entry Model**: Restored the classic **Labour** hub tabs (`Attendance`, `Hisab`, `Crew`) and added a dedicated **`Daily`** tab for gang/group labour tracking — record work date, required **Farm / Plot**, **Leader Name** (pick from suggestions or type inline without pre-registering workers), **Headcount** (`-`/`+` stepper, min 1), **Activity Type** (7 core phases + `+ Custom`), **Total Daily Wage** (`>= 0`, `No cost` badge for family/exchange labour), and notes.
- **Real-Time Farm Activity Sync (`MIGRATION_8_9`, Room v9)**: Every daily group labour entry automatically links and syncs into the selected farm's **7-phase Activity Log** and financial summary. View aggregations by **`Daily Log`**, **`By Leader`**, and **`By Activity`**, filtered by all 7 operational phases.
- **Elevated Card-Style Popup Forms (`FarmCardFormDialog`)**: Redesigned all 8 core modal forms across **Labour, Farms, and Khata** into cohesive `94%`-width, `24.dp` rounded white cards with tinted header bars, circular `✕` close buttons, scrollable bodies, and pill-shaped action buttons.
- **Farms Bottom Viewport Fix**: Removed duplicate `navigationBarsPadding()` inside embedded `FarmsScreen` scaffolds so farm cards scroll flush right down to the bottom navigation bar with zero dead space.

---

## What's New in v4.4

- **Forest Green & Cream UI/UX Redesign**: Cohesive warm cream canvas, white elevated cards, forest green primary (`#235D3A`), and terracotta expenses (`#B84A22`) across **Home, Khata, Farms, Labour**, and **Settings**.
- **Individual Farm Detail View & 7-Phase Nested Activity Log**: Dedicated **Farm Detail** screen with plot profile card, Net Profit/Expense/Revenue/Activities KPI summary, **7 core operational phase filters** (*Land Preparation, Sowing, Irrigation, Fertilizer, Spraying, Weeding, Harvesting*), chronological timeline with itemized nested inputs, and **`+ Add` / `Edit Activity` / `Delete`** controls.
- **Optional Zero-Cost Activities & Same-Day Batching**: Log activities with optional or `₹0` expense (e.g., personal tube well irrigation, family labour, saved seeds) displayed as **`No cost`**. Add multiple same-day activities in one tap (`Add More Activity`), or type custom activities via **`+ Custom`**.
- **Compact 2-Column Farm Grids with Restored Farmland Backgrounds**: Both **Home** and **Farms** display compact 2-column plot cards with illustrated crop backgrounds, index badges, stage pills, normalized plot names, and profit/loss footers. Tapping the **Farms** bottom tab always resets to the overview screen.
- **Swipeable Khata & Safe Deletion**: Horizontal swipe pager between **Farm Book** and **Daily Book** with page indicator dots, fixed `↑ +₹` / `↓ -₹` directional arrows, dual-color ratio bars, `All / Income / Expense / Pending` pills, swipe-to-delete (no inline trash icons), cross-linked plot badges, and a single circular `+` FAB.
- **Google Drive Backup & Restore Guidance**: Farmer-friendly tips to keep a backup copy in Google Drive, direct **Save Copy in Google Drive** action, remembered Drive folder (`EXTRA_INITIAL_URI`), and one-tap **Restore from Saved Location**.
- **Labour Hub Polish & Unified Search**: Labour summary card with green `Paid` / amber `Due` dots, `All / Daily / Contract / Due` filters, single circular `+` FAB, fixed `< Today >` date pill alignment, and unified header search across all Labour sub-tabs.

---

## What's New in v4.3

- **Bank-Statement Reports (Farm Book & Daily Book)**: Chronological `Date | Particulars | Credit (+) | Debit (-) | Balance` statements with running balance, account summary, and PDF export.
- **Faded Zebra-Striped Labour Tables**: In-app and PDF Crew/Labour reports now display Absent Dates, Half-Day Dates, and Payments in spacious, faded zebra-striped tables for easy reading.
- **One-Tap Report Downloads**: Added **Download PDF** and **Download CSV** buttons across all reports to save directly to your device's `Downloads` folder.
- **Daily Book Income Date & UI Polish**: Always-visible **Entry Date** picker in Daily Book Income entry, `20.dp` card borders, cleaner Settings menu, and safe idempotent DB migrations.

---

## What's New in v4.2

- **Decoupled Farm Book & Daily Book (Khata)**: Separate selectable tabs for **Farm Book** (plot-linked income, expenses & yields) and **Daily Book** (general overheads), with completely isolated accounting, entry forms, and PDF/screen reports.
- **Streamlined Daily Book Expense Entry**: Simplified `Date → Amount → Description` flow with automatic **Crew** and **Saved Category** suggestions as you type.
- **Home Shortcuts**: Moved **Parties** and **Reports** directly to the Home page and removed the Daily Book Overheads card from Home.
- **Crop Cycle & Sugarcane Scouting Gate**: Relative crop age (`Current Date - Sowing Date`), stage thresholds for Wheat, Sugarcane, Mustard, Moong/Pulses, and Paddy, plus a `field_scouted_flag` database gate (`Needs Scouting` / `Scouted ✓` badge in My Crops) before Sugarcane pesticide alerts.
- **Labour & UI Fixes**: Crew advance payments no longer auto-mark workers as Present; removed `Drivers` filter chip; fixed `Monthly Hisab` tab clipping and `Add Worker` FAB overlap.

---

## Key Features (v4.5)

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Unified Farm Hisab &amp; Ledger</h3>
      <ul>
        <li>Record crop income &amp; expenses with <code>Qty × Rate</code>, or attach any Ledger entry to a <strong>Farm Plot &amp; Crop</strong> via dropdown</li>
        <li>Crop sales &amp; plot expenses automatically sync into the unified <strong>Khata / Daily Book</strong></li>
        <li>Mark as <strong>Paid</strong>, <strong>Part Paid</strong>, or <strong>Pending</strong> with <code>DD-MM-YYYY</code> Mini Calendar due dates</li>
        <li>Attach <strong>Bill / Receipt (Photo or PDF)</strong> and manage multiple <strong>Farms / Khet</strong> with illustrated cards &amp; Batai %</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Crops, Activities &amp; Archive</h3>
      <ul>
        <li>Start seasons for Wheat, Sugarcane, Mustard, Paddy &amp; 18+ crops with dedicated <strong>My Crops</strong> overview &amp; <strong>My Farms</strong> tabs</li>
        <li>Automated sowing-date <strong>Crop Cycle Push Notifications</strong> (Irrigation, Fertilization, Spray) adjusted for local <strong>Rain &amp; Frost</strong> forecasts</li>
        <li>Track crop-wise &amp; season-wise Profit &amp; Loss</li>
        <li><strong>Archive</strong> old crops without deleting historical records</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Contract Farming &amp; Party Khata</h3>
      <ul>
        <li>Keep buyer/company <strong>Contracts</strong> separate from regular farm accounts</li>
        <li>Track agreed rates, deliveries, money received &amp; balance due</li>
        <li>Running <strong>Khata</strong> for Vyapari, Buyers, Vendors, Transporters &amp; Shopkeepers</li>
        <li>Check pending <em>Udhar</em> immediately when a vyapari asks</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Labour, Reports &amp; Multi-Language</h3>
      <ul>
        <li>Daily labour attendance (<code>P</code> / <code>½</code> / <code>A</code>), advances &amp; monthly hisab</li>
        <li><strong>Per-Account Farm Reports</strong>: Filter by All Accounts, General Daily Book, any Farm Plot, or any Party + PDF export</li>
        <li><strong>Labour Reports</strong>: Per-worker Brief &amp; 1-page Detailed PDF / Excel (CSV)</li>
        <li><strong>5 Indian Languages</strong>: English, हिन्दी, ગુજરાતી, मराठी, ਪੰਜਾਬੀ</li>
      </ul>
    </td>
  </tr>
</table>

---

## Backup, Reminders & Security

- **Google Drive Auto-Backup & New-Device Restore**: Android cloud backup & device transfer (`allowBackup="true"`, `dataExtractionRules`) plus scheduled Off/Daily/Weekly/Monthly JSON backup & restore.
- **Data Preservation on Updates**: Non-destructive Room `MIGRATION_3_4` keeps existing worker & attendance records intact across app updates.
- **Daily Entry Reminder**: 7:00 PM notification reminder via `AlarmManager` + `NotificationChannel`.
- **In-App Update Check**: Three-dot menu checks GitHub Releases & Tags over HTTPS.
- **Hardened**: `usesCleartextTraffic="false"`, non-exported `FileProvider`, `DailyReminderReceiver`, and `BackupReceiver`.

---

## Release Notes (v4.1)

See [RELEASE_NOTES.md](RELEASE_NOTES.md) for the complete v4.1 changelog.

---

## Build & Install

**Requirements:** Android Studio / JDK 17 • Android SDK (`minSdk = 26`, `targetSdk = 35`)

```bash
./gradlew assembleRelease
adb install -r FarmHisab-release.apk
```

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose &amp; Room • <a href="https://sakhanamit.github.io/FarmHisab/">sakhanamit.github.io/FarmHisab</a></sub>
</div>

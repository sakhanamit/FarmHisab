# FarmHisab v4.8 Release Notes

## What's New in v4.8
- **Permanent Labour Date of Joining (`MIGRATION_10_11`, Room v11)**: Added optional **`Date of Joining`** in `AddWorkerDialog` and `EditWorkerDialog` (and `BackupManager` export/restore). Pre-joining dates are hidden from the Worker Register (no absent marks before joining), and both in-app salary and report calculations exclude logs prior to joining.
- **Present Includes Half Days & Combined Compact Reports**:
  - Updated **`Present`** in `ReportsScreen` and `ReportExporter` to reflect `totalDaysWorked` (including half days) cleanly without `233F+13H` clutter.
  - Merged `Absent Dates` and `Half-Day Dates` into one chronological **`ABSENCES & HALF-DAYS`** section showing explicit **`Full Day`** / **`Half Day`** labels per row.
  - Tightened PDF spacing (header, summary box, row heights) so reports look cleaner and fit more rows per page.
  - Displays `Joined DD-MM-YYYY` in Worker Register, in-app Report, PDF, and CSV exports when set.
- **Smooth Welcome Screen Animation**: Eliminated lag/hangs on the folded-hand hero by replacing the continuous infinite rotating Canvas rays with a static aura and lightweight 1-shot `550ms` entrance animation.
- **Security Hardening Fixes**: Resolved compile issues in `AppLockManager.kt` (`BiometricPrompt` constant) and `BackupManager.kt` (`BackupRestoreOutcome`, `isEncryptionEnabled`/`setEncryptionEnabled`, and `syncToLinkedUri` passphrase support). Signed with a dedicated release keystore.

## What's New in v4.7
- **Layered Glassmorphic UI & Ambient Background Lighting**: Introduced `AmbientGlassBackground` with soft radial forest-green, sunlit amber, and teal glow orbs (using Android 12+ `RenderEffect` blur softening with translucent fallback on Android 8–11) and upgraded `LedgerCard` to frosted translucent glass with specular gradient borders.
- **Strict 8-Point Grid & 4-Font-Size System**: Added `GridSpacing` (`8 / 16 / 24 / 32dp`, `24dp` card radius, `16dp` tile radius) and standardized typography to strictly **4 sizes** (`32sp` Hero KPI, `20sp` Heading, `15sp` Body/Item, `12sp` Caption/Pill).
- **Floating Frosted-Glass Bottom Navigation**: Detached `32dp` capsule bottom navigation bar with a solid forest-green active tab pill across **Home, Khata, Farms, and Labour**, flowing seamlessly over transparent tab canvases.
- **Swipeable Home Hero Card (`Balance | Local Weather`)**: Converted the Home hero card into a 2-page `HorizontalPager` with indicator dots showing **Net Farm Balance** on page 1 and **Local Weather • Live** (Open-Meteo temp range, rain mm, status pill, and **Refresh** button) on page 2.
- **Live Weather in Smart Notifications**: Fetches/caches Open-Meteo local weather on Home load and surfaces a live weather card right at the top of the **Smart Notifications** dialog.

## What's New in v4.6
- **Permanent Labour & Farm Labour Split + Crew Sub-Tab (`MIGRATION_9_10`, Room v10)**: Split the **Labour** hub into **`Permanent Labour`** (**`Attendance | Hisab | Crew`**) and **`Farm Labour`** (daily group/gang-leader wages), linking daily wage worker logs directly to farm plots.
- **Reports for All Labour Types**: Added **`Permanent | Daily Wages | Farm Labour`** in **Labour Reports** with PDF & CSV share/download, leader filter, multi-month selection, and activity breakdown.
- **Crop-Free Land Preparation & Activities**: Removed the crop-required block on `+ Log Activity` and phase `+` buttons so farmers can log **Land Preparation** or other plot work before registering a crop (`No Crop / Land Prep` chip).
- **Daily Wage Logs Inside Farm Detail View**: Unlinked daily wage worker entries tagged to a farm (even with ₹0 advance) now appear inside the farm's **7-phase Activity Log** and **Activities** count without double-counting Khata/Reports. Generic/custom activities now group cleanly under **`General Work`**.
- **Delete Farm Land**: Added a **Delete Farm** action in the **Farm Detail** top bar with confirmation dialog (linked history remains preserved).
- **Edit & Delete Labour Activities from Farm Detail**: Reused `LogDailyWorkDialog` so daily wage activities can be edited/deleted directly from the Farm Detail Activity Log, with an explicit warning that deleting also removes the entry from **Permanent Labour (Daily)** or **Farm Labour (Group Wages)**.
- **Smart Weather Notifications & Permission Prompts**: Automatically prompts for missing `POST_NOTIFICATIONS` and `ACCESS_COARSE_LOCATION` permissions on the main screen, refreshes the Open-Meteo weather engine immediately when granted, and sends daily standalone smart notifications for **rain (`≥ 5mm`)**, **frost (`≤ 4°C`)**, and **heatwaves (`≥ 40°C`)** affecting active crops.
- **Backup & Restore Hardening**:
  - Added export/restore for `group_labour_entries`, `expense_categories`, `tenure`, `sharePercent`, `yieldQuintals`, `fieldScoutedFlag`, and `attachmentPath`.
  - Wrapped `restoreFromJson()` in `db.runInTransaction { ... }` with null-safe JSON helpers, UTF-8 BOM stripping, explicit `JSONObject.NULL` writes, and health-monitor logging.
  - Preserves existing writable auto-backup URIs on restore, and expands `ACTION_OPEN_DOCUMENT` MIME types so Google Drive doesn't grey out backup `.json` files.
- **Additional Polish & Safety**: Guarded `FarmExpenseDialog` and `FarmCropSaleDialog` with `firstOrNull()?.id`, and hid the `Pending / Udhaar` chip on zero-cost entries in `FarmActivityDialog`.

## What's New in v4.5
- **Daily Group Attendance / Gang Leader Entry Model (Labour → `Daily`)**:
  - Restored classic individual worker sections (**`Attendance`**, **`Hisab`**, **`Crew`**) inside the **Labour** tab.
  - Added the **`Daily`** tab for gang/group labour tracking (`GroupLabourEntry`, Room schema `version = 9` with non-destructive `MIGRATION_8_9`).
  - Capture **Work Date**, required **Farm / Plot**, **Leader Name** (1-tap suggestion chips for previously used leaders or inline new name without pre-registering individual workers), **Headcount** stepper (`min 1`), **Activity Type** (7 core phases + `+ Custom`), **Total Daily Wage** (`>= 0`, shows `No cost` pill when `0`), and optional notes.
  - Aggregate effortlessly across **`Daily Log`** (grouped by date, newest first), **`By Leader`** (days, headcount, total wage), and **`By Activity`** (entries, headcount, total wage), filtered by all 7 operational phases.
  - **Farm-Linked Auto-Sync**: Saving, editing, or deleting a daily group labour entry automatically creates, updates, or deletes the synced entry in that farm's **7-phase Activity Log** and financial KPIs.
- **Card-Style Popup Forms (`FarmCardFormDialog`)**: Unified all 8 main entry/edit dialogs (**`GroupLabourEntryDialog`**, **`AddWorkerDialog`**, **`EditWorkerDialog`**, **`FarmActivityDialog`**, **`AddFarmPlotDialog`**, **`FarmCropSeasonDialog`**, **`AddFarmIncomeDialog`**, **`AddFarmExpenseDialog`**) into elevated `24.dp` rounded white modal cards with tinted header bars, circular `✕` close buttons, scrollable bodies, and pill-shaped buttons.
- **Farms Tab Bottom Inset Fix**: Eliminated duplicate bottom system-bar padding inside embedded `FarmsScreen` scaffolds so plot cards scroll flush down to the bottom tab bar.

## What's New in v4.4
- **Forest Green & Cream UI/UX Redesign**: Unified warm palette (`#FAF7F2` cream background, `#FFFFFF` cards, `#235D3A` forest green primary/active/income, `#B84A22` terracotta expenses/alerts) across all 4 tabs (**Home, Khata, Farms, Labour**) and **Settings**, with global month selector pills, standardized `↑ +₹` / `↓ -₹` arrows, and dual-color Income vs. Expense ratio bars.
- **Home Screen Redesign**: Squeezed **Net Farm Balance** hero card, cleaner action grid (`My Crops`, `Log Labour`, `Parties`, `Reports`), dedicated **Pending Alerts** card, notification bell with centered unread count badge, and compact **2-column Active Farm Plots** grid with restored illustrated farmland backgrounds.
- **Individual Farm Detail View & 7-Phase Nested Activity Log**:
  - Dedicated **Farm Detail** route (`< Farms` back nav, `Farm Detail` title, Edit icon, keeping the **Farms** bottom tab active).
  - **Plot Profile Card** (normalized plot name, area/location, crop + season badge, `Active` chip, `+ Crop` link) and **Net Profit & Activity Summary Card** (`Expense`, `Revenue`, `Activities` tiles + ratio bar).
  - **7 Core Operational Phases** chronologically nested newest-first: **Land Preparation, Sowing, Irrigation, Fertilizer, Spraying, Weeding, and Harvesting** — with itemized inputs (`Seed`, `Fertilizer`, `Tractor`, `Labour`, `Tube Well Water`, etc.), phase totals, quick `+` button per phase, and **7-phase filter chips**.
  - **Optional / Zero-Cost Expenses**: Removed mandatory expense validation across all 7 phases so zero-cost tasks save immediately and show a **`No cost`** pill badge.
  - **Multi-Activity Same-Day Batching & Custom Input**: Log multiple tasks done on the same day (e.g., Seed + Fertilizer + Tractor + Labour during Sowing) in one save, type custom activities via **`+ Custom`**, and **Edit / Mark Paid / Delete** any logged activity from its detail dialog.
- **Farms Tab Reset Fix & Compact 2-Column Grid**: Tapping the **Farms** bottom tab always resets to the **Farms & Land Area** overview screen with unit-aware summary (`Bigha`/`Acres`), `+ Add Farm` button, and compact 2-column farmland cards with restored crop illustrations.
- **Swipeable Khata Ledger & Safe Delete**: Removed the redundant Farm Book banner, added **HorizontalPager** swipe between **Farm Book** and **Daily Book** with page indicator dots and side peek, replaced *Reports* filter with **`Pending`**, moved deletion to **swipe-to-delete** (removed inline trash icons), cross-linked plot badges to Farm Detail, and switched to a single circular dark green `+` FAB.
- **Labour Screen Redesign**: Labour summary card with **Paid** (green dot), **Due** (amber dot), and Active Workers count; **`All / Daily / Contract / Due`** pill filters; outlined **`Pay Now` / `Mark Paid`** CTAs; unified header search; fixed `< Today >` date pill alignment; and single circular `+` FAB.
- **Google Drive Backup & Restore Guidance**: Added a clear tip advising farmers to keep a cloud copy in Google Drive, direct **Save Copy in Google Drive** action, **Choose Drive Folder (Remembered)**, and **Restore from Saved Location** opening the exact same saved URI (`EXTRA_INITIAL_URI`).

## What's New in v4.1
- **Automated Crop Cycle Notification Engine & Weather Integration**: Predefined milestone schedules for **Wheat**, **Sugarcane**, **Mustard**, and **Paddy** (irrigation, fertilization, pesticide spray) calculated per farm plot from sowing dates, with a daily background service/scheduler (`CropCycleNotificationService` + `CropCycleCheckReceiver`) that sends localized push notifications naming the specific farm and action — and adjusts irrigation alerts for **local rain or frost forecasts** via Open-Meteo.
- **Dedicated `My Crops` Page & `My Farms` Navigation**: Renamed the bottom navigation tab to **My Farms** for clarity, and added a dedicated **My Crops** page (accessible from Home's Quick Actions) showing all active crops across all farms with farm badges, day counters, **Next Care** milestones, and per-crop P/L.
- **Farmer-First Home & Simplified Entry**: Added 1-tap **Quick Actions** (`+ Expense`, `+ Income`, `Labour`, `My Crops`) on Home, **✓ Mark Done** buttons on crop-cycle advisories, **Next Care** strips inside Crop Cards, **Indian comma formatting (`₹4,18,450`)** across all screens, quick expense chips (*Diesel, Urea/Khaad, Seed, Spray, Tractor, Labour*) + collapsible **More Details** in the Add Entry dialog, and **1-tap WhatsApp Udhar reminders** on Party cards.
- **Full 5-Language Coverage**: Localized remaining labels (`Owned`, `Shared`, `Sown`, `Harvest`, `Mark Paid`, `Farm/Labour Reports`, `All Time/This Month`, `Add Worker`) across `English`, `हिन्दी`, `ગુજરાતી`, `मराठी`, and `ਪੰਜਾਬੀ`.

## What's New in v4.0
- **Figma Design System & Stylish Icon Kit**: Redesigned with a unified Light & Dark theme (`#FAF7F2` / `#0F141A` canvas, `#1B365D` / `#5B8DEF` brand navy, `#0F766E` / `#2DD4BF` income teal, `#C85A32` / `#FB8C66` expense terracotta, `#D99B26` / `#F5B841` harvest amber), pill-badge bottom navigation, and custom vector icons for Sugarcane, Wheat, Paddy/Rice, Mustard, Potato, and Vegetables.
- **Animated Namaste Welcome Screen**: Deep-slate hero with animated FarmHisab leaf logo, glowing **Namaste Hands (`🙏`)** with rotating radial light rays, staggered multilingual greetings (`Hello`, `नमस्ते`, `सत श्री अकाल`), and upward-sliding `Let's Begin` CTA, followed by 3-card swipeable setup (Farmer & Farm Group Profile + Auto-Detect JSON Backup, Language & Live Dark/Light Theme, Location & Notifications permissions), plus **Replay Welcome Screen** in Settings.
- **Illustrated Farm Cards & Farm Detail Page**: Distinct hand-drawn watercolor farm illustrations (`farm_bg_1`–`farm_bg_4`) on every Farm Card across Home and Farms, full non-truncated farm names, corner land-size pills, active crop badges, and dedicated Farm Detail Pages with Sharecropping (`Batai %`) net calculation and active-crop validation.
- **Unified Accounting Ledger & Farm Plot Attachment**: Farm plot entries and crop sales automatically appear in the main **Khata / Daily Book** ledger, and any Ledger income or expense can be attached to a specific **Farm Plot** (and optional **Crop**) via a dropdown selector.
- **Per-Account Reports & PDF Statements**: Filter **Farm Reports** by **All Accounts**, **General / Daily Book**, any **Farm Plot**, or any **Party / Shopkeeper Account**, and export itemized PDF Account Statements.
- **Full 5-Language Coverage & App Branding**: Translated Smart Farm Advisories, Ledger filters (`All`), Farm Plot P/L labels, and Settings across `English`, `हिन्दी`, `ગુજરાતી`, `मराठी`, and `ਪੰਜਾਬੀ`, plus the FarmHisab launcher logo on Splash, Welcome, and Home screens.
- **Daily Book Overheads, `DD-MM-YYYY` Dates & Revamped Backup**: Auto-creation of Party/Shopkeeper accounts, standardized `DD-MM-YYYY` date inputs via the Mini Calendar modal, Crew attendance & advances linked directly to Farms or Daily Book, and a revamped Backup menu with **Save Local Backup**, **Share Backup File**, and isolated **Google Drive Sync**.
- **Mini Calendar Popup**: Fast single-handed date input with 1-tap **Today** and **Yesterday** pills across Sowing Date, Expenses, Crop Sales, Daily Book, Crew Attendance, Crew Pay, and Custom Report Ranges.
- **Crew Wage Sync**: Assign crew wage payments (`Pay Crew`) directly to a specific Farm Detail Page or to the Daily Book.
- **Dynamic Crop-Cycle Smart Notifications**: Automated Crop Day Counter from each crop's sowing date triggering 15–21 day irrigation, urea, and spray advisories naming the farm and crop, plus dismissible (`×`) Smart Farm Advisories on Home.
- **Reports, Indian T&C & User FAQ**: True Net Balance (Farm P/L + Daily Book overheads), `Crop (Farm Name)` fix + Combined Crop Totals, `Hide ₹0` inactive farms toggle, comprehensive User FAQ, Indian-law Terms & Conditions (IT Act 2000 & DPDP Act 2023), and removal of Currency and Kharif/Rabi/Season tags.
- **Non-Destructive Room Migration (`MIGRATION_6_7`)**: Safely adds `sharePercent` and `yieldQuintals` while preserving all existing farm, crop, and labour data.

## Included from v3.1
- Zero-login 100% offline-first Room SQLite storage
- Manual JSON Export, Auto-Detect JSON Restore & optional Google Drive sync
- 5 Indian Languages (`English`, `हिन्दी`, `ગુજરાતી`, `मराठी`, `ਪੰਜਾਬੀ`)
- Hardened GitHub Update Checker (Releases, Tags, semantic version check)

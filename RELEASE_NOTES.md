# FarmHisab v4.1 Release Notes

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

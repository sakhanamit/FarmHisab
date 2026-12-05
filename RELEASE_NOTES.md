# FarmHisab v4.0 Release Notes

## What's New in v4.0
- **Figma Design System & Stylish Icon Kit**: Redesigned with a unified Light & Dark theme (`#FAF7F2` / `#0F141A` canvas, `#1B365D` / `#5B8DEF` brand navy, `#0F766E` / `#2DD4BF` income teal, `#C85A32` / `#FB8C66` expense terracotta, `#D99B26` / `#F5B841` harvest amber), pill-badge bottom navigation, and custom vector icons for Sugarcane, Wheat, Paddy/Rice, Mustard, Potato, and Vegetables.
- **Animated Namaste Welcome Screen**: Deep-slate hero with animated FarmHisab leaf logo, glowing **Namaste Hands (`🙏`)** with rotating radial light rays, staggered multilingual greetings (`Hello`, `नमस्ते`, `सत श्री अकाल`), and upward-sliding `Let's Begin` CTA, followed by 3-card swipeable setup (Farmer & Farm Group Profile + Auto-Detect JSON Backup, Language & Live Dark/Light Theme, Location & Notifications permissions), plus **Replay Welcome Screen** in Settings.
- **Illustrated Farm Cards & Farm Detail Page**: Distinct hand-drawn watercolor farm illustrations (`farm_bg_1`–`farm_bg_4`) on every Farm Card across Home and Farms, full non-truncated farm names, corner land-size pills, active crop badges, and dedicated Farm Detail Pages with Sharecropping (`Batai %`) net calculation and active-crop validation.
- **Daily Book Overheads, `DD-MM-YYYY` Dates & Revamped Backup**: Daily Book restricted to general overheads without preloaded categories plus auto-creation of Party/Shopkeeper accounts; standardized `DD-MM-YYYY` date inputs via the Mini Calendar modal; Crew attendance & advances linked directly to Farms or Daily Book; and a revamped Backup menu with two primary local buttons (**Save Local Backup**, **Share Backup File**) and isolated **Google Drive Sync**.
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

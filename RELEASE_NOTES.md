# FarmHisab v4.0 Release Notes

## What's New in v4.0
- **Figma Design System & Stylish Icon Kit**: Redesigned with a unified Light & Dark theme (`#FAF7F2` / `#0F141A` canvas, `#1B365D` / `#5B8DEF` brand navy, `#0F766E` / `#2DD4BF` income teal, `#C85A32` / `#FB8C66` expense terracotta, `#D99B26` / `#F5B841` harvest amber), pill-badge bottom navigation, and custom vector icons for Sugarcane, Wheat, Paddy/Rice, Mustard, Potato, and Vegetables.
- **Animated Apple-Style Onboarding**: Stroke-animated logo entrance, multilingual cursive greeting (`Hello`, `नमस्ते`, `सत श्री अकाल`, `राम राम`, `आदाब`), upward-sliding `Get Started` CTA, and 3-card swipeable setup (Farmer & Farm Group Profile + Auto-Detect JSON Backup, Language & Live Dark/Light Theme, Location & Notifications permissions), plus **Replay Welcome Screen** in Settings.
- **Farm-Centric Architecture & Dedicated Farm Detail Page**: Removed the separate Crop Seasons tab; tapping any Farm Card (with non-truncated farm name and corner size pill) opens its dedicated Farm Detail Page for crop management, plot expenses (`Harvesting Cost`), crop sales (`Qty × Rate/qtl` + Paid/Udhaar), and Sharecropping (Batai %) net share auto-calculation. Validation prevents logging crop expenses or sales when no active crop is selected.
- **Strict Daily Book Separation & Auto-Account Creation**: Dedicated Daily Book exclusively to non-plot overheads (tractor servicing, diesel/fuel, equipment repairs), with an inline prompt to automatically create a separate Party/Shopkeeper account for credit or supplier entries.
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

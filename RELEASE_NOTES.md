# FarmHisab v3.1 Release Notes

## What's New in v3.1
- **Data Preservation Across Updates**: Added Room `MIGRATION_3_4` and removed destructive migration so existing workers, attendance logs, and balances are preserved across app updates.
- **Google Drive Auto-Backup & New-Device Auto-Restore**: Enabled Android Auto Backup (`backup_rules.xml` & `data_extraction_rules.xml` for cloud backup and device-to-device transfer) plus persisted linked-URI sync for Daily/Weekly/Monthly backups.
- **Season Profit & Loss + Party Khata Detail**: Added explicit **Season Profit & Loss** reporting with PDF export and a tap-to-view **Party Khata Detail** dialog with one-tap settlement.
- **Hardened Update Checker**: Checks GitHub Releases, all GitHub Tags, and raw `build.gradle.kts` with semantic version comparison.

## Included from v3.0
- Daily Farm Hisab (`Qty × Rate`, Paid/Part/Pending + due dates, Photo/PDF bills, Multi-Khet)
- Crop & Season Records, Farm Activities, and Crop Archive
- Contract Farming (separate from regular farm accounts)
- Farmer Khata & Party Accounts
- 5 Indian Languages (English, हिन्दी, ગુજરાતી, मराठी, ਪੰਜਾਬੀ)

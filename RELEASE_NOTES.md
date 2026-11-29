# FarmHisab v2.2 Release Notes

## What's New in v2.2
- **1-Page Compact PDF Reports**: Redesigned PDF layout in `ReportExporter` using a compact summary header and multi-column grids (3 columns for Absent & Half-Day dates, 2 columns for Payments) so detailed multi-month worker reports fit on a single A4 page and minimize paper wastage.
- **Per-Worker Report Generator**: Choose a worker, select 1 or more months, pick **Brief Summary** or **Detailed Report** (ascending date order), and share directly as **PDF** or **Excel (CSV)**.
- **Clean Fresh Install & Onboarding**: Removed prefilled sample workers and added a 4-step **How FarmHisab Works** guide on the Welcome screen plus an **Add First Worker** prompt on Home.
- **Security & Daily Reminders**: Added daily 7:00 PM reminder notifications, 3-dot app update check, `allowBackup="false"`, `usesCleartextTraffic="false"`, and non-exported `FileProvider` & `DailyReminderReceiver`.

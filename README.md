# FarmHisab

Offline-first Android app (Jetpack Compose + Room) for managing farm worker attendance, daily cash advances, monthly payroll (*Hisab*), and multi-month reports.

## Features
- **Today**: Daily attendance tracking (`P` / `½` / `A`), quick cash advance entry, and crew filtering.
- **Hisab**: Monthly payroll summary with gross wages, advances, and net balance due per worker.
- **Crew**: Worker directory with Permanent and Daily Wage types, search, call, add/edit/remove.
- **Reports**: Multi-month report generator with year/month grid selection, quick presets, wages vs. advances comparison bar chart, attendance breakdown, and Text/CSV sharing.
- **Worker Register & Report**: Per-worker day-by-day attendance register, WhatsApp sharing, and individual multi-month report.

## Tech Stack
- Kotlin, Jetpack Compose (Material 3)
- Room Database (SQLite)
- Min SDK 26, Target SDK 35

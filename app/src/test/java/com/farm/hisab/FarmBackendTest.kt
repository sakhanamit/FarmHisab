package com.farm.hisab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmBackendTest {

    @Test
    fun permanentAndTemporaryWorkerSalaryCalculationIsAccurate() {
        val permanent = Worker(id = 1, name = "Ramesh", type = "PERMANENT", rate = 12000.0)
        val temporary = Worker(id = 2, name = "Suresh", type = "TEMPORARY", rate = 450.0)
        val logs = listOf(
            DailyLog(date = "2026-11-01", workerId = 1, attendance = 1.0, advancePaid = 500.0),
            DailyLog(date = "2026-11-02", workerId = 1, attendance = 0.5, advancePaid = 0.0),
            DailyLog(date = "2026-11-01", workerId = 2, attendance = 1.0, advancePaid = 200.0),
            DailyLog(date = "2026-11-03", workerId = 2, attendance = 0.0, advancePaid = 0.0)
        )

        val permReport = ReportExporter.buildReportData(permanent, listOf("2026-11"), WorkerReportType.DETAILED, logs)
        assertEquals(1.5, permReport.totalDaysWorked, 0.01)
        assertEquals(600.0, permReport.grossSalary, 0.01)
        assertEquals(500.0, permReport.totalPayments, 0.01)
        assertEquals(100.0, permReport.netPayable, 0.01)

        val tempReport = ReportExporter.buildReportData(temporary, listOf("2026-11"), WorkerReportType.DETAILED, logs)
        assertEquals(1.0, tempReport.totalDaysWorked, 0.01)
        assertEquals(450.0, tempReport.grossSalary, 0.01)
        assertEquals(200.0, tempReport.totalPayments, 0.01)
        assertEquals(250.0, tempReport.netPayable, 0.01)
        assertEquals(1, tempReport.absentLogs.size)
        assertEquals("2026-11-03", tempReport.absentLogs.first().date)
    }

    @Test
    fun detailedReportOrdersEntriesAscendingByDate() {
        val worker = Worker(id = 1, name = "Massi", type = "TEMPORARY", rate = 400.0)
        val logs = listOf(
            DailyLog(date = "2026-11-10", workerId = 1, attendance = 0.0, advancePaid = 100.0),
            DailyLog(date = "2026-11-02", workerId = 1, attendance = 0.0, advancePaid = 300.0),
            DailyLog(date = "2026-11-05", workerId = 1, attendance = 0.5, advancePaid = 0.0)
        )

        val report = ReportExporter.buildReportData(worker, listOf("2026-11"), WorkerReportType.DETAILED, logs)
        assertEquals(listOf("2026-11-02", "2026-11-10"), report.absentLogs.map { it.date })
        assertEquals(listOf("2026-11-05"), report.halfDayLogs.map { it.date })
        assertEquals(listOf("2026-11-02", "2026-11-10"), report.paymentLogs.map { it.date })
    }

    @Test
    fun emptyLogs_returnsZeroTotalsAndEmptyLists() {
        val worker = Worker(id = 7, name = "Kisan", type = "TEMPORARY", rate = 500.0)
        val report = ReportExporter.buildReportData(worker, listOf("2026-11"), WorkerReportType.DETAILED, emptyList())

        assertEquals(0.0, report.totalDaysWorked, 0.001)
        assertEquals(0.0, report.grossSalary, 0.001)
        assertEquals(0.0, report.totalPayments, 0.001)
        assertEquals(0.0, report.netPayable, 0.001)
        assertTrue(report.absentLogs.isEmpty())
        assertTrue(report.halfDayLogs.isEmpty())
        assertTrue(report.paymentLogs.isEmpty())
    }

    @Test
    fun multiMonthReport_filtersRequestedMonthsAndWorkersOnly() {
        val worker = Worker(id = 3, name = "Mohan", type = "REGULAR", rate = 15000.0)
        val logs = listOf(
            DailyLog(date = "2026-10-15", workerId = 3, attendance = 1.0, advancePaid = 200.0),
            DailyLog(date = "2026-11-01", workerId = 3, attendance = 1.0, advancePaid = 300.0),
            DailyLog(date = "2026-12-01", workerId = 3, attendance = 1.0, advancePaid = 999.0), // Excluded month
            DailyLog(date = "2026-11-02", workerId = 99, attendance = 1.0, advancePaid = 888.0) // Other worker
        )

        val report = ReportExporter.buildReportData(worker, listOf("2026-10", "2026-11"), WorkerReportType.BRIEF, logs)

        assertEquals(2.0, report.totalDaysWorked, 0.001)
        assertEquals(1000.0, report.grossSalary, 0.001) // (15000 / 30) * 2
        assertEquals(500.0, report.totalPayments, 0.001)
        assertEquals(500.0, report.netPayable, 0.001)
        assertEquals(WorkerReportType.BRIEF, report.reportType)
    }

    @Test
    fun sanitizeCsvCell_neutralizesFormulaInjectionAndEscapesQuotes() {
        assertEquals("\"'=CMD('calc')\"", ReportExporter.sanitizeCsvCell("=CMD('calc')"))
        assertEquals("\"'@SUM(A1:A2)\"", ReportExporter.sanitizeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"Paid \"\"cash\"\" today\"", ReportExporter.sanitizeCsvCell("Paid \"cash\" today"))
    }

    @Test
    fun healthEventBuffer_redactsBearerTokensAndCapsSize() {
        val buffer = HealthEventBuffer(maxEntries = 3)
        buffer.record("DRIVE_SYNC", "ERROR", "Auth failed with Bearer ya29.secret_token_123", "2026-11-30 12:00:00")
        buffer.record("BACKUP", "OK", "Saved", "2026-11-30 12:01:00")
        buffer.record("BACKUP", "OK", "Saved", "2026-11-30 12:02:00")
        buffer.record("BACKUP", "OK", "Saved", "2026-11-30 12:03:00")

        val snap = buffer.snapshot()
        assertEquals(3, snap.size)
        assertEquals(0, buffer.recentFailureCount())

        val sanitized = HealthEventBuffer.sanitizeDetail("Header: Bearer abc.xyz-123\nNextLine")
        assertTrue(!sanitized.contains("abc.xyz-123"))
        assertTrue(sanitized.contains("Bearer [REDACTED]"))
    }

    @Test
    fun backupByteSize_formatsBytesKbAndMbCleanly() {
        assertEquals("512 B", BackupManager.formatByteSize(512L))
        assertEquals("2.0 KB", BackupManager.formatByteSize(2048L))
        assertEquals("1.50 MB", BackupManager.formatByteSize(1572864L))
    }

    @Test
    fun overdrawnAdvance_producesNegativeNetPayable() {
        val worker = Worker(id = 4, name = "Vikram", type = "TEMPORARY", rate = 400.0)
        val logs = listOf(
            DailyLog(date = "2026-11-04", workerId = 4, attendance = 1.0, advancePaid = 1000.0)
        )

        val report = ReportExporter.buildReportData(worker, listOf("2026-11"), WorkerReportType.DETAILED, logs)

        assertEquals(400.0, report.grossSalary, 0.001)
        assertEquals(1000.0, report.totalPayments, 0.001)
        assertEquals(-600.0, report.netPayable, 0.001)
    }

    @Test
    fun allSupportedLanguagesHaveNonBlankCoreStrings() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.appName.isNotBlank())
            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.navFarmHisab.isNotBlank())
            assertTrue(s.navLabour.isNotBlank())
            assertTrue(s.navKhata.isNotBlank())
            assertTrue(s.navReports.isNotBlank())
        }
    }

    @Test
    fun smartAlertsEngine_generatesSeasonalAndPendingAlerts() {
        val alerts = SmartAlertsEngine.generateAlerts(
            crops = emptyList(),
            farms = listOf(FarmPlot(id = 1, name = "North Field", area = "4 Acres", location = "")),
            transactions = listOf(
                FarmTransaction(
                    id = 1,
                    date = "2026-12-01",
                    type = "INCOME",
                    category = "Crop Sale",
                    totalAmount = 5000.0,
                    paidAmount = 2000.0,
                    paymentStatus = "PART_PAID"
                )
            ),
            lastBackupTime = "Never",
            monthZeroBased = java.util.Calendar.DECEMBER
        )
        assertTrue(alerts.any { it.id == "season_winter" })
        assertTrue(alerts.any { it.id == "pending_udhar" })
        assertTrue(alerts.any { it.id == "uncropped_plot" })
        assertTrue(alerts.size <= 4)
    }

    @Test
    fun smartAlertsEngine_calculatesCropDayCounterAndMilestones() {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        sdf.isLenient = false
        val sowing = sdf.parse("2026-11-01")!!
        val day21Millis = sowing.time + java.util.concurrent.TimeUnit.DAYS.toMillis(20)
        assertEquals(21, SmartAlertsEngine.calculateCropDays("2026-11-01", day21Millis))
        assertEquals(21, SmartAlertsEngine.calculateCropDays("01-11-2026", day21Millis))

        val alerts = SmartAlertsEngine.generateAlerts(
            crops = listOf(
                CropSeason(
                    id = 10,
                    cropName = "Sugarcane",
                    seasonName = "Rabi 2026",
                    farmId = 1,
                    sowingDate = "2026-11-01"
                )
            ),
            farms = listOf(FarmPlot(id = 1, name = "Railway Line 4", area = "4 Bigha")),
            transactions = emptyList(),
            lastBackupTime = "2026-11-20",
            monthZeroBased = java.util.Calendar.NOVEMBER,
            referenceMillis = day21Millis
        )
        assertTrue(alerts.any { it.message.contains("Sugarcane") && it.message.contains("Railway Line 4") })
    }

    @Test
    fun isDailyWageWorker_classifiesDailyAndTemporaryOnly() {
        assertTrue(isDailyWageWorker(Worker(id = 1, name = "A", type = "TEMPORARY", rate = 400.0)))
        assertTrue(isDailyWageWorker(Worker(id = 2, name = "B", type = "DAILY", rate = 450.0)))
        assertTrue(!isDailyWageWorker(Worker(id = 3, name = "C", type = "PERMANENT", rate = 11000.0)))
        assertTrue(!isDailyWageWorker(Worker(id = 4, name = "D", type = "REGULAR", rate = 12000.0)))
        assertTrue(!isDailyWageWorker(Worker(id = 5, name = "E", type = "DRIVER", rate = 14000.0)))
    }

    @Test
    fun dailyWageSparseLogs_preserveFarmActivityAndComputeHalfFullDayPay() {
        val dailyWorker = Worker(id = 10, name = "Ramesh", type = "DAILY", rate = 500.0)
        val logs = listOf(
            DailyLog(
                date = "2026-12-03",
                workerId = 10,
                attendance = 1.0,
                advancePaid = 200.0,
                farmId = 1,
                activityType = "Sowing",
                linkedTxId = 101L
            ),
            DailyLog(
                date = "2026-12-11",
                workerId = 10,
                attendance = 0.5,
                advancePaid = 0.0,
                farmId = 2,
                activityType = "Weeding"
            )
        )

        val report = ReportExporter.buildReportData(dailyWorker, listOf("2026-12"), WorkerReportType.DETAILED, logs)
        assertEquals(1.5, report.totalDaysWorked, 0.001)
        assertEquals(750.0, report.grossSalary, 0.001)
        assertEquals(200.0, report.totalPayments, 0.001)
        assertEquals(550.0, report.netPayable, 0.001)
        assertEquals(1, report.presentCount)
        assertEquals(1, report.halfDayCount)
        assertEquals(0, report.absentCount)
        assertEquals(1, report.paymentLogs.first().farmId)
        assertEquals("Sowing", report.paymentLogs.first().activityType)
    }
}

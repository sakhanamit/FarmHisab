package com.farm.hisab

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.farm.hisab.ui.components.formatYearMonthLabel
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

enum class WorkerReportType(val label: String) {
    BRIEF("Brief Summary"),
    DETAILED("Detailed Report")
}

data class WorkerReportData(
    val worker: Worker,
    val selectedMonths: List<String>,
    val reportType: WorkerReportType,
    val presentCount: Int,
    val halfDayCount: Int,
    val absentCount: Int,
    val totalDaysWorked: Double,
    val grossSalary: Double,
    val totalPayments: Double,
    val netPayable: Double,
    val absentLogs: List<DailyLog>,
    val halfDayLogs: List<DailyLog>,
    val paymentLogs: List<DailyLog>
)

data class GroupLabourReportData(
    val leaderFilter: String?, // null = All Leaders
    val selectedMonths: List<String>,
    val entries: List<GroupLabourEntry>,
    val farmNameById: Map<Int, String>,
    val totalHeadcount: Int,
    val totalWages: Double,
    val distinctLeaderCount: Int,
    val byActivity: List<Triple<String, Int, Double>> // (activity, headcount, wages)
)

data class FarmLandReportEntry(
    val date: String,
    val source: String,      // "Transaction", "Activity", "Farm Labour", "Daily Labour"
    val label: String,
    val amount: Double,      // positive for income, negative for expense
    val detail: String = ""
)

data class FarmLandReportData(
    val farm: FarmPlot?,                 // null = All Farm Lands
    val periodLabel: String,
    val totalIncome: Double,
    val txExpense: Double,
    val activityExpense: Double,
    val labourExpense: Double,           // unlinked labour entries only (no double counting)
    val totalExpense: Double,
    val rawNetProfit: Double,
    val shareAdjustedNetProfit: Double,
    val totalYieldQuintals: Double,
    val activeCrops: List<CropSeason>,
    val entries: List<FarmLandReportEntry>
)

object ReportExporter {
    private val prettyFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy (EEE)", Locale.US)
    private val compactFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM (EEE)", Locale.US)

    fun formatDate(dateStr: String): String {
        return try {
            java.time.LocalDate.parse(dateStr).format(prettyFmt)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun buildReportData(
        worker: Worker,
        selectedMonths: List<String>,
        reportType: WorkerReportType,
        allReportLogs: List<DailyLog>
    ): WorkerReportData {
        val monthSet = selectedMonths.toSet()
        val isPermanent = worker.type == "PERMANENT" || worker.type == "REGULAR" || worker.type == "DRIVER"
        val joiningIso = worker.joiningDate.trim().takeIf { it.length >= 10 }
        val workerLogs = allReportLogs
            .filter {
                it.workerId == worker.id &&
                    (monthSet.isEmpty() || (it.date.length >= 7 && it.date.substring(0, 7) in monthSet)) &&
                    (!isPermanent || joiningIso == null || it.date >= joiningIso)
            }
            .sortedBy { it.date }

        val presentCount = workerLogs.count { it.attendance == 1.0 }
        val halfDayCount = workerLogs.count { it.attendance == 0.5 }
        val absentCount = workerLogs.count { it.attendance == 0.0 }
        val totalDays = workerLogs.sumOf { it.attendance }
        val totalPayments = workerLogs.sumOf { it.advancePaid }
        val gross = if (isPermanent) {
            (worker.rate / 30.0) * totalDays
        } else {
            worker.rate * totalDays
        }

        return WorkerReportData(
            worker = worker,
            selectedMonths = selectedMonths.sorted(),
            reportType = reportType,
            presentCount = presentCount,
            halfDayCount = halfDayCount,
            absentCount = absentCount,
            totalDaysWorked = totalDays,
            grossSalary = gross,
            totalPayments = totalPayments,
            netPayable = gross - totalPayments,
            absentLogs = workerLogs.filter { it.attendance == 0.0 },
            halfDayLogs = workerLogs.filter { it.attendance == 0.5 },
            paymentLogs = workerLogs.filter { it.advancePaid > 0.0 }
        )
    }

    private fun reportsDir(context: Context): File {
        return File(context.cacheDir, "reports").apply { mkdirs() }
    }

    internal fun sanitizeCsvCell(value: String): String {
        val neutralized = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        return "\"${neutralized.replace("\"", "\"\"")}\""
    }

    private fun safeFileName(name: String): String {
        return name.replace(Regex("[^A-Za-z0-9_-]"), "_")
    }

    fun sharePdf(context: Context, data: WorkerReportData) {
        val file = buildWorkerPdfFile(context, data)
        shareFile(context, file, "application/pdf", "Share PDF Report")
    }

    fun downloadPdf(context: Context, data: WorkerReportData) {
        val file = buildWorkerPdfFile(context, data)
        saveToDownloads(context, file, "application/pdf")
    }

    private fun buildWorkerPdfFile(context: Context, data: WorkerReportData): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 44f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 35, 40)
            textSize = 10f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 105, 110)
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(215, 220, 224)
            strokeWidth = 1f
        }
        val boxBgPaint = Paint().apply {
            color = Color.rgb(242, 246, 244)
            style = Paint.Style.FILL
        }
        val tableHeaderBgPaint = Paint().apply {
            color = Color.rgb(232, 240, 236)
            style = Paint.Style.FILL
        }
        val zebraRowPaint = Paint().apply {
            color = Color.rgb(248, 250, 249)
            style = Paint.Style.FILL
        }

        fun drawFooter() {
            canvas.drawText("FarmHisab • Page $pageNumber", margin, pageHeight - 20f, mutedPaint)
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                drawFooter()
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 44f
            }
        }

        fun drawFadedTableSection(
            title: String,
            emptyText: String,
            rows: List<Triple<String, String, String?>>,
            showAmountCol: Boolean
        ) {
            y += 8f
            ensureSpace(44f)
            canvas.drawText(title, margin, y, headingPaint)
            y += 14f
            if (rows.isEmpty()) {
                canvas.drawText(emptyText, margin + 6f, y, mutedPaint)
                y += 18f
                return
            }

            fun drawHeaderRow() {
                canvas.drawRect(margin, y - 12f, margin + contentWidth, y + 6f, tableHeaderBgPaint)
                canvas.drawText("Date", margin + 8f, y, headingPaint)
                canvas.drawText("Notes", margin + 150f, y, headingPaint)
                if (showAmountCol) {
                    canvas.drawText("Amount", margin + contentWidth - 68f, y, headingPaint)
                }
                y += 16f
            }

            drawHeaderRow()
            rows.forEachIndexed { idx, (dateStr, noteStr, amountStr) ->
                if (y > pageHeight - 36f) {
                    drawFooter()
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 38f
                    drawHeaderRow()
                }
                if (idx % 2 == 0) {
                    canvas.drawRect(margin, y - 10f, margin + contentWidth, y + 4f, zebraRowPaint)
                }
                val clippedNote = if (noteStr.length > 52) noteStr.take(49) + "..." else noteStr
                canvas.drawText(dateStr, margin + 8f, y, bodyPaint)
                canvas.drawText(clippedNote, margin + 125f, y, mutedPaint)
                if (showAmountCol && amountStr != null) {
                    canvas.drawText(amountStr, margin + contentWidth - 68f, y, headingPaint)
                }
                y += 13.5f
                canvas.drawLine(margin, y - 9.5f, margin + contentWidth, y - 9.5f, linePaint)
            }
            y += 6f
        }

        val monthsLabel = data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) }
        fun shortDate(dateStr: String): String {
            return try {
                java.time.LocalDate.parse(dateStr).format(compactFmt)
            } catch (_: Exception) {
                dateStr
            }
        }

        // Compact Professional Header
        canvas.drawText("FarmHisab — ${data.reportType.label}", margin, y, titlePaint)
        y += 15f
        val phonePart = if (data.worker.phone.isNotBlank()) " • ${data.worker.phone}" else ""
        val joinedPart = if (data.worker.joiningDate.isNotBlank()) " • Joined ${shortDate(data.worker.joiningDate)}" else ""
        canvas.drawText("${data.worker.name} (${data.worker.type})$phonePart$joinedPart", margin, y, headingPaint)
        y += 13f
        canvas.drawText("Period: $monthsLabel", margin, y, mutedPaint)
        y += 10f

        // Compact Summary Box (combines Full & Half Day Absences cleanly to save space)
        val totalAbsenceDays = data.absentCount + (data.halfDayCount * 0.5)
        val absLabel = if (data.absentCount == 0 && data.halfDayCount == 0) {
            "None"
        } else {
            "${data.absentCount} Full, ${data.halfDayCount} Half (${totalAbsenceDays}d)"
        }
        val boxTop = y
        val boxHeight = 40f
        canvas.drawRoundRect(margin, boxTop, pageWidth - margin, boxTop + boxHeight, 6f, 6f, boxBgPaint)
        canvas.drawText(
            "Present: ${data.totalDaysWorked}d  |  Absences: $absLabel",
            margin + 12f,
            boxTop + 16f,
            bodyPaint
        )
        canvas.drawText(
            "Gross: ₹${data.grossSalary.toInt()}  |  Paid/Adv: ₹${data.totalPayments.toInt()}  |  Net Due: ₹${data.netPayable.toInt()}",
            margin + 12f,
            boxTop + 31f,
            headingPaint
        )
        y = boxTop + boxHeight + 12f

        if (data.reportType == WorkerReportType.DETAILED) {
            canvas.drawLine(margin, y - 6f, pageWidth - margin, y - 6f, linePaint)

            // Combined Full-Day & Half-Day Absences in one compact space-saving section
            val combinedAbsenceRows = (data.absentLogs.map { it to "Full Day" } + data.halfDayLogs.map { it to "Half Day" })
                .sortedBy { it.first.date }
                .map { (log, kind) ->
                    val note = listOfNotNull(
                        kind,
                        log.notes.trim().takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    Triple(shortDate(log.date), note, null)
                }

            drawFadedTableSection(
                title = "ABSENCES & HALF-DAYS (${data.absentLogs.size} Full, ${data.halfDayLogs.size} Half)",
                emptyText = "No full-day or half-day absences recorded.",
                rows = combinedAbsenceRows,
                showAmountCol = false
            )

            drawFadedTableSection(
                title = "PAYMENTS / ADVANCES (${data.paymentLogs.size})",
                emptyText = "No payments recorded.",
                rows = data.paymentLogs.map { log ->
                    Triple(shortDate(log.date), log.notes.ifBlank { "—" }, "₹${log.advancePaid.toInt()}")
                },
                showAmountCol = true
            )
        }

        drawFooter()
        doc.finishPage(page)

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.worker.name)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun shareExcelCsv(context: Context, data: WorkerReportData) {
        val file = buildWorkerCsvFile(context, data)
        shareFile(context, file, "text/csv", "Share Excel (CSV) Report")
    }

    fun downloadExcelCsv(context: Context, data: WorkerReportData) {
        val file = buildWorkerCsvFile(context, data)
        saveToDownloads(context, file, "text/csv")
    }

    private fun buildWorkerCsvFile(context: Context, data: WorkerReportData): File {
        val sb = StringBuilder()
        // UTF-8 BOM for clean Excel rendering of ₹
        sb.append('\uFEFF')
        sb.append("FarmHisab Worker Report,${data.reportType.label}\n")
        sb.append("Worker,${sanitizeCsvCell(data.worker.name)},Type,${data.worker.type}\n")
        if (data.worker.joiningDate.isNotBlank()) {
            sb.append("Date of Joining,${sanitizeCsvCell(data.worker.joiningDate)}\n")
        }
        sb.append("Months,${sanitizeCsvCell(data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) })}\n\n")
        sb.append("Summary Metric,Value\n")
        sb.append("Present Days (incl. Half),${data.totalDaysWorked} (${data.presentCount} Full + ${data.halfDayCount} Half)\n")
        sb.append("Absences (Full / Half),${data.absentCount} Full / ${data.halfDayCount} Half (${data.absentCount + data.halfDayCount * 0.5}d)\n")
        sb.append("Total Days Worked,${data.totalDaysWorked}\n")
        sb.append("Gross Wages,₹${data.grossSalary.toInt()}\n")
        sb.append("Total Payments,₹${data.totalPayments.toInt()}\n")
        sb.append("Net Balance Due,₹${data.netPayable.toInt()}\n")

        if (data.reportType == WorkerReportType.DETAILED) {
            sb.append("\nCategory,Date,Amount,Notes\n")
            val combinedAbs = (data.absentLogs.map { it to "Absence (Full Day)" } + data.halfDayLogs.map { it to "Absence (Half Day)" })
                .sortedBy { it.first.date }
            combinedAbs.forEach { (log, kind) ->
                sb.append("$kind,${log.date},0,${sanitizeCsvCell(log.notes)}\n")
            }
            data.paymentLogs.forEach { log ->
                sb.append("Payment,${log.date},${log.advancePaid.toInt()},${sanitizeCsvCell(log.notes)}\n")
            }
        }

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.worker.name)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    // --- Group / Farm Labour Reports (Gang Leaders) ---
    fun buildGroupLabourReportData(
        leaderFilter: String?,
        selectedMonths: List<String>,
        allEntries: List<GroupLabourEntry>,
        farms: List<FarmPlot>
    ): GroupLabourReportData {
        val monthSet = selectedMonths.toSet()
        val filtered = allEntries
            .filter { entry ->
                val matchesMonth = monthSet.isEmpty() ||
                    (entry.date.length >= 7 && entry.date.substring(0, 7) in monthSet)
                val matchesLeader = leaderFilter.isNullOrBlank() ||
                    entry.groupLeaderName.equals(leaderFilter, ignoreCase = true)
                matchesMonth && matchesLeader
            }
            .sortedWith(compareBy<GroupLabourEntry> { it.date }.thenBy { it.id })
        val farmMap = farms.associate { it.id to it.name }
        val byActivity = filtered
            .groupBy { it.activityType.trim().ifBlank { "General" } }
            .entries
            .map { (act, list) -> Triple(act, list.sumOf { it.headcount }, list.sumOf { it.totalDailyWage }) }
            .sortedByDescending { it.third }

        return GroupLabourReportData(
            leaderFilter = leaderFilter?.takeIf { it.isNotBlank() },
            selectedMonths = selectedMonths.sorted(),
            entries = filtered,
            farmNameById = farmMap,
            totalHeadcount = filtered.sumOf { it.headcount },
            totalWages = filtered.sumOf { it.totalDailyWage },
            distinctLeaderCount = filtered.map { it.groupLeaderName.trim().lowercase() }.distinct().size,
            byActivity = byActivity
        )
    }

    fun shareGroupLabourPdf(context: Context, data: GroupLabourReportData) {
        val file = buildGroupLabourPdfFile(context, data)
        shareFile(context, file, "application/pdf", "Share Farm Labour PDF")
    }

    fun downloadGroupLabourPdf(context: Context, data: GroupLabourReportData) {
        val file = buildGroupLabourPdfFile(context, data)
        saveToDownloads(context, file, "application/pdf")
    }

    private fun buildGroupLabourPdfFile(context: Context, data: GroupLabourReportData): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 44f

        val titlePaint = Paint().apply {
            color = Color.rgb(35, 93, 58)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(35, 93, 58)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 35, 40)
            textSize = 9.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 105, 110)
            textSize = 9f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(215, 220, 224)
            strokeWidth = 1f
        }
        val boxBgPaint = Paint().apply {
            color = Color.rgb(232, 243, 236)
            style = Paint.Style.FILL
        }
        val zebraPaint = Paint().apply {
            color = Color.rgb(248, 250, 249)
            style = Paint.Style.FILL
        }

        fun nextPage() {
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 44f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) nextPage()
        }

        val label = data.leaderFilter ?: "All Group Leaders"
        canvas.drawText("FarmHisab • Farm Labour Report", margin, y, titlePaint)
        y += 18f
        canvas.drawText(
            "$label  •  ${data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) }}",
            margin, y, mutedPaint
        )
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 16f

        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 50f, 10f, 10f, boxBgPaint)
        canvas.drawText("Total Wages: ₹${data.totalWages.toInt()}", margin + 14f, y + 22f, headingPaint)
        canvas.drawText("Total Workers: ${data.totalHeadcount}", margin + 200f, y + 22f, headingPaint)
        canvas.drawText("Leaders: ${data.distinctLeaderCount}", margin + 360f, y + 22f, headingPaint)
        canvas.drawText("Entries: ${data.entries.size}", margin + 14f, y + 40f, mutedPaint)
        y += 66f

        if (data.byActivity.isNotEmpty()) {
            canvas.drawText("Activity Breakdown", margin, y, headingPaint)
            y += 14f
            data.byActivity.forEachIndexed { idx, (act, hc, wage) ->
                ensureSpace(20f)
                if (idx % 2 == 1) canvas.drawRect(margin, y - 10f, pageWidth - margin, y + 6f, zebraPaint)
                canvas.drawText(act.take(28), margin + 8f, y, bodyPaint)
                canvas.drawText("$hc workers", margin + 240f, y, mutedPaint)
                canvas.drawText("₹${wage.toInt()}", pageWidth - margin - 70f, y, headingPaint)
                y += 16f
            }
            y += 10f
        }

        ensureSpace(32f)
        canvas.drawText("Work Log", margin, y, headingPaint)
        y += 14f
        canvas.drawLine(margin, y - 8f, pageWidth - margin, y - 8f, linePaint)
        data.entries.forEachIndexed { idx, entry ->
            ensureSpace(20f)
            if (idx % 2 == 1) canvas.drawRect(margin, y - 10f, pageWidth - margin, y + 7f, zebraPaint)
            val farmName = data.farmNameById[entry.farmId] ?: "Farm"
            canvas.drawText(entry.date, margin + 4f, y, mutedPaint)
            canvas.drawText(entry.groupLeaderName.take(18), margin + 74f, y, bodyPaint)
            canvas.drawText("${entry.headcount}w", margin + 190f, y, bodyPaint)
            canvas.drawText(entry.activityType.take(16), margin + 226f, y, bodyPaint)
            canvas.drawText(farmName.take(16), margin + 332f, y, mutedPaint)
            canvas.drawText("₹${entry.totalDailyWage.toInt()}", pageWidth - margin - 62f, y, headingPaint)
            y += 17f
        }

        doc.finishPage(page)
        val file = File(reportsDir(context), "FarmHisab_FarmLabour_${safeFileName(label)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun shareGroupLabourCsv(context: Context, data: GroupLabourReportData) {
        val file = buildGroupLabourCsvFile(context, data)
        shareFile(context, file, "text/csv", "Share Farm Labour CSV")
    }

    fun downloadGroupLabourCsv(context: Context, data: GroupLabourReportData) {
        val file = buildGroupLabourCsvFile(context, data)
        saveToDownloads(context, file, "text/csv")
    }

    private fun buildGroupLabourCsvFile(context: Context, data: GroupLabourReportData): File {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("FarmHisab Farm Labour Report\n")
        sb.append("Leader,${sanitizeCsvCell(data.leaderFilter ?: "All Leaders")}\n")
        sb.append("Months,${sanitizeCsvCell(data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) })}\n\n")
        sb.append("Total Entries,${data.entries.size}\n")
        sb.append("Total Workers (Headcount),${data.totalHeadcount}\n")
        sb.append("Distinct Leaders,${data.distinctLeaderCount}\n")
        sb.append("Total Wages,₹${data.totalWages.toInt()}\n\n")
        sb.append("Date,Group Leader,Headcount,Activity,Farm,Wage,Notes\n")
        data.entries.forEach { entry ->
            val farmName = data.farmNameById[entry.farmId] ?: ""
            sb.append(
                listOf(
                    entry.date,
                    sanitizeCsvCell(entry.groupLeaderName),
                    entry.headcount.toString(),
                    sanitizeCsvCell(entry.activityType),
                    sanitizeCsvCell(farmName),
                    entry.totalDailyWage.toInt().toString(),
                    sanitizeCsvCell(entry.notes)
                ).joinToString(",")
            ).append('\n')
        }
        val label = data.leaderFilter ?: "All"
        val file = File(reportsDir(context), "FarmHisab_FarmLabour_${safeFileName(label)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareFarmFinancialPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<Pair<String, String>>
    ) {
        val file = buildFarmFinancialPdfFile(context, title, subtitle, lines)
        shareFile(context, file, "application/pdf", "Share $title PDF")
    }

    fun downloadFarmFinancialPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<Pair<String, String>>
    ) {
        val file = buildFarmFinancialPdfFile(context, title, subtitle, lines)
        saveToDownloads(context, file, "application/pdf")
    }

    private fun buildFarmFinancialPdfFile(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<Pair<String, String>>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 44f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 105, 110)
            textSize = 10f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(30, 35, 40)
            textSize = 10.5f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(225, 228, 232)
            strokeWidth = 0.8f
        }

        canvas.drawText("FarmHisab — $title", margin, y, titlePaint)
        y += 18f
        canvas.drawText(subtitle, margin, y, subPaint)
        y += 12f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 20f

        lines.forEach { (left, right) ->
            if (y > pageHeight - 44f) {
                canvas.drawText("FarmHisab • Page $pageNumber", margin, pageHeight - 20f, subPaint)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 44f
            }
            val clippedLeft = if (left.length > 50) left.take(49) + "…" else left
            canvas.drawText(clippedLeft, margin, y, labelPaint)
            canvas.drawText(right, pageWidth - margin - valuePaint.measureText(right), y, valuePaint)
            y += 14f
            canvas.drawLine(margin, y - 6f, pageWidth - margin, y - 6f, linePaint)
            y += 6f
        }

        canvas.drawText("FarmHisab • Page $pageNumber", margin, pageHeight - 20f, subPaint)
        doc.finishPage(page)
        val file = File(reportsDir(context), "FarmHisab_${safeFileName(title)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    data class BankStatementEntry(
        val date: String,
        val particulars: String,
        val credit: Double,
        val debit: Double,
        val balance: Double
    )

    data class BankStatementData(
        val title: String,
        val accountLabel: String,
        val periodLabel: String,
        val openingBalance: Double,
        val totalCredits: Double,
        val totalDebits: Double,
        val closingBalance: Double,
        val entries: List<BankStatementEntry>
    )

    fun shareBankStatementPdf(context: Context, data: BankStatementData) {
        val file = buildBankStatementPdfFile(context, data)
        shareFile(context, file, "application/pdf", "Share ${data.title} PDF")
    }

    fun downloadBankStatementPdf(context: Context, data: BankStatementData) {
        val file = buildBankStatementPdfFile(context, data)
        saveToDownloads(context, file, "application/pdf")
    }

    private fun buildBankStatementPdfFile(context: Context, data: BankStatementData): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 35, 40)
            textSize = 9.5f
            isAntiAlias = true
        }
        val creditPaint = Paint(bodyPaint).apply { color = Color.rgb(20, 120, 60) }
        val debitPaint = Paint(bodyPaint).apply { color = Color.rgb(180, 40, 40) }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 105, 110)
            textSize = 9f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(218, 222, 226)
            strokeWidth = 0.8f
        }
        val boxBgPaint = Paint().apply {
            color = Color.rgb(242, 246, 244)
            style = Paint.Style.FILL
        }
        val tableHeaderBgPaint = Paint().apply {
            color = Color.rgb(232, 240, 236)
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 44f

        canvas.drawText("FarmHisab — ${data.title}", margin, y, titlePaint)
        y += 18f
        canvas.drawText("Account: ${data.accountLabel}   |   Period: ${data.periodLabel}", margin, y, mutedPaint)
        y += 12f

        // Account Summary Box
        val boxTop = y
        val boxHeight = 44f
        canvas.drawRoundRect(margin, boxTop, pageWidth - margin, boxTop + boxHeight, 8f, 8f, boxBgPaint)
        canvas.drawText("Opening: ₹${data.openingBalance.toInt()}", margin + 12f, boxTop + 18f, bodyPaint)
        canvas.drawText("Credits: +₹${data.totalCredits.toInt()}", margin + 140f, boxTop + 18f, creditPaint)
        canvas.drawText("Debits: -₹${data.totalDebits.toInt()}", margin + 275f, boxTop + 18f, debitPaint)
        canvas.drawText("Closing Balance: ₹${data.closingBalance.toInt()}", margin + 12f, boxTop + 35f, headingPaint)
        y = boxTop + boxHeight + 18f

        fun drawTableHeader() {
            canvas.drawRect(margin, y - 12f, margin + contentWidth, y + 6f, tableHeaderBgPaint)
            canvas.drawText("Date", margin + 6f, y, headingPaint)
            canvas.drawText("Particulars", margin + 78f, y, headingPaint)
            canvas.drawText("Credit (+)", margin + 305f, y, headingPaint)
            canvas.drawText("Debit (-)", margin + 378f, y, headingPaint)
            canvas.drawText("Balance", margin + 450f, y, headingPaint)
            y += 16f
        }

        drawTableHeader()

        if (data.entries.isEmpty()) {
            canvas.drawText("No transactions recorded for the selected period.", margin + 6f, y + 4f, mutedPaint)
        } else {
            data.entries.forEach { entry ->
                if (y > pageHeight - 44f) {
                    canvas.drawText("FarmHisab • Page $pageNumber", margin, pageHeight - 20f, mutedPaint)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 44f
                    drawTableHeader()
                }
                val part = if (entry.particulars.length > 36) entry.particulars.take(33) + "..." else entry.particulars
                canvas.drawText(entry.date, margin + 6f, y, bodyPaint)
                canvas.drawText(part, margin + 78f, y, bodyPaint)
                canvas.drawText(if (entry.credit > 0.0) "+₹${entry.credit.toInt()}" else "-", margin + 305f, y, creditPaint)
                canvas.drawText(if (entry.debit > 0.0) "-₹${entry.debit.toInt()}" else "-", margin + 378f, y, debitPaint)
                canvas.drawText("₹${entry.balance.toInt()}", margin + 450f, y, bodyPaint)
                y += 16f
                canvas.drawLine(margin, y - 10f, margin + contentWidth, y - 10f, linePaint)
            }
        }

        canvas.drawText("FarmHisab • Page $pageNumber", margin, pageHeight - 20f, mutedPaint)
        doc.finishPage(page)

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.title)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private fun saveToDownloads(context: Context, sourceFile: File, mimeType: String) {
        try {
            val fileName = sourceFile.name
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
            } else {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    if (context is Activity) {
                        ActivityCompat.requestPermissions(
                            context,
                            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                            1001
                        )
                    }
                    Toast.makeText(
                        context,
                        "Please allow storage permission and tap Download again",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                downloadsDir.mkdirs()
                val dest = File(downloadsDir, fileName)
                sourceFile.copyTo(dest, overwrite = true)
            }
            Toast.makeText(context, "Saved to Downloads/$fileName", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildFarmLandReportData(
        farm: FarmPlot?,
        periodLabel: String,
        allFarms: List<FarmPlot>,
        crops: List<CropSeason>,
        transactions: List<FarmTransaction>,
        activities: List<FarmActivity>,
        groupLabourEntries: List<GroupLabourEntry>,
        dailyLogs: List<DailyLog>,
        workers: List<Worker>,
        shareAdjusted: (Double, FarmPlot?) -> Double
    ): FarmLandReportData {
        val targetFarmIds = if (farm != null) setOf(farm.id) else allFarms.map { it.id }.toSet()
        val relevantCrops = crops.filter { !it.isArchived && it.farmId != null && it.farmId in targetFarmIds }
        val cropIds = relevantCrops.map { it.id }.toSet()
        val farmTxs = transactions.filter { it.farmId != null && it.farmId in targetFarmIds }
        val linkedTxIds = farmTxs.map { it.id.toLong() }.toSet()
        val relevantActivities = activities.filter { it.cropSeasonId in cropIds }
        val relevantGroupLabour = groupLabourEntries.filter { it.farmId in targetFarmIds }
        val relevantDailyLogs = dailyLogs.filter { it.farmId != null && it.farmId in targetFarmIds }
        val workerNameById = workers.associateBy({ it.id }, { it.name })
        val farmNameById = allFarms.associateBy({ it.id }, { it.name })

        val totalIncome = farmTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
        val txExpense = farmTxs.filter { it.type != "INCOME" }.sumOf { it.totalAmount }
        val activityExpense = relevantActivities.sumOf { it.cost }
        val unlinkedGroupExpense = relevantGroupLabour
            .filter { it.linkedTxId == null || it.linkedTxId !in linkedTxIds }
            .sumOf { it.totalDailyWage }
        val unlinkedDailyExpense = relevantDailyLogs
            .filter { it.linkedTxId == null || it.linkedTxId !in linkedTxIds }
            .sumOf { it.advancePaid }
        val labourExpense = unlinkedGroupExpense + unlinkedDailyExpense
        val totalExpense = txExpense + activityExpense + labourExpense
        val rawNetProfit = totalIncome - totalExpense

        val shareAdjustedNet = if (farm != null) {
            shareAdjusted(rawNetProfit, farm)
        } else {
            // Compute share-adjusted profit per farm when viewing all farm lands
            allFarms.sumOf { f ->
                val fCropIds = crops.filter { !it.isArchived && it.farmId == f.id }.map { it.id }.toSet()
                val fTxs = farmTxs.filter { it.farmId == f.id }
                val fLinkedTxIds = fTxs.map { it.id.toLong() }.toSet()
                val fInc = fTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
                val fExp = fTxs.filter { it.type != "INCOME" }.sumOf { it.totalAmount } +
                    relevantActivities.filter { it.cropSeasonId in fCropIds }.sumOf { it.cost } +
                    relevantGroupLabour.filter { it.farmId == f.id && (it.linkedTxId == null || it.linkedTxId !in fLinkedTxIds) }.sumOf { it.totalDailyWage } +
                    relevantDailyLogs.filter { it.farmId == f.id && (it.linkedTxId == null || it.linkedTxId !in fLinkedTxIds) }.sumOf { it.advancePaid }
                shareAdjusted(fInc - fExp, f)
            }
        }

        val entries = mutableListOf<FarmLandReportEntry>()
        farmTxs.forEach { tx ->
            val fTag = if (farm == null) tx.farmId?.let { farmNameById[it] }?.let { "$it • " }.orEmpty() else ""
            entries.add(
                FarmLandReportEntry(
                    date = tx.date,
                    source = "Transaction",
                    label = "$fTag${tx.category}",
                    amount = if (tx.type == "INCOME") tx.totalAmount else -tx.totalAmount,
                    detail = tx.notes
                )
            )
        }
        relevantActivities.forEach { act ->
            val crop = relevantCrops.find { it.id == act.cropSeasonId }
            val fName = crop?.farmId?.let { farmNameById[it] }
            val prefix = if (farm == null && fName != null) "$fName • " else ""
            entries.add(
                FarmLandReportEntry(
                    date = act.date,
                    source = "Activity",
                    label = "$prefix${act.activityType}${crop?.let { " (${it.cropName})" }.orEmpty()}",
                    amount = -act.cost,
                    detail = act.notes
                )
            )
        }
        relevantGroupLabour
            .filter { it.linkedTxId == null || it.linkedTxId !in linkedTxIds }
            .forEach { g ->
                val prefix = if (farm == null) farmNameById[g.farmId]?.let { "$it • " }.orEmpty() else ""
                entries.add(
                    FarmLandReportEntry(
                        date = g.date,
                        source = "Farm Labour",
                        label = "$prefix${g.groupLeaderName} (${g.headcount} workers)",
                        amount = -g.totalDailyWage,
                        detail = listOf(g.activityType, g.notes).filter { it.isNotBlank() }.joinToString(" • ")
                    )
                )
            }
        relevantDailyLogs
            .filter { it.advancePaid > 0.0 && (it.linkedTxId == null || it.linkedTxId !in linkedTxIds) }
            .forEach { log ->
                val wName = workerNameById[log.workerId] ?: "Worker"
                val prefix = if (farm == null) log.farmId?.let { farmNameById[it] }?.let { "$it • " }.orEmpty() else ""
                entries.add(
                    FarmLandReportEntry(
                        date = log.date,
                        source = "Daily Labour",
                        label = "$prefix$wName",
                        amount = -log.advancePaid,
                        detail = listOf(log.activityType, log.notes).filter { it.isNotBlank() }.joinToString(" • ")
                    )
                )
            }

        return FarmLandReportData(
            farm = farm,
            periodLabel = periodLabel,
            totalIncome = totalIncome,
            txExpense = txExpense,
            activityExpense = activityExpense,
            labourExpense = labourExpense,
            totalExpense = totalExpense,
            rawNetProfit = rawNetProfit,
            shareAdjustedNetProfit = shareAdjustedNet,
            totalYieldQuintals = relevantCrops.sumOf { it.yieldQuintals },
            activeCrops = relevantCrops,
            entries = entries.sortedByDescending { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
        )
    }

    fun shareFarmLandPdf(context: Context, data: FarmLandReportData) {
        val file = buildFarmLandPdfFile(context, data)
        shareFile(context, file, "application/pdf", "Share Farm Land Report PDF")
    }

    fun downloadFarmLandPdf(context: Context, data: FarmLandReportData) {
        val file = buildFarmLandPdfFile(context, data)
        saveToDownloads(context, file, "application/pdf")
    }

    private fun buildFarmLandPdfFile(context: Context, data: FarmLandReportData): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#235D3A"); textSize = 16f; isFakeBoldText = true
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181D24"); textSize = 11f; isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181D24"); textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#68707A"); textSize = 8.5f
        }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E7B47"); textSize = 9.5f; isFakeBoldText = true
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B84A22"); textSize = 9.5f; isFakeBoldText = true
        }
        val headerBg = Paint().apply { color = Color.parseColor("#F2ECE1") }
        val linePaint = Paint().apply { color = Color.parseColor("#E6DFD2"); strokeWidth = 0.8f }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 44f

        fun nextPage() {
            canvas.drawText("Generated offline by FarmHisab • Page $pageNum", margin, pageHeight - 20f, mutedPaint)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 44f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) nextPage()
        }

        val farmTitle = data.farm?.name ?: "All Farm Lands"
        canvas.drawText("FarmHisab — Farm Land Report", margin, y, titlePaint)
        y += 18f
        canvas.drawText(farmTitle, margin, y, headingPaint)
        y += 14f
        val profile = data.farm?.let {
            val tenureLabel = if (it.tenure == "Shared") "Shared (${it.sharePercent}%)" else it.tenure
            listOf(it.area, it.location, tenureLabel).filter { s -> s.isNotBlank() }.joinToString(" • ")
        } ?: "${data.activeCrops.size} active crop seasons"
        canvas.drawText("$profile • Period: ${data.periodLabel}", margin, y, mutedPaint)
        y += 16f

        // Summary box
        canvas.drawRect(margin, y, margin + contentWidth, y + 66f, headerBg)
        canvas.drawText("Total Income: ₹${data.totalIncome.toInt()}", margin + 10f, y + 18f, greenPaint)
        canvas.drawText("Total Expenses: ₹${data.totalExpense.toInt()}", margin + 200f, y + 18f, redPaint)
        canvas.drawText("Yield: ${String.format(Locale.US, "%.1f", data.totalYieldQuintals)} qtl", margin + 400f, y + 18f, headingPaint)
        canvas.drawText("Transactions: ₹${data.txExpense.toInt()}  •  Activities: ₹${data.activityExpense.toInt()}  •  Extra Labour: ₹${data.labourExpense.toInt()}", margin + 10f, y + 36f, mutedPaint)
        val netLabel = if (data.farm?.tenure == "Shared") {
            "Net P/L (Raw ₹${data.rawNetProfit.toInt()} • Share ${data.farm.sharePercent}%): ₹${data.shareAdjustedNetProfit.toInt()}"
        } else {
            "Net Profit / Loss: ₹${data.shareAdjustedNetProfit.toInt()}"
        }
        canvas.drawText(netLabel, margin + 10f, y + 54f, if (data.shareAdjustedNetProfit >= 0) greenPaint else redPaint)
        y += 84f

        if (data.activeCrops.isNotEmpty()) {
            canvas.drawText("Active Crops", margin, y, headingPaint)
            y += 14f
            data.activeCrops.forEach { crop ->
                ensureSpace(16f)
                val cropMeta = listOf(crop.seasonName, crop.sowingDate.takeIf { it.isNotBlank() }?.let { "Sown $it" }).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")
                canvas.drawText("• ${crop.cropName}${if (cropMeta.isNotBlank()) " — $cropMeta" else ""}", margin + 6f, y, bodyPaint)
                y += 14f
            }
            y += 8f
        }

        // Detailed entries table
        ensureSpace(40f)
        canvas.drawRect(margin, y, margin + contentWidth, y + 18f, headerBg)
        canvas.drawText("Date", margin + 6f, y + 12f, headingPaint)
        canvas.drawText("Type", margin + 80f, y + 12f, headingPaint)
        canvas.drawText("Particulars", margin + 155f, y + 12f, headingPaint)
        canvas.drawText("Amount", margin + contentWidth - 65f, y + 12f, headingPaint)
        y += 28f

        if (data.entries.isEmpty()) {
            canvas.drawText("No farm land entries found for this period.", margin + 6f, y, mutedPaint)
        } else {
            data.entries.forEach { entry ->
                ensureSpace(18f)
                canvas.drawText(entry.date.take(10), margin + 6f, y, mutedPaint)
                canvas.drawText(entry.source.take(12), margin + 80f, y, bodyPaint)
                val desc = if (entry.detail.isNotBlank()) "${entry.label} — ${entry.detail}" else entry.label
                canvas.drawText(desc.take(44), margin + 155f, y, bodyPaint)
                val amtStr = when {
                    entry.amount > 0.0 -> "+₹${entry.amount.toInt()}"
                    entry.amount < 0.0 -> "-₹${kotlin.math.abs(entry.amount).toInt()}"
                    else -> "No cost"
                }
                val amtPaint = when {
                    entry.amount > 0.0 -> greenPaint
                    entry.amount < 0.0 -> redPaint
                    else -> mutedPaint
                }
                canvas.drawText(amtStr, margin + contentWidth - 65f, y, amtPaint)
                y += 14f
                canvas.drawLine(margin, y - 9f, margin + contentWidth, y - 9f, linePaint)
            }
        }

        canvas.drawText("Generated offline by FarmHisab • Page $pageNum", margin, pageHeight - 20f, mutedPaint)
        doc.finishPage(page)

        val file = File(reportsDir(context), "FarmHisab_FarmLand_${safeFileName(farmTitle)}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun shareFarmLandCsv(context: Context, data: FarmLandReportData) {
        val file = buildFarmLandCsvFile(context, data)
        shareFile(context, file, "text/csv", "Share Farm Land Report CSV")
    }

    fun downloadFarmLandCsv(context: Context, data: FarmLandReportData) {
        val file = buildFarmLandCsvFile(context, data)
        saveToDownloads(context, file, "text/csv")
    }

    private fun buildFarmLandCsvFile(context: Context, data: FarmLandReportData): File {
        val farmTitle = data.farm?.name ?: "All Farm Lands"
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("FarmHisab Farm Land Report\n")
        sb.append("Farm Land,${sanitizeCsvCell(farmTitle)}\n")
        sb.append("Period,${sanitizeCsvCell(data.periodLabel)}\n")
        if (data.farm != null) {
            sb.append("Area,${sanitizeCsvCell(data.farm.area)}\n")
            sb.append("Tenure,${sanitizeCsvCell(data.farm.tenure)}\n")
            sb.append("Share Percent,${data.farm.sharePercent}%\n")
        }
        sb.append("\nTotal Income,₹${data.totalIncome.toInt()}\n")
        sb.append("Transaction Expenses,₹${data.txExpense.toInt()}\n")
        sb.append("Activity Expenses,₹${data.activityExpense.toInt()}\n")
        sb.append("Extra Labour Expenses,₹${data.labourExpense.toInt()}\n")
        sb.append("Total Expenses,₹${data.totalExpense.toInt()}\n")
        sb.append("Net P/L (Share Adjusted),₹${data.shareAdjustedNetProfit.toInt()}\n")
        sb.append("Total Yield (qtl),${data.totalYieldQuintals}\n\n")
        sb.append("Date,Source,Particulars,Amount,Notes\n")
        data.entries.forEach { e ->
            sb.append(
                listOf(
                    e.date,
                    sanitizeCsvCell(e.source),
                    sanitizeCsvCell(e.label),
                    e.amount.toInt().toString(),
                    sanitizeCsvCell(e.detail)
                ).joinToString(",")
            ).append('\n')
        }
        val file = File(reportsDir(context), "FarmHisab_FarmLand_${safeFileName(farmTitle)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}

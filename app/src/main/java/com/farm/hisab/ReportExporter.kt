package com.farm.hisab

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.farm.hisab.ui.components.formatYearMonthLabel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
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

object ReportExporter {
    private val rawFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val prettyFmt = SimpleDateFormat("dd MMM yyyy (EEE)", Locale.getDefault())

    fun formatDate(dateStr: String): String {
        return try {
            val d = rawFmt.parse(dateStr)
            if (d != null) prettyFmt.format(d) else dateStr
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
        val workerLogs = allReportLogs
            .filter {
                it.workerId == worker.id &&
                    (monthSet.isEmpty() || (it.date.length >= 7 && it.date.substring(0, 7) in monthSet))
            }
            .sortedBy { it.date }

        val presentCount = workerLogs.count { it.attendance == 1.0 }
        val halfDayCount = workerLogs.count { it.attendance == 0.5 }
        val absentCount = workerLogs.count { it.attendance == 0.0 }
        val totalDays = workerLogs.sumOf { it.attendance }
        val totalPayments = workerLogs.sumOf { it.advancePaid }
        val gross = if (worker.type == "PERMANENT" || worker.type == "REGULAR") {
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
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val contentWidth = pageWidth - margin * 2f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 34f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 9f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 100, 100)
            textSize = 8.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(215, 215, 215)
            strokeWidth = 0.8f
        }
        val boxBgPaint = Paint().apply {
            color = Color.rgb(245, 246, 247)
            style = Paint.Style.FILL
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 28f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 34f
            }
        }

        fun drawCompactGridSection(title: String, emptyText: String, items: List<String>, columns: Int) {
            ensureSpace(24f)
            canvas.drawText(title, margin, y, headingPaint)
            y += 12f
            if (items.isEmpty()) {
                canvas.drawText(emptyText, margin + 4f, y, mutedPaint)
                y += 14f
                return
            }
            val colWidth = contentWidth / columns
            val rowHeight = 11.5f
            var col = 0
            items.forEach { entry ->
                if (col == 0) ensureSpace(rowHeight + 2f)
                val x = margin + col * colWidth
                val maxChars = if (columns == 3) 26 else 42
                val clipped = if (entry.length > maxChars) entry.take(maxChars - 1) + "…" else entry
                canvas.drawText(clipped, x, y, bodyPaint)
                col++
                if (col >= columns) {
                    col = 0
                    y += rowHeight
                }
            }
            if (col != 0) y += rowHeight
            y += 8f
        }

        val monthsLabel = data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) }
        val compactDateFmt = SimpleDateFormat("dd MMM (EEE)", Locale.getDefault())
        fun shortDate(dateStr: String): String {
            return try {
                val d = rawFmt.parse(dateStr)
                if (d != null) compactDateFmt.format(d) else dateStr
            } catch (_: Exception) {
                dateStr
            }
        }

        // Compact Header
        canvas.drawText("FarmHisab — ${data.reportType.label}", margin, y, titlePaint)
        y += 14f
        val phonePart = if (data.worker.phone.isNotBlank()) " • ${data.worker.phone}" else ""
        canvas.drawText("${data.worker.name} (${data.worker.type})$phonePart", margin, y, headingPaint)
        y += 12f
        canvas.drawText("Period: $monthsLabel", margin, y, mutedPaint)
        y += 8f

        // Compact Summary Box
        val boxTop = y
        val boxHeight = 38f
        canvas.drawRoundRect(margin, boxTop, pageWidth - margin, boxTop + boxHeight, 6f, 6f, boxBgPaint)
        canvas.drawText(
            "Present: ${data.presentCount}d   |   Half: ${data.halfDayCount}d   |   Absent: ${data.absentCount}d   |   Total Worked: ${data.totalDaysWorked}d",
            margin + 10f,
            boxTop + 14f,
            bodyPaint
        )
        canvas.drawText(
            "Gross Wages: ₹${data.grossSalary.toInt()}   |   Payments: ₹${data.totalPayments.toInt()}   |   Net Balance Due: ₹${data.netPayable.toInt()}",
            margin + 10f,
            boxTop + 29f,
            headingPaint
        )
        y = boxTop + boxHeight + 14f

        if (data.reportType == WorkerReportType.DETAILED) {
            canvas.drawLine(margin, y - 6f, pageWidth - margin, y - 6f, linePaint)

            drawCompactGridSection(
                title = "ABSENT DATES (${data.absentLogs.size})",
                emptyText = "No absences recorded.",
                items = data.absentLogs.map { log ->
                    val note = if (log.notes.isNotBlank()) " (${log.notes})" else ""
                    "• ${shortDate(log.date)}$note"
                },
                columns = 3
            )

            drawCompactGridSection(
                title = "HALF-DAY DATES (${data.halfDayLogs.size})",
                emptyText = "No half days recorded.",
                items = data.halfDayLogs.map { log ->
                    val note = if (log.notes.isNotBlank()) " (${log.notes})" else ""
                    "• ${shortDate(log.date)}$note"
                },
                columns = 3
            )

            drawCompactGridSection(
                title = "PAYMENTS / ADVANCES (${data.paymentLogs.size})",
                emptyText = "No payments recorded.",
                items = data.paymentLogs.map { log ->
                    val note = if (log.notes.isNotBlank()) " (${log.notes})" else ""
                    "• ${shortDate(log.date)}: ₹${log.advancePaid.toInt()}$note"
                },
                columns = 2
            )
        }

        doc.finishPage(page)

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.worker.name)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        shareFile(context, file, "application/pdf", "Share PDF Report")
    }

    fun shareExcelCsv(context: Context, data: WorkerReportData) {
        val sb = StringBuilder()
        // UTF-8 BOM for clean Excel rendering of ₹
        sb.append('\uFEFF')
        sb.append("FarmHisab Worker Report,${data.reportType.label}\n")
        sb.append("Worker,${sanitizeCsvCell(data.worker.name)},Type,${data.worker.type}\n")
        sb.append("Months,${sanitizeCsvCell(data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) })}\n\n")
        sb.append("Summary Metric,Value\n")
        sb.append("Present Days,${data.presentCount}\n")
        sb.append("Half Days,${data.halfDayCount}\n")
        sb.append("Absent Days,${data.absentCount}\n")
        sb.append("Total Days Worked,${data.totalDaysWorked}\n")
        sb.append("Gross Wages,₹${data.grossSalary.toInt()}\n")
        sb.append("Total Payments,₹${data.totalPayments.toInt()}\n")
        sb.append("Net Balance Due,₹${data.netPayable.toInt()}\n")

        if (data.reportType == WorkerReportType.DETAILED) {
            sb.append("\nCategory,Date,Amount,Notes\n")
            data.absentLogs.forEach { log ->
                sb.append("Absent,${log.date},0,${sanitizeCsvCell(log.notes)}\n")
            }
            data.halfDayLogs.forEach { log ->
                sb.append("Half Day,${log.date},0,${sanitizeCsvCell(log.notes)}\n")
            }
            data.paymentLogs.forEach { log ->
                sb.append("Payment,${log.date},${log.advancePaid.toInt()},${sanitizeCsvCell(log.notes)}\n")
            }
        }

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.worker.name)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)

        shareFile(context, file, "text/csv", "Share Excel (CSV) Report")
    }

    fun shareFarmFinancialPdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<Pair<String, String>>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 40f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 17f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 100, 100)
            textSize = 10f
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 10.5f
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(225, 225, 225)
            strokeWidth = 0.8f
        }

        canvas.drawText("FarmHisab — $title", margin, y, titlePaint)
        y += 16f
        canvas.drawText(subtitle, margin, y, subPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 18f

        lines.forEach { (left, right) ->
            if (y > pageHeight - 36f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 40f
            }
            val clippedLeft = if (left.length > 52) left.take(51) + "…" else left
            canvas.drawText(clippedLeft, margin, y, labelPaint)
            canvas.drawText(right, pageWidth - margin - valuePaint.measureText(right), y, valuePaint)
            y += 16f
        }

        doc.finishPage(page)
        val file = File(reportsDir(context), "FarmHisab_${safeFileName(title)}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share $title PDF")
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

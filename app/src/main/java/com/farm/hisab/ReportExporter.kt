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
        val workerLogs = allReportLogs
            .filter { it.workerId == worker.id }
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

    private fun safeFileName(name: String): String {
        return name.replace(Regex("[^A-Za-z0-9_-]"), "_")
    }

    fun sharePdf(context: Context, data: WorkerReportData) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(17, 56, 43)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 11f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 100, 100)
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(220, 220, 220)
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        val monthsLabel = data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) }

        canvas.drawText("FarmHisab — ${data.reportType.label}", margin, y, titlePaint)
        y += 20f
        canvas.drawText("Worker: ${data.worker.name} (${data.worker.type})", margin, y, headingPaint)
        y += 16f
        if (data.worker.phone.isNotBlank()) {
            canvas.drawText("Phone: ${data.worker.phone}", margin, y, mutedPaint)
            y += 14f
        }
        canvas.drawText("Months: $monthsLabel", margin, y, mutedPaint)
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 20f

        canvas.drawText("SUMMARY", margin, y, headingPaint)
        y += 18f
        canvas.drawText("Present (P): ${data.presentCount} days", margin, y, bodyPaint)
        canvas.drawText("Half Day (½): ${data.halfDayCount} days", margin + 175f, y, bodyPaint)
        canvas.drawText("Absent (A): ${data.absentCount} days", margin + 350f, y, bodyPaint)
        y += 18f
        canvas.drawText("Total Days Worked: ${data.totalDaysWorked} days", margin, y, bodyPaint)
        y += 18f
        canvas.drawText("Gross Wages: ₹${data.grossSalary.toInt()}", margin, y, bodyPaint)
        canvas.drawText("Total Payments: ₹${data.totalPayments.toInt()}", margin + 175f, y, bodyPaint)
        canvas.drawText("Net Due: ₹${data.netPayable.toInt()}", margin + 350f, y, headingPaint)
        y += 22f

        if (data.reportType == WorkerReportType.DETAILED) {
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 20f

            // Absent Dates
            ensureSpace(40f)
            canvas.drawText("ABSENT DATES (${data.absentLogs.size})", margin, y, headingPaint)
            y += 16f
            if (data.absentLogs.isEmpty()) {
                canvas.drawText("No absences recorded in selected months.", margin + 8f, y, mutedPaint)
                y += 16f
            } else {
                data.absentLogs.forEach { log ->
                    ensureSpace(18f)
                    val noteSuffix = if (log.notes.isNotBlank()) " — ${log.notes}" else ""
                    canvas.drawText("• ${formatDate(log.date)}$noteSuffix", margin + 8f, y, bodyPaint)
                    y += 15f
                }
            }
            y += 10f

            // Half Day Dates
            ensureSpace(40f)
            canvas.drawText("HALF-DAY DATES (${data.halfDayLogs.size})", margin, y, headingPaint)
            y += 16f
            if (data.halfDayLogs.isEmpty()) {
                canvas.drawText("No half days recorded in selected months.", margin + 8f, y, mutedPaint)
                y += 16f
            } else {
                data.halfDayLogs.forEach { log ->
                    ensureSpace(18f)
                    val noteSuffix = if (log.notes.isNotBlank()) " — ${log.notes}" else ""
                    canvas.drawText("• ${formatDate(log.date)}$noteSuffix", margin + 8f, y, bodyPaint)
                    y += 15f
                }
            }
            y += 10f

            // Payments
            ensureSpace(40f)
            canvas.drawText("PAYMENTS / ADVANCES (${data.paymentLogs.size})", margin, y, headingPaint)
            y += 16f
            if (data.paymentLogs.isEmpty()) {
                canvas.drawText("No payments recorded in selected months.", margin + 8f, y, mutedPaint)
                y += 16f
            } else {
                data.paymentLogs.forEach { log ->
                    ensureSpace(18f)
                    val noteSuffix = if (log.notes.isNotBlank()) " (${log.notes})" else ""
                    canvas.drawText("• ${formatDate(log.date)}  —  ₹${log.advancePaid.toInt()}$noteSuffix", margin + 8f, y, bodyPaint)
                    y += 15f
                }
            }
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
        sb.append("Worker,\"${data.worker.name}\",Type,${data.worker.type}\n")
        sb.append("Months,\"${data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) }}\"\n\n")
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
                sb.append("Absent,${log.date},0,\"${log.notes}\"\n")
            }
            data.halfDayLogs.forEach { log ->
                sb.append("Half Day,${log.date},0,\"${log.notes}\"\n")
            }
            data.paymentLogs.forEach { log ->
                sb.append("Payment,${log.date},${log.advancePaid.toInt()},\"${log.notes}\"\n")
            }
        }

        val file = File(reportsDir(context), "FarmHisab_${safeFileName(data.worker.name)}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)

        shareFile(context, file, "text/csv", "Share Excel (CSV) Report")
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

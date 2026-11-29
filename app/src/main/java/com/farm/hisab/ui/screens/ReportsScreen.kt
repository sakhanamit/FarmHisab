package com.farm.hisab.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.farm.hisab.DailyLog
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

private data class MonthChartPoint(
    val yearMonth: String,
    val label: String,
    val gross: Double,
    val advance: Double
)

private enum class ReportSortBy(val label: String) {
    DATE("Date"),
    ATTENDANCE("Attendance"),
    ADVANCE("Advance")
}

private enum class ReportViewMode(val label: String) {
    BY_DATE("Date-wise Logs"),
    BY_WORKER("By Worker")
}

private enum class DateEntryFilter(val label: String) {
    ALL("All"),
    PRESENT("Present"),
    HALF("Half Day"),
    ABSENT("Absent"),
    PAYMENTS("Payments")
}

private data class ReportDateRow(
    val log: DailyLog,
    val worker: Worker,
    val prettyDate: String
)

@Composable
fun ReportsScreen(viewModel: FarmViewModel) {
    val reportMonths by viewModel.reportMonths.collectAsState()
    val reportLogs by viewModel.reportLogs.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val summaries by viewModel.reportSummaries.collectAsState()
    val overallStats by viewModel.reportOverallStats.collectAsState()
    val context = LocalContext.current

    var sortBy by remember { mutableStateOf(ReportSortBy.DATE) }
    var sortDescending by remember { mutableStateOf(true) }
    var viewMode by remember { mutableStateOf(ReportViewMode.BY_DATE) }
    var dateFilter by remember { mutableStateOf(DateEntryFilter.ALL) }

    val rawDateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val prettyDateFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    fun formatPrettyDate(dateStr: String): String {
        return try {
            val d = rawDateFmt.parse(dateStr)
            if (d != null) prettyDateFmt.format(d) else dateStr
        } catch (_: Exception) {
            dateStr
        }
    }

    val periodLabel = remember(reportMonths) {
        when {
            reportMonths.isEmpty() -> "No months selected"
            reportMonths.size == 1 -> formatYearMonthLabel(reportMonths.first())
            else -> "${reportMonths.size} Months (${formatYearMonthLabel(reportMonths.first())} – ${formatYearMonthLabel(reportMonths.last())})"
        }
    }

    val chartPoints = remember(reportMonths, reportLogs, workers) {
        val workerMap = workers.associateBy { it.id }
        reportMonths.map { ym ->
            val logs = reportLogs.filter { it.date.startsWith(ym) }
            val gross = logs.sumOf { log ->
                val w = workerMap[log.workerId]
                if (w == null) 0.0
                else if (w.type == "PERMANENT" || w.type == "REGULAR") (w.rate / 30.0) * log.attendance
                else w.rate * log.attendance
            }
            val adv = logs.sumOf { it.advancePaid }
            val monthIdx = (ym.substringAfter("-").toIntOrNull() ?: 1) - 1
            MonthChartPoint(
                yearMonth = ym,
                label = MONTH_NAMES.getOrElse(monthIdx) { ym },
                gross = gross,
                advance = adv
            )
        }
    }

    // Last log date per worker for By Worker view
    val lastDateByWorker = remember(reportLogs) {
        reportLogs.groupBy { it.workerId }.mapValues { (_, list) ->
            list.maxOfOrNull { it.date } ?: ""
        }
    }

    // Filtered & Sorted Date-wise Rows
    val sortedDateRows = remember(reportLogs, workers, dateFilter, sortBy, sortDescending) {
        val workerMap = workers.associateBy { it.id }
        val rows = reportLogs.mapNotNull { log ->
            val w = workerMap[log.workerId] ?: return@mapNotNull null
            val matches = when (dateFilter) {
                DateEntryFilter.ALL -> true
                DateEntryFilter.PRESENT -> log.attendance == 1.0
                DateEntryFilter.HALF -> log.attendance == 0.5
                DateEntryFilter.ABSENT -> log.attendance == 0.0
                DateEntryFilter.PAYMENTS -> log.advancePaid > 0.0
            }
            if (!matches) return@mapNotNull null
            ReportDateRow(log = log, worker = w, prettyDate = formatPrettyDate(log.date))
        }
        val comparator = when (sortBy) {
            ReportSortBy.DATE -> compareBy<ReportDateRow> { it.log.date }.thenBy { it.worker.name }
            ReportSortBy.ATTENDANCE -> compareBy<ReportDateRow> { it.log.attendance }.thenBy { it.log.date }
            ReportSortBy.ADVANCE -> compareBy<ReportDateRow> { it.log.advancePaid }.thenBy { it.log.date }
        }
        if (sortDescending) rows.sortedWith(comparator.reversed()) else rows.sortedWith(comparator)
    }

    // Sorted Worker Summaries
    val sortedSummaries = remember(summaries, lastDateByWorker, sortBy, sortDescending) {
        val comparator = when (sortBy) {
            ReportSortBy.DATE -> compareBy<com.farm.hisab.WorkerMonthlySummary> { lastDateByWorker[it.worker.id] ?: "" }
                .thenBy { it.worker.name }
            ReportSortBy.ATTENDANCE -> compareBy<com.farm.hisab.WorkerMonthlySummary> { it.totalAttendanceDays }
                .thenBy { it.worker.name }
            ReportSortBy.ADVANCE -> compareBy<com.farm.hisab.WorkerMonthlySummary> { it.totalAdvancePaid }
                .thenBy { it.worker.name }
        }
        if (sortDescending) summaries.sortedWith(comparator.reversed()) else summaries.sortedWith(comparator)
    }

    fun onSelectSort(option: ReportSortBy) {
        if (sortBy == option) {
            sortDescending = !sortDescending
        } else {
            sortBy = option
            sortDescending = true
        }
    }

    fun shareTextReport() {
        val sb = StringBuilder()
        sb.append("FARM HISAB REPORT\n")
        sb.append("Period: ${reportMonths.joinToString(", ") { formatYearMonthLabel(it) }}\n")
        sb.append("Sorted by: ${sortBy.label} (${if (sortDescending) "High-Low" else "Low-High"})\n")
        sb.append("------------------------------------\n")
        sb.append("Total Days Worked: ${overallStats.totalDaysWorked} days\n")
        sb.append("Full: ${overallStats.totalFullDays} | Half: ${overallStats.totalHalfDays} | Absent: ${overallStats.totalAbsences}\n")
        sb.append("Gross Payroll: ₹${overallStats.totalGrossPayable.toInt()}\n")
        sb.append("Advances Paid: ₹${overallStats.totalAdvanceGiven.toInt()}\n")
        sb.append("Net Balance Due: ₹${overallStats.totalNetPayable.toInt()}\n\n")
        sb.append("WORKER BREAKDOWN:\n")
        sortedSummaries.forEach { s ->
            sb.append("• ${s.worker.name} (${s.worker.type}): ${s.totalAttendanceDays}d | Earned ₹${s.grossSalary.toInt()} | Adv ₹${s.totalAdvancePaid.toInt()} | Due ₹${s.netPayable.toInt()}\n")
        }
        if (sortedDateRows.isNotEmpty()) {
            sb.append("\nDATE-WISE LOGS:\n")
            sortedDateRows.forEach { row ->
                val status = when (row.log.attendance) {
                    1.0 -> "P"
                    0.5 -> "½"
                    else -> "A"
                }
                sb.append("• ${row.log.date} | ${row.worker.name} | $status | Adv ₹${row.log.advancePaid.toInt()}\n")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(intent, "Share Farm Report"))
    }

    fun shareCsvReport() {
        val sb = StringBuilder()
        sb.append("Date,Worker,Type,Attendance,AdvancePaid,Notes\n")
        sortedDateRows.forEach { row ->
            val status = when (row.log.attendance) {
                1.0 -> "Present (1.0)"
                0.5 -> "Half (0.5)"
                else -> "Absent (0.0)"
            }
            sb.append("${row.log.date},\"${row.worker.name}\",${row.worker.type},$status,${row.log.advancePaid.toInt()},\"${row.log.notes}\"\n")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "FarmHisab_${reportMonths.joinToString("_")}.csv")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(intent, "Export CSV Report"))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Multi-Month Selector
        item {
            MultiMonthSelectorCard(
                selectedMonths = reportMonths,
                currentMonthString = viewModel.currentMonthString,
                onToggleMonth = { viewModel.toggleReportMonth(it) },
                onSetMonths = { viewModel.setReportMonths(it) }
            )
        }

        if (reportMonths.isEmpty()) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(36.dp))
                        Text("Select one or more months above", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Text("Tap any month tile or use a quick preset to generate your report.", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    }
                }
            }
        } else {
            // Summary & Bar Chart Card
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Net Balance Payable", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                                Text(
                                    text = "₹${overallStats.totalNetPayable.toInt()}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = ForestPrimary
                                )
                            }
                            Surface(shape = RoundedCornerShape(20.dp), color = ForestTint) {
                                Text(
                                    text = periodLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SubtleSurface)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Gross Wages", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                Text("₹${overallStats.totalGrossPayable.toInt()}", style = MaterialTheme.typography.titleMedium, color = SlateInk, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Advances Paid", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                Text("₹${overallStats.totalAdvanceGiven.toInt()}", style = MaterialTheme.typography.titleMedium, color = HarvestAmber, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (chartPoints.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Monthly Comparison", style = MaterialTheme.typography.labelMedium, color = SlateInk, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ForestAccent))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Wages", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(HarvestAmber))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Advance", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                        }
                                    }
                                }

                                val maxVal = max(1.0, chartPoints.maxOf { max(it.gross, it.advance) })
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                ) {
                                    val count = chartPoints.size
                                    val groupWidth = size.width / count
                                    val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
                                    val gap = 4.dp.toPx()

                                    chartPoints.forEachIndexed { idx, pt ->
                                        val centerX = groupWidth * idx + groupWidth / 2f
                                        val grossH = ((pt.gross / maxVal) * (size.height - 8.dp.toPx())).toFloat().coerceAtLeast(4.dp.toPx())
                                        val advH = ((pt.advance / maxVal) * (size.height - 8.dp.toPx())).toFloat().coerceAtLeast(if (pt.advance > 0) 4.dp.toPx() else 0f)

                                        drawRoundRect(
                                            color = ForestAccent,
                                            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - grossH),
                                            size = Size(barWidth, grossH),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                        if (advH > 0f) {
                                            drawRoundRect(
                                                color = HarvestAmber,
                                                topLeft = Offset(centerX + gap / 2f, size.height - advH),
                                                size = Size(barWidth, advH),
                                                cornerRadius = CornerRadius(6f, 6f)
                                            )
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth()) {
                                    chartPoints.forEach { pt ->
                                        Text(
                                            text = pt.label,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Attendance Ratio & Export Card
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Attendance Breakdown", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                            Text("${overallStats.totalDaysWorked} days", style = MaterialTheme.typography.labelMedium, color = ForestPrimary, fontWeight = FontWeight.Bold)
                        }

                        val totalLogs = (overallStats.totalFullDays + overallStats.totalHalfDays + overallStats.totalAbsences).coerceAtLeast(1)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(SubtleSurface)
                        ) {
                            if (overallStats.totalFullDays > 0) {
                                Box(modifier = Modifier.weight(overallStats.totalFullDays.toFloat() / totalLogs).fillMaxHeight().background(PresentGreen))
                            }
                            if (overallStats.totalHalfDays > 0) {
                                Box(modifier = Modifier.weight(overallStats.totalHalfDays.toFloat() / totalLogs).fillMaxHeight().background(HalfAmber))
                            }
                            if (overallStats.totalAbsences > 0) {
                                Box(modifier = Modifier.weight(overallStats.totalAbsences.toFloat() / totalLogs).fillMaxHeight().background(AbsentRed))
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = PresentTint) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Full (P)", style = MaterialTheme.typography.labelSmall, color = PresentGreen)
                                    Text("${overallStats.totalFullDays}", style = MaterialTheme.typography.titleLarge, color = PresentGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = HalfTint) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Half (½)", style = MaterialTheme.typography.labelSmall, color = HalfAmber)
                                    Text("${overallStats.totalHalfDays}", style = MaterialTheme.typography.titleLarge, color = HalfAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Absent (A)", style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                                    Text("${overallStats.totalAbsences}", style = MaterialTheme.typography.titleLarge, color = AbsentRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { shareTextReport() },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Report", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { shareCsvReport() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export CSV", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // View Mode + Sort Controls Card
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Segmented View Mode Toggle: Date-wise Logs | By Worker
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SubtleSurface)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ReportViewMode.entries.forEach { mode ->
                                val active = viewMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { viewMode = mode },
                                    color = if (active) CardSurface else Color.Transparent,
                                    shadowElevation = if (active) 1.dp else 0.dp,
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) ForestPrimary else MutedInk
                                    )
                                }
                            }
                        }

                        // Sort By Pills: Date | Attendance | Advance
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = "Sort", tint = MutedInk, modifier = Modifier.size(18.dp))
                            Text("Sort:", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                            ReportSortBy.entries.forEach { option ->
                                val active = sortBy == option
                                val arrow = if (active) (if (sortDescending) " ↓" else " ↑") else ""
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSort(option) },
                                    color = if (active) ForestPrimary else SubtleSurface,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${option.label}$arrow",
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else SlateInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Entry Filter Pills for Date-wise Logs (All / Present / Half Day / Absent / Payments)
                        if (viewMode == ReportViewMode.BY_DATE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DateEntryFilter.entries.forEach { filter ->
                                    val active = dateFilter == filter
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { dateFilter = filter },
                                        color = if (active) ForestTint else SubtleSurface,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = filter.label,
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) ForestPrimary else MutedInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            val totalPaymentsShown = sortedDateRows.sumOf { it.log.advancePaid }.toInt()
                            Text(
                                text = "Showing ${sortedDateRows.size} entries • ₹$totalPaymentsShown payments",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                    }
                }
            }

            if (viewMode == ReportViewMode.BY_DATE) {
                if (sortedDateRows.isEmpty()) {
                    item {
                        LedgerCard {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No attendance or advance logs in selected months", color = MutedInk)
                            }
                        }
                    }
                } else {
                    items(sortedDateRows, key = { "${it.log.date}_${it.log.workerId}" }) { row ->
                        val (attLabel, attBg, attFg) = when (row.log.attendance) {
                            1.0 -> Triple("Present (P)", PresentTint, PresentGreen)
                            0.5 -> Triple("Half Day (½)", HalfTint, HalfAmber)
                            else -> Triple("Absent (A)", AbsentTint, AbsentRed)
                        }
                        LedgerCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = ForestTint) {
                                        Text(
                                            text = row.prettyDate,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ForestPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = attBg) {
                                        Text(
                                            text = attLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = attFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        WorkerAvatar(row.worker, sizeDp = 36)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(row.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                            if (row.log.notes.isNotBlank()) {
                                                Text(row.log.notes, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Advance", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                        Text(
                                            text = "₹${row.log.advancePaid.toInt()}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (row.log.advancePaid > 0) HarvestAmber else MutedInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(sortedSummaries, key = { it.worker.id }) { s ->
                    val lastDate = lastDateByWorker[s.worker.id]
                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    WorkerAvatar(s.worker, sizeDp = 38)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(s.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                        Text(
                                            text = "${s.totalAttendanceDays} days (P:${s.fullDaysCount} ½:${s.halfDaysCount} A:${s.absentDaysCount})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MutedInk
                                        )
                                        if (!lastDate.isNullOrBlank()) {
                                            Text(
                                                text = "Latest log: ${formatPrettyDate(lastDate)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ForestAccent
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "₹${s.netPayable.toInt()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (s.netPayable >= 0) ForestPrimary else AbsentRed
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SubtleSurface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Earned: ₹${s.grossSalary.toInt()}", style = MaterialTheme.typography.labelMedium, color = SlateInk)
                                Text("Advance: ₹${s.totalAdvancePaid.toInt()}", style = MaterialTheme.typography.labelMedium, color = AbsentRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

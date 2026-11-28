package com.farm.hisab.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import kotlin.math.max

private data class MonthChartPoint(
    val yearMonth: String,
    val label: String,
    val gross: Double,
    val advance: Double
)

@Composable
fun ReportsScreen(viewModel: FarmViewModel) {
    val reportMonths by viewModel.reportMonths.collectAsState()
    val reportLogs by viewModel.reportLogs.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val summaries by viewModel.reportSummaries.collectAsState()
    val overallStats by viewModel.reportOverallStats.collectAsState()
    val context = LocalContext.current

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

    fun shareTextReport() {
        val sb = StringBuilder()
        sb.append("FARM HISAB REPORT\n")
        sb.append("Period: ${reportMonths.joinToString(", ") { formatYearMonthLabel(it) }}\n")
        sb.append("------------------------------------\n")
        sb.append("Total Days Worked: ${overallStats.totalDaysWorked} days\n")
        sb.append("Full: ${overallStats.totalFullDays} | Half: ${overallStats.totalHalfDays} | Absent: ${overallStats.totalAbsences}\n")
        sb.append("Gross Payroll: ₹${overallStats.totalGrossPayable.toInt()}\n")
        sb.append("Advances Paid: ₹${overallStats.totalAdvanceGiven.toInt()}\n")
        sb.append("Net Balance Due: ₹${overallStats.totalNetPayable.toInt()}\n\n")
        sb.append("WORKER BREAKDOWN:\n")
        summaries.forEach { s ->
            sb.append("• ${s.worker.name} (${s.worker.type}): ${s.totalAttendanceDays}d | Earned ₹${s.grossSalary.toInt()} | Adv ₹${s.totalAdvancePaid.toInt()} | Due ₹${s.netPayable.toInt()}\n")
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
        sb.append("Worker,Type,Rate,FullDays,HalfDays,AbsentDays,TotalDays,GrossSalary,AdvancePaid,NetPayable\n")
        summaries.forEach { s ->
            sb.append("\"${s.worker.name}\",${s.worker.type},${s.worker.rate.toInt()},${s.fullDaysCount},${s.halfDaysCount},${s.absentDaysCount},${s.totalAttendanceDays},${s.grossSalary.toInt()},${s.totalAdvancePaid.toInt()},${s.netPayable.toInt()}\n")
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
            // Clean Fintech Summary & Bar Chart Card (Starling / Wise style)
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

                        // Monthly Bar Chart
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

            // Attendance Ratio Bar & Export Card (Wise style)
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

            // Per-Worker Breakdown Header
            item {
                Text(
                    text = "Worker Breakdown (${summaries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateInk,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(summaries, key = { it.worker.id }) { s ->
                LedgerCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WorkerAvatar(s.worker, sizeDp = 38)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(s.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                    Text("${s.totalAttendanceDays} days worked (P:${s.fullDaysCount} ½:${s.halfDaysCount} A:${s.absentDaysCount})", style = MaterialTheme.typography.labelMedium, color = MutedInk)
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

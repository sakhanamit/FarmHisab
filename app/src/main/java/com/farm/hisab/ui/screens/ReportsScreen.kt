package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@Composable
fun ReportsScreen(viewModel: FarmViewModel) {
    val workers by viewModel.workers.collectAsState()
    val reportMonths by viewModel.reportMonths.collectAsState()
    val reportLogs by viewModel.reportLogs.collectAsState()
    val context = LocalContext.current

    var selectedWorkerId by remember(workers) {
        mutableStateOf(workers.firstOrNull()?.id)
    }
    var reportType by remember { mutableStateOf(WorkerReportType.BRIEF) }

    val selectedWorker = remember(workers, selectedWorkerId) {
        workers.find { it.id == selectedWorkerId } ?: workers.firstOrNull()
    }

    val reportData = remember(selectedWorker, reportMonths, reportType, reportLogs) {
        if (selectedWorker != null && reportMonths.isNotEmpty()) {
            ReportExporter.buildReportData(
                worker = selectedWorker,
                selectedMonths = reportMonths,
                reportType = reportType,
                allReportLogs = reportLogs
            )
        } else null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // 1. Choose Worker
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Select Worker",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = SlateInk
                    )

                    if (workers.isEmpty()) {
                        Text("No active workers found. Add a worker first.", color = MutedInk)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(workers, key = { it.id }) { worker ->
                                val isSelected = selectedWorker?.id == worker.id
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedWorkerId = worker.id },
                                    color = if (isSelected) ForestPrimary else SubtleSurface,
                                    border = if (isSelected) null else BorderStroke(1.dp, CardBorder),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WorkerAvatar(worker, sizeDp = 28)
                                        Column {
                                            Text(
                                                text = worker.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else SlateInk
                                            )
                                            Text(
                                                text = if (worker.type == "PERMANENT" || worker.type == "REGULAR") "Permanent" else "Daily",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) ForestTint else MutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Choose Months
        item {
            MultiMonthSelectorCard(
                selectedMonths = reportMonths,
                currentMonthString = viewModel.currentMonthString,
                onToggleMonth = { viewModel.toggleReportMonth(it) },
                onSetMonths = { viewModel.setReportMonths(it) }
            )
        }

        // 3. Choose Report Type
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "3. Report Type",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = SlateInk
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SubtleSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        WorkerReportType.entries.forEach { type ->
                            val active = reportType == type
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { reportType = type },
                                color = if (active) CardSurface else Color.Transparent,
                                shadowElevation = if (active) 1.dp else 0.dp,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text(
                                    text = type.label,
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ForestPrimary else MutedInk
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Report Preview & Export
        if (reportData == null) {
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
                        Text("Select a worker and at least one month", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Text("Your Brief Summary or Detailed Report will appear here.", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    }
                }
            }
        } else {
            // Summary Card (Shown for both Brief Summary and Detailed Report)
            item {
                WorkerReportSummaryCard(data = reportData)
            }

            // Detailed Sections (Ascending Date Order)
            if (reportData.reportType == WorkerReportType.DETAILED) {
                item {
                    DetailedDatesSectionCard(
                        title = "Absent Dates (${reportData.absentLogs.size})",
                        emptyText = "No absences in selected months.",
                        badgeBg = AbsentTint,
                        badgeFg = AbsentRed,
                        logs = reportData.absentLogs,
                        showAmount = false
                    )
                }

                item {
                    DetailedDatesSectionCard(
                        title = "Half-Day Dates (${reportData.halfDayLogs.size})",
                        emptyText = "No half days in selected months.",
                        badgeBg = HalfTint,
                        badgeFg = HalfAmber,
                        logs = reportData.halfDayLogs,
                        showAmount = false
                    )
                }

                item {
                    DetailedDatesSectionCard(
                        title = "Payments (${reportData.paymentLogs.size})",
                        emptyText = "No payments recorded in selected months.",
                        badgeBg = AmberTint,
                        badgeFg = TemporaryOrange,
                        logs = reportData.paymentLogs,
                        showAmount = true
                    )
                }
            }

            // Share PDF / Excel Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { ReportExporter.sharePdf(context, reportData) },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { ReportExporter.shareExcelCsv(context, reportData) },
                        border = BorderStroke(1.dp, ForestPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Excel", color = ForestPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerReportSummaryCard(data: WorkerReportData) {
    LedgerCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WorkerAvatar(data.worker, sizeDp = 40)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(data.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Text(
                            text = data.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) },
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestAccent
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ForestTint) {
                    Text(
                        text = data.reportType.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = ForestPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = PresentTint) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Present", style = MaterialTheme.typography.labelSmall, color = PresentGreen)
                        Text("${data.presentCount}", style = MaterialTheme.typography.titleLarge, color = PresentGreen, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = HalfTint) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Half Day", style = MaterialTheme.typography.labelSmall, color = HalfAmber)
                        Text("${data.halfDayCount}", style = MaterialTheme.typography.titleLarge, color = HalfAmber, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Absent", style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                        Text("${data.absentCount}", style = MaterialTheme.typography.titleLarge, color = AbsentRed, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SubtleSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Days Worked", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    Text("${data.totalDaysWorked} days", fontWeight = FontWeight.Bold, color = SlateInk)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gross Wages", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    Text("₹${data.grossSalary.toInt()}", fontWeight = FontWeight.Bold, color = SlateInk)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Payments", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                    Text("₹${data.totalPayments.toInt()}", fontWeight = FontWeight.Bold, color = HarvestAmber)
                }
                HorizontalDivider(color = CardBorder)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Balance Due", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                    Text(
                        text = "₹${data.netPayable.toInt()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (data.netPayable >= 0) ForestPrimary else AbsentRed
                    )
                }
            }
        }
    }
}

@Composable
fun DetailedDatesSectionCard(
    title: String,
    emptyText: String,
    badgeBg: Color,
    badgeFg: Color,
    logs: List<DailyLog>,
    showAmount: Boolean
) {
    LedgerCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)

            if (logs.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
            } else {
                logs.forEachIndexed { idx, log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                                Text(
                                    text = ReportExporter.formatDate(log.date),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (log.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(log.notes, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            }
                        }

                        if (showAmount) {
                            Text(
                                text = "₹${log.advancePaid.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HarvestAmber
                            )
                        }
                    }
                    if (idx < logs.lastIndex) {
                        HorizontalDivider(color = CardBorder)
                    }
                }
            }
        }
    }
}

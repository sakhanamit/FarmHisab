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
    var reportSection by remember { mutableIntStateOf(0) } // 0 = Farm Reports, 1 = Labour Reports

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SubtleSurface)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Farm Reports", "Labour Reports").forEachIndexed { idx, title ->
                val active = reportSection == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { reportSection = idx },
                    color = if (active) CardSurface else Color.Transparent,
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ForestPrimary else MutedInk
                    )
                }
            }
        }

        if (reportSection == 0) {
            FarmFinancialReportsContent(viewModel)
        } else {
            LabourReportsContent(viewModel)
        }
    }
}

@Composable
private fun FarmFinancialReportsContent(viewModel: FarmViewModel) {
    val transactions by viewModel.activeTransactions.collectAsState()
    val cropProfits by viewModel.cropProfitSummaries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val context = LocalContext.current

    val totalIncome = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } }
    val netProfit = totalIncome - totalExpense

    val categoryTotals = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.totalAmount } }
            .entries
            .sortedByDescending { it.value }
    }

    val pendingReceivables = remember(transactions) {
        transactions.filter { it.type == "INCOME" && it.totalAmount > it.paidAmount }
    }
    val pendingPayables = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" && it.totalAmount > it.paidAmount }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
    ) {
        // 1. Season Profit & Loss / Farm Profit
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Farm Profit & Loss", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ForestPrimary)
                        TextButton(onClick = {
                            val lines = mutableListOf(
                                "Total Farm Income" to "₹${totalIncome.toInt()}",
                                "Total Farm Expense" to "₹${totalExpense.toInt()}",
                                "Net Farm Profit" to "₹${netProfit.toInt()}"
                            )
                            cropProfits.forEach {
                                lines.add("${it.crop.cropName} (${it.crop.seasonName})" to "P/L ₹${it.profit.toInt()}")
                            }
                            ReportExporter.shareFarmFinancialPdf(context, "Farm Profit & Loss", "Active Seasons Summary", lines)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Income", color = MutedInk)
                        Text("₹${totalIncome.toInt()}", fontWeight = FontWeight.Bold, color = PresentGreen)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Expense", color = MutedInk)
                        Text("₹${totalExpense.toInt()}", fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Profit", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text("₹${netProfit.toInt()}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (netProfit >= 0) ForestPrimary else AbsentRed)
                    }
                }
            }
        }

        // 2. Season Profit & Loss + Crop Profitability
        item {
            val seasonProfits = remember(cropProfits) {
                cropProfits.groupBy { it.crop.seasonName.ifBlank { "General" } }
                    .map { (season, list) ->
                        Triple(
                            season,
                            list.sumOf { it.income },
                            list.sumOf { it.expense }
                        )
                    }
            }
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Season Profit & Loss", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        TextButton(onClick = {
                            val lines = seasonProfits.map { (season, inc, exp) ->
                                season to "In ₹${inc.toInt()} | Out ₹${exp.toInt()} | P/L ₹${(inc - exp).toInt()}"
                            }
                            ReportExporter.shareFarmFinancialPdf(context, "Season Profit & Loss", "By Season", lines)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    if (seasonProfits.isEmpty()) {
                        Text("No active seasons yet.", color = MutedInk)
                    } else {
                        seasonProfits.forEach { (season, inc, exp) ->
                            val profit = inc - exp
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(season, color = SlateInk)
                                Text("₹${profit.toInt()}", fontWeight = FontWeight.Bold, color = if (profit >= 0) PresentGreen else AbsentRed)
                            }
                        }
                    }
                }
            }
        }

        // 3. Crop Profitability
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Crop Profitability", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        TextButton(onClick = {
                            val lines = cropProfits.map { "${it.crop.cropName} (${it.crop.seasonName})" to "In ₹${it.income.toInt()} | Out ₹${it.expense.toInt()} | P/L ₹${it.profit.toInt()}" }
                            ReportExporter.shareFarmFinancialPdf(context, "Crop Profitability", "Active Crop Seasons", lines)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    if (cropProfits.isEmpty()) {
                        Text("No active crop seasons yet.", color = MutedInk)
                    } else {
                        cropProfits.forEach { cp ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${cp.crop.cropName} (${cp.crop.seasonName})", color = SlateInk)
                                Text("₹${cp.profit.toInt()}", fontWeight = FontWeight.Bold, color = if (cp.profit >= 0) PresentGreen else AbsentRed)
                            }
                        }
                    }
                }
            }
        }

        // 3. Farm / Khet Profit
        if (farms.isNotEmpty()) {
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Profit by Farm / Khet", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        farms.forEach { farm ->
                            val fTxs = transactions.filter { it.farmId == farm.id }
                            val fProfit = fTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount } - fTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(farm.name, color = SlateInk)
                                Text("₹${fProfit.toInt()}", fontWeight = FontWeight.Bold, color = if (fProfit >= 0) ForestPrimary else AbsentRed)
                            }
                        }
                    }
                }
            }
        }

        // 4. Category Expense Breakdown
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Category Expense Breakdown", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        TextButton(onClick = {
                            val lines = categoryTotals.map { it.key to "₹${it.value.toInt()}" }
                            ReportExporter.shareFarmFinancialPdf(context, "Category Expense Breakdown", "Active Farm Expenses", lines)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    if (categoryTotals.isEmpty()) {
                        Text("No expenses recorded yet.", color = MutedInk)
                    } else {
                        categoryTotals.forEach { (cat, amt) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat, color = SlateInk)
                                Text("₹${amt.toInt()}", fontWeight = FontWeight.Bold, color = AbsentRed)
                            }
                        }
                    }
                }
            }
        }

        // 5. Pending Money / Udhar Report
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pending Money / Udhar Report", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        TextButton(onClick = {
                            val lines = mutableListOf<Pair<String, String>>()
                            pendingReceivables.forEach { tx ->
                                val pName = parties.find { it.id == tx.partyId }?.name ?: tx.category
                                lines.add("Receive: $pName (${tx.date})" to "₹${(tx.totalAmount - tx.paidAmount).toInt()}")
                            }
                            pendingPayables.forEach { tx ->
                                val pName = parties.find { it.id == tx.partyId }?.name ?: tx.category
                                lines.add("Pay: $pName (${tx.date})" to "₹${(tx.totalAmount - tx.paidAmount).toInt()}")
                            }
                            ReportExporter.shareFarmFinancialPdf(context, "Pending Udhar Report", "Receivables & Payables", lines)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                    val recTotal = pendingReceivables.sumOf { it.totalAmount - it.paidAmount }
                    val payTotal = pendingPayables.sumOf { it.totalAmount - it.paidAmount }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Udhar To Receive (Buyers / Vyapari)", color = MutedInk)
                        Text("₹${recTotal.toInt()}", fontWeight = FontWeight.Bold, color = ForestPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pending To Pay (Vendors / Shops)", color = MutedInk)
                        Text("₹${payTotal.toInt()}", fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun LabourReportsContent(viewModel: FarmViewModel) {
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
        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
    ) {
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
                        Text("No active workers found. Add a worker in Labour -> Crew.", color = MutedInk)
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

        item {
            MultiMonthSelectorCard(
                selectedMonths = reportMonths,
                currentMonthString = viewModel.currentMonthString,
                onToggleMonth = { viewModel.toggleReportMonth(it) },
                onSetMonths = { viewModel.setReportMonths(it) }
            )
        }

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

        if (reportData == null) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(36.dp))
                        Text("Select a worker and at least one month", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                    }
                }
            }
        } else {
            item { WorkerReportSummaryCard(data = reportData) }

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

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { ReportExporter.sharePdf(context, reportData) },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share PDF", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { ReportExporter.shareExcelCsv(context, reportData) },
                        border = BorderStroke(1.dp, ForestPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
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

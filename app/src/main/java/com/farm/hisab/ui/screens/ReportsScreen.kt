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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@Composable
fun ReportsScreen(
    viewModel: FarmViewModel,
    initialBookMode: String = "FARM"
) {
    var reportSection by remember { mutableIntStateOf(0) } // 0 = Finance Report, 1 = Farms Reports, 2 = Labour Reports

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
            listOf("Finance Report", "Farms Reports", "Labour Reports").forEachIndexed { idx, title ->
                val active = reportSection == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { reportSection = idx },
                    color = if (active) CardSurface else Color.Transparent,
                    shadowElevation = if (active) 1.dp else 0.dp,
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ForestPrimary else MutedInk
                    )
                }
            }
        }

        when (reportSection) {
            0 -> FarmFinancialReportsContent(viewModel = viewModel, initialBookMode = initialBookMode)
            1 -> FarmsReportsContent(viewModel = viewModel)
            else -> LabourReportsContent(viewModel)
        }
    }
}

@Composable
private fun FarmFinancialReportsContent(
    viewModel: FarmViewModel,
    initialBookMode: String = "FARM"
) {
    val allActiveTransactions by viewModel.activeTransactions.collectAsState()
    val cropProfits by viewModel.cropProfitSummaries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val context = LocalContext.current

    var reportBookMode by remember(initialBookMode) { mutableStateOf(initialBookMode) } // "FARM" or "DAILY"
    var timeframe by remember { mutableStateOf("ALL") } // THIS_MONTH, 3M, YEAR, ALL, CUSTOM
    var selectedAccountKey by remember { mutableStateOf("ALL") } // ALL, FARM_<id>, PARTY_<id>
    var accountMenuExpanded by remember { mutableStateOf(false) }
    val strings = com.farm.hisab.LocalAppStrings.current
    val selectedAccountLabel = remember(selectedAccountKey, reportBookMode, farms, parties, strings) {
        when {
            selectedAccountKey == "ALL" -> if (reportBookMode == "FARM") strings.farmBook else strings.dailyBook
            selectedAccountKey.startsWith("FARM_") -> {
                val id = selectedAccountKey.removePrefix("FARM_").toIntOrNull()
                val f = farms.find { it.id == id }
                f?.name ?: "Farm"
            }
            selectedAccountKey.startsWith("PARTY_") -> {
                val id = selectedAccountKey.removePrefix("PARTY_").toIntOrNull()
                val p = parties.find { it.id == id }
                p?.name ?: "Party"
            }
            else -> if (reportBookMode == "FARM") strings.farmBook else strings.dailyBook
        }
    }
    val currentMonthPrefix = viewModel.todayDateString.take(7)
    var customStart by remember {
        mutableStateOf(com.farm.hisab.ui.components.formatDateDdMmYyyy("$currentMonthPrefix-01"))
    }
    var customEnd by remember {
        mutableStateOf(com.farm.hisab.ui.components.formatDateDdMmYyyy(viewModel.todayDateString))
    }

    val transactions = remember(allActiveTransactions, reportBookMode, timeframe, customStart, customEnd, selectedAccountKey) {
        val cal = java.util.Calendar.getInstance()
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val startDate: String? = when (timeframe) {
            "THIS_MONTH" -> "$currentMonthPrefix-01"
            "3M" -> {
                cal.add(java.util.Calendar.MONTH, -3)
                fmt.format(cal.time)
            }
            "YEAR" -> "${cal.get(java.util.Calendar.YEAR)}-01-01"
            "CUSTOM" -> com.farm.hisab.ui.components.toIsoDateYyyyMmDd(customStart).takeIf { it.length >= 10 }
            else -> null
        }
        val endDate: String? = if (timeframe == "CUSTOM") {
            com.farm.hisab.ui.components.toIsoDateYyyyMmDd(customEnd).takeIf { it.length >= 10 }
        } else null
        allActiveTransactions.filter { tx ->
            val matchesBook = if (reportBookMode == "FARM") {
                tx.farmId != null || tx.cropSeasonId != null
            } else {
                tx.farmId == null && tx.cropSeasonId == null
            }
            val txIso = com.farm.hisab.ui.components.toIsoDateYyyyMmDd(tx.date)
            val afterStart = startDate == null || txIso >= startDate
            val beforeEnd = endDate == null || txIso <= endDate
            val matchesAccount = when {
                selectedAccountKey == "ALL" -> true
                selectedAccountKey.startsWith("FARM_") -> tx.farmId == selectedAccountKey.removePrefix("FARM_").toIntOrNull()
                selectedAccountKey.startsWith("PARTY_") -> tx.partyId == selectedAccountKey.removePrefix("PARTY_").toIntOrNull()
                else -> true
            }
            matchesBook && afterStart && beforeEnd && matchesAccount
        }
    }

    val totalIncome = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } }
    val netProfit = totalIncome - totalExpense

    val statementEntries = remember(transactions) {
        var runningBalance = 0.0
        transactions
            .sortedBy { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
            .map { tx ->
                val credit = if (tx.type == "INCOME") tx.totalAmount else 0.0
                val debit = if (tx.type != "INCOME") tx.totalAmount else 0.0
                runningBalance += credit - debit
                val note = if (tx.notes.isNotBlank()) " (${tx.notes})" else ""
                ReportExporter.BankStatementEntry(
                    date = com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date),
                    particulars = "${tx.category}$note",
                    credit = credit,
                    debit = debit,
                    balance = runningBalance
                )
            }
    }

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
            .padding(horizontal = GridSpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(GridSpacing.sectionGap),
        contentPadding = PaddingValues(top = GridSpacing.xs, bottom = GridSpacing.lg)
    ) {
        // 0. Customizable Timeframe Analytics Filter
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val strings = com.farm.hisab.LocalAppStrings.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SubtleSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("FARM" to strings.farmBook, "DAILY" to strings.dailyBook).forEach { (modeKey, label) ->
                            val active = reportBookMode == modeKey
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        reportBookMode = modeKey
                                        selectedAccountKey = "ALL"
                                    },
                                color = if (active) CardSurface else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ForestPrimary else MutedInk
                                )
                            }
                        }
                    }
                    Text(strings.timeframeAnalytics, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                "ALL" to strings.allTime,
                                "THIS_MONTH" to strings.thisMonth,
                                "3M" to strings.last3Months,
                                "YEAR" to strings.thisYear,
                                "CUSTOM" to strings.customRange
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = timeframe == key,
                                onClick = { timeframe = key },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (timeframe == "CUSTOM") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.farm.hisab.ui.components.MiniCalendarDateField(
                                value = customStart,
                                onDateSelected = { customStart = it },
                                label = "From",
                                modifier = Modifier.weight(1f)
                            )
                            com.farm.hisab.ui.components.MiniCalendarDateField(
                                value = customEnd,
                                onDateSelected = { customEnd = it },
                                label = "To",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = "${transactions.size} entries • $selectedAccountLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )

                    Text("${strings.accountBookFilter}:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { accountMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedAccountLabel, color = SlateInk, fontWeight = FontWeight.Medium)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                            }
                        }
                        DropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (reportBookMode == "FARM") strings.farmBook else strings.dailyBook) },
                                onClick = {
                                    selectedAccountKey = "ALL"
                                    accountMenuExpanded = false
                                }
                            )
                            if (reportBookMode == "FARM") {
                                farms.forEach { farm ->
                                    DropdownMenuItem(
                                        text = { Text("Farm: ${farm.name}") },
                                        onClick = {
                                            selectedAccountKey = "FARM_${farm.id}"
                                            accountMenuExpanded = false
                                        }
                                    )
                                }
                            } else {
                                parties.forEach { party ->
                                    DropdownMenuItem(
                                        text = { Text("Party: ${party.name}") },
                                        onClick = {
                                            selectedAccountKey = "PARTY_${party.id}"
                                            accountMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // 1. Decoupled Book Profit & Loss
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (reportBookMode == "FARM") "${strings.farmBook} • P&L" else "${strings.dailyBook} • Overheads",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = ForestPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        val buildBookStatement = {
                            val title = if (reportBookMode == "FARM") "Farm Book Statement" else "Daily Book Statement"
                            val periodLabel = when (timeframe) {
                                "THIS_MONTH" -> "This Month"
                                "3M" -> "Last 3 Months"
                                "YEAR" -> "This Year"
                                "CUSTOM" -> "$customStart to $customEnd"
                                else -> "All Time"
                            }
                            ReportExporter.BankStatementData(
                                title = title,
                                accountLabel = selectedAccountLabel,
                                periodLabel = periodLabel,
                                openingBalance = 0.0,
                                totalCredits = totalIncome,
                                totalDebits = totalExpense,
                                closingBalance = netProfit,
                                entries = statementEntries
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { ReportExporter.shareBankStatementPdf(context, buildBookStatement()) }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", maxLines = 1, softWrap = false)
                            }
                            IconButton(onClick = { ReportExporter.downloadBankStatementPdf(context, buildBookStatement()) }) {
                                Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = ForestPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.income, color = MutedInk)
                        Text(com.farm.hisab.ui.components.formatInr(totalIncome), fontWeight = FontWeight.Bold, color = PresentGreen)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.expense, color = MutedInk)
                        Text(com.farm.hisab.ui.components.formatInr(totalExpense), fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                    if (reportBookMode == "FARM") {
                        val yieldQty = remember(cropProfits, transactions, selectedAccountKey) {
                            val selectedFarmId = selectedAccountKey.removePrefix("FARM_").toIntOrNull()
                            val fromCrops = cropProfits
                                .filter { selectedFarmId == null || it.crop.farmId == selectedFarmId }
                                .sumOf { it.crop.yieldQuintals }
                            if (fromCrops > 0.0) fromCrops
                            else transactions.filter { it.type == "INCOME" }.sumOf { it.quantity ?: 0.0 }
                        }
                        if (yieldQty > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Yield", color = MutedInk, style = MaterialTheme.typography.labelMedium)
                                Text("${String.format("%.1f", yieldQty)} qtl", fontWeight = FontWeight.SemiBold, color = ForestPrimary)
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (reportBookMode == "FARM") "Farm Net Profit" else "Daily Book Net", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(com.farm.hisab.ui.components.formatInr(netProfit), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (netProfit >= 0) ForestPrimary else AbsentRed)
                    }
                }
            }
        }

        // 1b. Bank Statement Ledger (Farm Book & Daily Book)
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Statement of Account (${statementEntries.size})",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = SlateInk
                    )
                    if (statementEntries.isEmpty()) {
                        Text("No transactions recorded for this period.", color = MutedInk)
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ForestTint, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("Date", modifier = Modifier.weight(1.1f), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ForestPrimary)
                            Text("Particulars", modifier = Modifier.weight(1.8f), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ForestPrimary)
                            Text("Cr / Dr", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, color = ForestPrimary)
                            Text("Bal", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, color = ForestPrimary)
                        }
                        statementEntries.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.date.take(5),
                                    modifier = Modifier.weight(1.1f),
                                    fontSize = 12.sp,
                                    color = MutedInk
                                )
                                Text(
                                    text = entry.particulars,
                                    modifier = Modifier.weight(1.8f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    color = SlateInk
                                )
                                Text(
                                    text = if (entry.credit > 0.0) "+₹${entry.credit.toInt()}" else "-₹${entry.debit.toInt()}",
                                    modifier = Modifier.weight(1f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.End,
                                    color = if (entry.credit > 0.0) PresentGreen else AbsentRed
                                )
                                Text(
                                    text = "₹${entry.balance.toInt()}",
                                    modifier = Modifier.weight(1f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.End,
                                    color = SlateInk
                                )
                            }
                            if (idx < statementEntries.lastIndex) {
                                HorizontalDivider(color = CardBorder)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SubtleSurface, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Closing Balance", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SlateInk)
                            Text(
                                text = com.farm.hisab.ui.components.formatInr(netProfit),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (netProfit >= 0) ForestPrimary else AbsentRed
                            )
                        }
                    }
                }
            }
        }

        // Category Expense Breakdown
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Category Expense Breakdown", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                val lines = categoryTotals.map { it.key to "₹${it.value.toInt()}" }
                                ReportExporter.shareFarmFinancialPdf(context, "Category Expense Breakdown", "Active Farm Expenses", lines)
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF")
                            }
                            IconButton(onClick = {
                                val lines = categoryTotals.map { it.key to "₹${it.value.toInt()}" }
                                ReportExporter.downloadFarmFinancialPdf(context, "Category Expense Breakdown", "Active Farm Expenses", lines)
                            }) {
                                Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = ForestPrimary, modifier = Modifier.size(20.dp))
                            }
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
                        Text("Pending Money / Udhar Report", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                        val udharLines = {
                            val lines = mutableListOf<Pair<String, String>>()
                            pendingReceivables.forEach { tx ->
                                val pName = parties.find { it.id == tx.partyId }?.name ?: tx.category
                                lines.add("Receive: $pName (${tx.date})" to "₹${(tx.totalAmount - tx.paidAmount).toInt()}")
                            }
                            pendingPayables.forEach { tx ->
                                val pName = parties.find { it.id == tx.partyId }?.name ?: tx.category
                                lines.add("Pay: $pName (${tx.date})" to "₹${(tx.totalAmount - tx.paidAmount).toInt()}")
                            }
                            lines
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                ReportExporter.shareFarmFinancialPdf(context, "Pending Udhar Report", "Receivables & Payables", udharLines())
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF")
                            }
                            IconButton(onClick = {
                                ReportExporter.downloadFarmFinancialPdf(context, "Pending Udhar Report", "Receivables & Payables", udharLines())
                            }) {
                                Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = ForestPrimary, modifier = Modifier.size(20.dp))
                            }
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
private fun FarmsReportsContent(viewModel: FarmViewModel) {
    val farms by viewModel.farms.collectAsState()
    val allCrops by viewModel.cropSeasons.collectAsState()
    val cropProfits by viewModel.cropProfitSummaries.collectAsState()
    val allTransactions by viewModel.unfilteredActiveTransactions.collectAsState()
    val allActivities by viewModel.activities.collectAsState()
    val allGroupEntries by viewModel.groupLabourEntries.collectAsState()
    val allDailyLogs by viewModel.allDailyLogs.collectAsState()
    val allWorkers by viewModel.allWorkers.collectAsState()
    val context = LocalContext.current
    val strings = com.farm.hisab.LocalAppStrings.current

    var selectedFarmId by remember { mutableStateOf<Int?>(null) } // null = All Farm Lands
    var farmMenuExpanded by remember { mutableStateOf(false) }
    var timeframe by remember { mutableStateOf("ALL") }
    var hideZeroInactive by remember { mutableStateOf(true) }

    val currentMonthPrefix = viewModel.todayDateString.take(7)
    var customStart by remember { mutableStateOf(formatDateDdMmYyyy("$currentMonthPrefix-01")) }
    var customEnd by remember { mutableStateOf(formatDateDdMmYyyy(viewModel.todayDateString)) }

    val dateRange = remember(timeframe, customStart, customEnd, currentMonthPrefix) {
        val cal = java.util.Calendar.getInstance()
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val start: String? = when (timeframe) {
            "THIS_MONTH" -> "$currentMonthPrefix-01"
            "3M" -> { cal.add(java.util.Calendar.MONTH, -3); fmt.format(cal.time) }
            "YEAR" -> "${cal.get(java.util.Calendar.YEAR)}-01-01"
            "CUSTOM" -> toIsoDateYyyyMmDd(customStart).takeIf { it.length >= 10 }
            else -> null
        }
        val end: String? = if (timeframe == "CUSTOM") {
            toIsoDateYyyyMmDd(customEnd).takeIf { it.length >= 10 }
        } else null
        start to end
    }

    val periodLabel = remember(timeframe, customStart, customEnd, strings) {
        when (timeframe) {
            "THIS_MONTH" -> strings.thisMonth
            "3M" -> strings.last3Months
            "YEAR" -> strings.thisYear
            "CUSTOM" -> "$customStart – $customEnd"
            else -> strings.allTime
        }
    }

    val filteredTransactions = remember(allTransactions, dateRange) {
        val (s, e) = dateRange
        allTransactions.filter { tx ->
            val iso = toIsoDateYyyyMmDd(tx.date)
            (s == null || iso >= s) && (e == null || iso <= e)
        }
    }
    val filteredActivities = remember(allActivities, dateRange) {
        val (s, e) = dateRange
        allActivities.filter { act ->
            val iso = toIsoDateYyyyMmDd(act.date)
            (s == null || iso >= s) && (e == null || iso <= e)
        }
    }
    val filteredGroupLabour = remember(allGroupEntries, dateRange) {
        val (s, e) = dateRange
        allGroupEntries.filter { g ->
            val iso = toIsoDateYyyyMmDd(g.date)
            (s == null || iso >= s) && (e == null || iso <= e)
        }
    }
    val filteredDailyLogs = remember(allDailyLogs, dateRange) {
        val (s, e) = dateRange
        allDailyLogs.filter { l ->
            val iso = toIsoDateYyyyMmDd(l.date)
            (s == null || iso >= s) && (e == null || iso <= e)
        }
    }

    val selectedFarm = remember(farms, selectedFarmId) { farms.find { it.id == selectedFarmId } }
    val farmLandReport = remember(
        selectedFarm,
        periodLabel,
        farms,
        allCrops,
        filteredTransactions,
        filteredActivities,
        filteredGroupLabour,
        filteredDailyLogs,
        allWorkers
    ) {
        ReportExporter.buildFarmLandReportData(
            farm = selectedFarm,
            periodLabel = periodLabel,
            allFarms = farms,
            crops = allCrops,
            transactions = filteredTransactions,
            activities = filteredActivities,
            groupLabourEntries = filteredGroupLabour,
            dailyLogs = filteredDailyLogs,
            workers = allWorkers,
            shareAdjusted = { amt, f -> viewModel.shareAdjustedAmount(amt, f) }
        )
    }

    val farmNameMap = remember(farms) { farms.associateBy({ it.id }, { it.name }) }
    val combinedByCrop = remember(cropProfits) {
        cropProfits.groupBy { it.crop.cropName.trim() }
            .mapValues { (_, list) -> list.sumOf { it.profit } }
    }

    val farmSummaryRows = remember(
        farms,
        allCrops,
        filteredTransactions,
        filteredActivities,
        filteredGroupLabour,
        filteredDailyLogs,
        hideZeroInactive
    ) {
        farms.map { farm ->
            val cropIds = allCrops.filter { !it.isArchived && it.farmId == farm.id }.map { it.id }.toSet()
            val fTxs = filteredTransactions.filter { it.farmId == farm.id }
            val linkedTxIds = fTxs.map { it.id.toLong() }.toSet()
            val inc = fTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
            val exp = fTxs.filter { it.type != "INCOME" }.sumOf { it.totalAmount } +
                filteredActivities.filter { it.cropSeasonId in cropIds }.sumOf { it.cost } +
                filteredGroupLabour.filter { it.farmId == farm.id && (it.linkedTxId == null || it.linkedTxId !in linkedTxIds) }.sumOf { it.totalDailyWage } +
                filteredDailyLogs.filter { it.farmId == farm.id && (it.linkedTxId == null || it.linkedTxId !in linkedTxIds) }.sumOf { it.advancePaid }
            val profit = viewModel.shareAdjustedAmount(inc - exp, farm)
            val hasActivity = fTxs.isNotEmpty() || exp > 0.0 || inc > 0.0
            Triple(farm, profit, hasActivity)
        }.filter { (_, profit, hasActivity) -> !hideZeroInactive || hasActivity || profit != 0.0 }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = GridSpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(GridSpacing.sectionGap),
        contentPadding = PaddingValues(top = GridSpacing.xs, bottom = GridSpacing.lg)
    ) {
        // 1. Farm Land Selector & Timeframe Filter
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Farm Land Report", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateInk)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { farmMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedFarm?.name ?: "All Farm Lands",
                                    color = SlateInk,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                            }
                        }
                        DropdownMenu(
                            expanded = farmMenuExpanded,
                            onDismissRequest = { farmMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Farm Lands") },
                                onClick = {
                                    selectedFarmId = null
                                    farmMenuExpanded = false
                                }
                            )
                            farms.forEach { farm ->
                                val tenureTag = if (farm.tenure == "Shared") " (${farm.sharePercent}%)" else ""
                                DropdownMenuItem(
                                    text = { Text("${farm.name}$tenureTag") },
                                    onClick = {
                                        selectedFarmId = farm.id
                                        farmMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                "ALL" to strings.allTime,
                                "THIS_MONTH" to strings.thisMonth,
                                "3M" to strings.last3Months,
                                "YEAR" to strings.thisYear,
                                "CUSTOM" to strings.customRange
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = timeframe == key,
                                onClick = { timeframe = key },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (timeframe == "CUSTOM") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniCalendarDateField(
                                value = customStart,
                                onDateSelected = { customStart = it },
                                label = "From",
                                modifier = Modifier.weight(1f)
                            )
                            MiniCalendarDateField(
                                value = customEnd,
                                onDateSelected = { customEnd = it },
                                label = "To",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Generated Farm Land Report Card (PDF & CSV Export)
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(GridSpacing.cardPadding), verticalArrangement = Arrangement.spacedBy(GridSpacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedFarm?.name ?: "All Farm Lands",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = SlateInk
                            )
                            val subtitle = selectedFarm?.let {
                                val t = if (it.tenure == "Shared") "Shared ${it.sharePercent}%" else it.tenure
                                listOf(it.area, it.location, t).filter { s -> s.isNotBlank() }.joinToString(" • ")
                            } ?: "${farms.size} plots • $periodLabel"
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                        }
                        StatusPillTag(
                            text = "${farmLandReport.entries.size} ${if (farmLandReport.entries.size == 1) "Entry" else "Entries"}",
                            bgColor = ForestTint,
                            textColor = ForestPrimary
                        )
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
                            Text("Income", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(formatInr(farmLandReport.totalIncome), fontWeight = FontWeight.Bold, color = PresentGreen)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(formatInr(farmLandReport.totalExpense), fontWeight = FontWeight.Bold, color = AbsentRed)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net P/L", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(
                                formatInr(farmLandReport.shareAdjustedNetProfit),
                                fontWeight = FontWeight.Bold,
                                color = if (farmLandReport.shareAdjustedNetProfit >= 0) ForestPrimary else AbsentRed
                            )
                        }
                    }

                    Text(
                        text = "Transactions: ${formatInr(farmLandReport.txExpense)} • Activities: ${formatInr(farmLandReport.activityExpense)} • Extra Labour: ${formatInr(farmLandReport.labourExpense)} • Yield: ${String.format(java.util.Locale.US, "%.1f", farmLandReport.totalYieldQuintals)} qtl",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ReportExporter.shareFarmLandPdf(context, farmLandReport) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { ReportExporter.downloadFarmLandPdf(context, farmLandReport) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ForestPrimary),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save PDF", fontSize = 12.sp, color = ForestPrimary, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { ReportExporter.shareFarmLandCsv(context, farmLandReport) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = SlateInk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share CSV", fontSize = 12.sp, color = SlateInk, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { ReportExporter.downloadFarmLandCsv(context, farmLandReport) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = SlateInk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save CSV", fontSize = 12.sp, color = SlateInk, maxLines = 1)
                        }
                    }

                    if (farmLandReport.entries.isNotEmpty()) {
                        HorizontalDivider(color = CardBorder)
                        Text("Recent Entries", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                        farmLandReport.entries.take(10).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(entry.label, fontSize = 12.sp, color = SlateInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${entry.date} • ${entry.source}", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                Text(
                                    text = when {
                                        entry.amount > 0.0 -> "+${formatInr(entry.amount)}"
                                        entry.amount < 0.0 -> "-${formatInr(kotlin.math.abs(entry.amount))}"
                                        else -> "No cost"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = when {
                                        entry.amount > 0.0 -> PresentGreen
                                        entry.amount < 0.0 -> AbsentRed
                                        else -> MutedInk
                                    }
                                )
                            }
                        }
                        if (farmLandReport.entries.size > 10) {
                            Text(
                                text = "+${farmLandReport.entries.size - 10} more entries included in PDF/CSV export",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                    } else {
                        Text("No entries recorded for this farm land in $periodLabel.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    }
                }
            }
        }

        // 3. Profit by Farm (rearranged from Finance)
        if (farms.isNotEmpty()) {
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.profitByFarm, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                            FilterChip(
                                selected = hideZeroInactive,
                                onClick = { hideZeroInactive = !hideZeroInactive },
                                label = { Text("Hide ₹0", fontSize = 12.sp) }
                            )
                        }
                        if (farmSummaryRows.isEmpty()) {
                            Text("No active farm transactions in this timeframe.", color = MutedInk)
                        } else {
                            farmSummaryRows.forEach { (farm, fProfit, _) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = if (farm.tenure == "Shared") "${farm.name} (${farm.sharePercent}%)" else farm.name,
                                        color = SlateInk
                                    )
                                    Text(formatInr(fProfit), fontWeight = FontWeight.Bold, color = if (fProfit >= 0) ForestPrimary else AbsentRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Crop Profitability (rearranged from Finance)
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.cropProfitability, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                        val cropLines = {
                            cropProfits.map {
                                val fName = it.crop.farmId?.let { id -> farmNameMap[id] } ?: it.crop.seasonName.ifBlank { "Plot" }
                                "${it.crop.cropName} ($fName)" to "In ₹${it.income.toInt()} | Out ₹${it.expense.toInt()} | P/L ₹${it.profit.toInt()}"
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                ReportExporter.shareFarmFinancialPdf(context, "Crop Profitability", "Active Crop Seasons", cropLines())
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF")
                            }
                            IconButton(onClick = {
                                ReportExporter.downloadFarmFinancialPdf(context, "Crop Profitability", "Active Crop Seasons", cropLines())
                            }) {
                                Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = ForestPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    if (cropProfits.isEmpty()) {
                        Text("No active crop seasons yet.", color = MutedInk)
                    } else {
                        cropProfits.forEach { cp ->
                            val fName = cp.crop.farmId?.let { farmNameMap[it] } ?: cp.crop.seasonName.ifBlank { "Plot" }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${cp.crop.cropName} ($fName)", color = SlateInk)
                                Text(formatInr(cp.profit), fontWeight = FontWeight.Bold, color = if (cp.profit >= 0) PresentGreen else AbsentRed)
                            }
                        }
                        if (combinedByCrop.isNotEmpty()) {
                            HorizontalDivider(color = CardBorder)
                            Text("Combined Crop Totals", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MutedInk)
                            combinedByCrop.forEach { (cropName, totalPl) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total $cropName", color = SlateInk, fontWeight = FontWeight.SemiBold)
                                    Text(formatInr(totalPl), fontWeight = FontWeight.Bold, color = if (totalPl >= 0) ForestPrimary else AbsentRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabourReportsContent(viewModel: FarmViewModel) {
    val workers by viewModel.workers.collectAsState()
    val groupEntries by viewModel.groupLabourEntries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val reportMonths by viewModel.reportMonths.collectAsState()
    val reportLogs by viewModel.reportLogs.collectAsState()
    val context = LocalContext.current

    // 0 = Permanent, 1 = Daily Wages, 2 = Farm Labour (Group / Gang Leaders)
    var labourCategory by remember { mutableIntStateOf(0) }
    var selectedLeaderFilter by remember { mutableStateOf<String?>(null) } // null = All Leaders

    val visibleWorkers = remember(workers, labourCategory) {
        when (labourCategory) {
            0 -> workers.filter { !isDailyWageWorker(it) }
            1 -> workers.filter { isDailyWageWorker(it) }
            else -> emptyList()
        }
    }

    var selectedWorkerId by remember(visibleWorkers) {
        mutableStateOf(visibleWorkers.firstOrNull()?.id)
    }
    var reportType by remember { mutableStateOf(WorkerReportType.BRIEF) }

    val selectedWorker = remember(visibleWorkers, selectedWorkerId) {
        visibleWorkers.find { it.id == selectedWorkerId } ?: visibleWorkers.firstOrNull()
    }

    val reportData = remember(selectedWorker, reportMonths, reportType, reportLogs) {
        if (labourCategory != 2 && selectedWorker != null && reportMonths.isNotEmpty()) {
            ReportExporter.buildReportData(
                worker = selectedWorker,
                selectedMonths = reportMonths,
                reportType = reportType,
                allReportLogs = reportLogs
            )
        } else null
    }

    val leaderOptions = remember(groupEntries) {
        groupEntries.map { it.groupLeaderName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    val groupReportData = remember(labourCategory, selectedLeaderFilter, reportMonths, groupEntries, farms) {
        if (labourCategory == 2 && reportMonths.isNotEmpty()) {
            ReportExporter.buildGroupLabourReportData(
                leaderFilter = selectedLeaderFilter,
                selectedMonths = reportMonths,
                allEntries = groupEntries,
                farms = farms
            )
        } else null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = GridSpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(GridSpacing.sectionGap),
        contentPadding = PaddingValues(top = GridSpacing.xs, bottom = GridSpacing.lg)
    ) {
        // Labour Type Selector: Permanent | Daily Wages | Farm Labour
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("Permanent", "Daily Wages", "Farm Labour").forEachIndexed { idx, label ->
                    val active = labourCategory == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { labourCategory = idx },
                        color = if (active) CardSurface else Color.Transparent,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else MutedInk
                        )
                    }
                }
            }
        }

        if (labourCategory == 2) {
            // --- Farm Labour (Group / Gang Leader) Report ---
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "1. Select Group Leader",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = SlateInk
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                val isAll = selectedLeaderFilter == null
                                FilterChip(
                                    selected = isAll,
                                    onClick = { selectedLeaderFilter = null },
                                    label = { Text("All Leaders") }
                                )
                            }
                            items(leaderOptions) { leader ->
                                val active = selectedLeaderFilter.equals(leader, ignoreCase = true)
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedLeaderFilter = leader },
                                    label = { Text(leader) }
                                )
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

            if (groupReportData == null || groupReportData.entries.isEmpty()) {
                item {
                    LedgerCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(36.dp))
                            Text("No farm labour entries in selected months", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        }
                    }
                }
            } else {
                item {
                    LedgerCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = groupReportData.leaderFilter ?: "All Group Leaders",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateInk
                            )
                            Text(
                                text = groupReportData.selectedMonths.joinToString(", ") { formatYearMonthLabel(it) },
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestAccent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SubtleSurface).padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Total Wages", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    Text(formatInr(groupReportData.totalWages), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ForestPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Workers", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    Text("${groupReportData.totalHeadcount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Entries", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    Text("${groupReportData.entries.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                }
                            }
                            if (groupReportData.byActivity.isNotEmpty()) {
                                HorizontalDivider(color = CardBorder)
                                groupReportData.byActivity.forEach { (act, hc, wage) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("$act ($hc workers)", style = MaterialTheme.typography.bodySmall, color = SlateInk)
                                        Text(formatInr(wage), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = ForestPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { ReportExporter.shareGroupLabourPdf(context, groupReportData) },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share PDF", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { ReportExporter.shareGroupLabourCsv(context, groupReportData) },
                                border = BorderStroke(1.dp, ForestPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Excel", color = ForestPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { ReportExporter.downloadGroupLabourPdf(context, groupReportData) },
                                border = BorderStroke(1.dp, ForestPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download PDF", color = ForestPrimary, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { ReportExporter.downloadGroupLabourCsv(context, groupReportData) },
                                border = BorderStroke(1.dp, ForestPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download CSV", color = ForestPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (labourCategory == 0) "1. Select Permanent Worker" else "1. Select Daily Wage Worker",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = SlateInk
                    )

                    if (visibleWorkers.isEmpty()) {
                        Text(
                            text = if (labourCategory == 0) "No permanent workers found. Add one in Labour -> Crew."
                            else "No daily wage workers found. Add one in Labour -> Crew.",
                            color = MutedInk
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(visibleWorkers, key = { it.id }) { worker ->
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
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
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
                    val combinedLogs = (reportData.absentLogs + reportData.halfDayLogs).sortedBy { it.date }
                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Absences & Half-Days (${reportData.absentLogs.size} Full, ${reportData.halfDayLogs.size} Half)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateInk
                            )
                            if (combinedLogs.isEmpty()) {
                                Text("No full-day or half-day absences in selected months.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                            } else {
                                combinedLogs.forEach { log ->
                                    val isHalf = log.attendance == 0.5
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isHalf) HalfTint.copy(alpha = 0.55f) else AbsentTint.copy(alpha = 0.55f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.farm.hisab.ui.components.formatDateDdMmYyyy(log.date),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateInk
                                            )
                                            if (log.notes.isNotBlank()) {
                                                Text(log.notes, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isHalf) HalfTint else AbsentTint
                                        ) {
                                            Text(
                                                text = if (isHalf) "Half Day" else "Full Day",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isHalf) HalfAmber else AbsentRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { ReportExporter.downloadPdf(context, reportData) },
                            border = BorderStroke(1.dp, ForestPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download PDF", color = ForestPrimary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { ReportExporter.downloadExcelCsv(context, reportData) },
                            border = BorderStroke(1.dp, ForestPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download CSV", color = ForestPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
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
                        if (data.worker.joiningDate.isNotBlank()) {
                            Text(
                                text = "Joined ${com.farm.hisab.ui.components.formatDateDdMmYyyy(data.worker.joiningDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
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
                        Text(
                            text = if (data.totalDaysWorked % 1.0 == 0.0) "${data.totalDaysWorked.toInt()}" else "${data.totalDaysWorked}",
                            style = MaterialTheme.typography.titleLarge,
                            color = PresentGreen,
                            fontWeight = FontWeight.Bold
                        )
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.6f)),
                    color = Color.Transparent
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(badgeBg.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Date",
                                modifier = Modifier.weight(1.2f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg
                            )
                            Text(
                                text = "Notes",
                                modifier = Modifier.weight(1.4f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg
                            )
                            if (showAmount) {
                                Text(
                                    text = "Amount",
                                    modifier = Modifier.weight(0.9f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    color = badgeFg
                                )
                            }
                        }
                        logs.forEachIndexed { idx, log ->
                            val rowBg = if (idx % 2 == 0) SubtleSurface.copy(alpha = 0.4f) else Color.Transparent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ReportExporter.formatDate(log.date),
                                    modifier = Modifier.weight(1.2f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlateInk
                                )
                                Text(
                                    text = log.notes.ifBlank { "—" },
                                    modifier = Modifier.weight(1.4f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk
                                )
                                if (showAmount) {
                                    Text(
                                        text = "₹${log.advancePaid.toInt()}",
                                        modifier = Modifier.weight(0.9f),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.End,
                                        color = HarvestAmber
                                    )
                                }
                            }
                            if (idx < logs.lastIndex) {
                                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

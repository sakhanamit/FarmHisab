package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmPlot
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.WorkerMonthlySummary
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@Composable
fun HisabScreen(
    viewModel: FarmViewModel,
    searchQuery: String = "",
    onSelectWorker: (Worker) -> Unit
) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val summaries by viewModel.monthlySummaries.collectAsState()
    val overallStats by viewModel.overallMonthStats.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val todayDate by viewModel.selectedDate.collectAsState()

    var showMonthPicker by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<Worker?>(null) }
    var payCrewTarget by remember { mutableStateOf<WorkerMonthlySummary?>(null) }
    var workerFilter by remember { mutableStateOf("ALL") } // ALL, DAILY, CONTRACT, DUE

    val filteredSummaries = remember(summaries, workerFilter, searchQuery) {
        summaries.filter { s ->
            val matchesSearch = searchQuery.isBlank() ||
                s.worker.name.contains(searchQuery, ignoreCase = true) ||
                s.worker.phone.contains(searchQuery)
            val isDaily = s.worker.type.equals("DAILY", ignoreCase = true) || s.worker.type.equals("TEMPORARY", ignoreCase = true)
            val isContract = !isDaily
            val matchesFilter = when (workerFilter) {
                "DAILY" -> isDaily
                "CONTRACT" -> isContract
                "DUE" -> s.netPayable > 0.0
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp)
    ) {
        // Labour Summary Card: Total Wages, Paid (green dot), Due (amber dot), Active Workers
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Wages", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                            Text(
                                text = formatInr(overallStats.totalGrossPayable),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ForestPrimary
                            )
                        }
                        StatusPillTag(
                            text = "${summaries.size} Active",
                            bgColor = ForestTint,
                            textColor = ForestPrimary
                        )
                    }

                    IncomeExpenseRatioBar(
                        income = overallStats.totalAdvanceGiven,
                        expense = overallStats.totalNetPayable.coerceAtLeast(0.0),
                        heightDp = 8,
                        incomeColor = PresentGreen,
                        expenseColor = HarvestAmber
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SubtleSurface)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(PresentGreen))
                            Column {
                                Text("Paid", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                Text(
                                    text = formatInr(overallStats.totalAdvanceGiven),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PresentGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(HarvestAmber))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Due", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                Text(
                                    text = formatInr(overallStats.totalNetPayable.coerceAtLeast(0.0)),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TemporaryOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pill Filter Row: All, Daily, Contract, Due
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All",
                    "DAILY" to "Daily",
                    "CONTRACT" to "Contract",
                    "DUE" to "Due"
                ).forEach { (key, label) ->
                    val active = workerFilter == key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { workerFilter = key },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) ForestPrimary else CardSurface,
                        border = BorderStroke(1.dp, if (active) ForestPrimary else CardBorder)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else SlateInk
                        )
                    }
                }
            }
        }

        if (filteredSummaries.isEmpty()) {
            item {
                LedgerCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No matching worker records for this month", color = MutedInk)
                    }
                }
            }
        } else {
            items(filteredSummaries, key = { it.worker.id }) { summary ->
                val isDue = summary.netPayable > 0.0
                val isDaily = summary.worker.type.equals("DAILY", ignoreCase = true) ||
                    summary.worker.type.equals("TEMPORARY", ignoreCase = true)
                LedgerCard(onClick = { onSelectWorker(summary.worker) }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                WorkerAvatar(summary.worker)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(summary.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                    val rateLabel = if (isDaily) {
                                        "Daily • ₹${summary.worker.rate.toInt()}/d × ${summary.totalAttendanceDays}d"
                                    } else {
                                        "Contract • ₹${summary.worker.rate.toInt()}/mo"
                                    }
                                    Text(rateLabel, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                            }
                            StatusPillTag(
                                text = if (isDue) "Due" else "Paid",
                                bgColor = if (isDue) AmberTint else PresentTint,
                                textColor = if (isDue) TemporaryOrange else PresentGreen
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Earned: ${formatInr(summary.grossSalary)}", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                                Text("Paid: ${formatInr(summary.totalAdvancePaid)}", style = MaterialTheme.typography.labelMedium, color = PresentGreen, fontWeight = FontWeight.SemiBold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isDue) {
                                    Text(
                                        text = formatInr(summary.netPayable),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TemporaryOrange
                                    )
                                }
                                OutlinedButton(
                                    onClick = { payCrewTarget = summary },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, ForestPrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isDue) "Pay Now" else "Mark Paid",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMonthPicker) {
        SingleMonthPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = { viewModel.setSelectedMonth(it) }
        )
    }

    editingWorker?.let { worker ->
        EditWorkerDialog(
            worker = worker,
            onDismiss = { editingWorker = null },
            onSave = {
                viewModel.updateWorker(it)
                editingWorker = null
            }
        )
    }

    payCrewTarget?.let { targetSummary ->
        PayCrewDialog(
            summary = targetSummary,
            farms = farms,
            todayDate = todayDate,
            onDismiss = { payCrewTarget = null },
            onPay = { amount, farmId, date, notes ->
                viewModel.payCrewToLedger(
                    worker = targetSummary.worker,
                    amount = amount,
                    farmId = farmId,
                    date = date,
                    notes = notes
                )
                payCrewTarget = null
            }
        )
    }
}

@Composable
private fun PayCrewDialog(
    summary: WorkerMonthlySummary,
    farms: List<FarmPlot>,
    todayDate: String,
    onDismiss: () -> Unit,
    onPay: (amount: Double, farmId: Int?, date: String, notes: String) -> Unit
) {
    val isDaily = com.farm.hisab.isDailyWageWorker(summary.worker)
    var amountText by remember {
        mutableStateOf(summary.netPayable.coerceAtLeast(0.0).toInt().takeIf { it > 0 }?.toString() ?: "")
    }
    var selectedFarmId by remember { mutableStateOf<Int?>(null) } // null = Daily Book
    var date by remember { mutableStateOf(formatDateDdMmYyyy(todayDate)) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text("Pay Crew • ${summary.worker.name}", fontWeight = FontWeight.Bold, color = ForestPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Wage Amount ₹") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isDaily) {
                    Text("Assign Wage Expense To:", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val strings = com.farm.hisab.LocalAppStrings.current
                            FilterChip(
                                selected = selectedFarmId == null,
                                onClick = { selectedFarmId = null },
                                label = { Text(strings.dailyBook) }
                            )
                        }
                        items(farms.size) { idx ->
                            val farm = farms[idx]
                            FilterChip(
                                selected = selectedFarmId == farm.id,
                                onClick = { selectedFarmId = farm.id },
                                label = { Text(farm.name) }
                            )
                        }
                    }
                }
                MiniCalendarDateField(value = date, onDateSelected = { date = it }, label = "Payment Date")
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onPay(amt, selectedFarmId, date, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Record Payment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

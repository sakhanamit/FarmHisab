package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@Composable
fun HisabScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit
) {
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val summaries by viewModel.monthlySummaries.collectAsState()
    val overallStats by viewModel.overallMonthStats.collectAsState()

    var showMonthPicker by remember { mutableStateOf(false) }
    var editingWorker by remember { mutableStateOf<Worker?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Clean Light Fintech Hero Balance Card (Wise / Afterpay style)
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.setSelectedMonth(shiftYearMonth(selectedMonth, -1)) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month", tint = SlateInk)
                        }

                        Surface(
                            onClick = { showMonthPicker = true },
                            shape = RoundedCornerShape(20.dp),
                            color = ForestTint
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatYearMonthLabel(selectedMonth),
                                    color = ForestPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.setSelectedMonth(shiftYearMonth(selectedMonth, 1)) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month", tint = SlateInk)
                        }
                    }

                    Column {
                        Text("Net Balance Due", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                        Text(
                            text = "₹${overallStats.totalNetPayable.toInt()}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ForestPrimary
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
                            Text("Gross Earned", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text("₹${overallStats.totalGrossPayable.toInt()}", style = MaterialTheme.typography.titleMedium, color = SlateInk, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Advances Paid", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text("₹${overallStats.totalAdvanceGiven.toInt()}", style = MaterialTheme.typography.titleMedium, color = AbsentRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (summaries.isEmpty()) {
            item {
                LedgerCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No worker records for this month", color = MutedInk)
                    }
                }
            }
        } else {
            items(summaries, key = { it.worker.id }) { summary ->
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
                                Column {
                                    Text(summary.worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    WorkerTypeChip(summary.worker)
                                }
                            }
                            IconButton(onClick = { editingWorker = summary.worker }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Worker", tint = MutedInk, modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("P: ${summary.fullDaysCount}", style = MaterialTheme.typography.labelMedium, color = PresentGreen, fontWeight = FontWeight.Bold)
                            Text("½: ${summary.halfDaysCount}", style = MaterialTheme.typography.labelMedium, color = HalfAmber, fontWeight = FontWeight.Bold)
                            Text("A: ${summary.absentDaysCount}", style = MaterialTheme.typography.labelMedium, color = AbsentRed, fontWeight = FontWeight.Bold)
                            Text("Total: ${summary.totalAttendanceDays}d", style = MaterialTheme.typography.labelMedium, color = SlateInk, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Earned: ₹${summary.grossSalary.toInt()}", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                                Text("Advance: ₹${summary.totalAdvancePaid.toInt()}", style = MaterialTheme.typography.labelMedium, color = AbsentRed)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Due", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                Text(
                                    text = "₹${summary.netPayable.toInt()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.netPayable >= 0) ForestPrimary else AbsentRed
                                )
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
}

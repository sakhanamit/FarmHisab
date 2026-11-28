package com.farm.hisab.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.DailyLog
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TodayScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val dailyLogs by viewModel.dailyLogsForSelectedDate.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val context = LocalContext.current

    var filterType by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var advanceDialogTarget by remember { mutableStateOf<Pair<Worker, DailyLog?>?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val prettyFormatter = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }

    val prettyDate = remember(selectedDate) {
        try {
            val d = dateFormatter.parse(selectedDate)
            if (d != null) prettyFormatter.format(d) else selectedDate
        } catch (_: Exception) {
            selectedDate
        }
    }

    fun changeDate(offset: Int) {
        try {
            val date = dateFormatter.parse(selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.DAY_OF_MONTH, offset)
            }
            viewModel.setSelectedDate(dateFormatter.format(cal.time))
        } catch (_: Exception) {
            viewModel.setSelectedDate(viewModel.todayDateString)
        }
    }

    fun openCalendarPicker() {
        try {
            val date = dateFormatter.parse(selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply { time = date }
            DatePickerDialog(
                context,
                { _, y, m, d ->
                    val picked = Calendar.getInstance().apply { set(y, m, d) }
                    viewModel.setSelectedDate(dateFormatter.format(picked.time))
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open calendar", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredWorkers = remember(workers, filterType, searchQuery) {
        workers.filter { worker ->
            val matchesType = when (filterType) {
                "PERMANENT" -> worker.type == "PERMANENT" || worker.type == "REGULAR"
                "TEMPORARY" -> worker.type == "TEMPORARY"
                else -> true
            }
            val matchesSearch = worker.name.contains(searchQuery, ignoreCase = true) ||
                worker.phone.contains(searchQuery)
            matchesType && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // Clean Light Fintech Hero Card (Affirm / Starling style)
        item {
            LedgerCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { changeDate(-1) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day", tint = SlateInk)
                        }

                        Surface(
                            onClick = { openCalendarPicker() },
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
                                    text = if (selectedDate == viewModel.todayDateString) "Today • $prettyDate" else prettyDate,
                                    color = ForestPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = { changeDate(1) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day", tint = SlateInk)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = PresentTint
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Present", style = MaterialTheme.typography.labelMedium, color = PresentGreen)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${todayStats.presentCount} / ${todayStats.totalWorkers}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ForestPrimary
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = AmberTint
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Advances Paid", style = MaterialTheme.typography.labelMedium, color = TemporaryOrange)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "₹${todayStats.totalAdvanceGivenToday.toInt()}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SlateInk
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search & Segmented Control (Apple Wallet / Revolut style)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search worker by name or phone") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedInk) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = ForestPrimary,
                        unfocusedBorderColor = CardBorder
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf("ALL" to "All Crew", "PERMANENT" to "Permanent", "TEMPORARY" to "Daily Wage").forEach { (key, label) ->
                        val active = filterType == key
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { filterType = key },
                            color = if (active) CardSurface else Color.Transparent,
                            shadowElevation = if (active) 1.dp else 0.dp,
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 7.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) SlateInk else MutedInk
                            )
                        }
                    }
                }
            }
        }

        if (filteredWorkers.isEmpty()) {
            item {
                LedgerCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No workers match your filter", color = MutedInk)
                    }
                }
            }
        } else {
            items(filteredWorkers, key = { it.id }) { worker ->
                val log = dailyLogs.find { it.workerId == worker.id }
                LedgerCard(onClick = { onSelectWorker(worker) }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                WorkerAvatar(worker)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    WorkerTypeChip(worker)
                                }
                            }

                            val adv = log?.advancePaid ?: 0.0
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { advanceDialogTarget = worker to log },
                                color = if (adv > 0) AmberTint else SubtleSurface,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CurrencyRupee,
                                        contentDescription = "Advance",
                                        tint = if (adv > 0) TemporaryOrange else MutedInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (adv > 0) "${adv.toInt()}" else "Adv",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (adv > 0) TemporaryOrange else MutedInk
                                    )
                                }
                            }
                        }

                        AttendanceSegmentedRow(
                            attendance = log?.attendance,
                            onSelect = { newAttendance ->
                                viewModel.saveLog(
                                    date = selectedDate,
                                    workerId = worker.id,
                                    attendance = newAttendance,
                                    advancePaid = log?.advancePaid ?: 0.0,
                                    notes = log?.notes ?: "",
                                    otHours = log?.overtimeHours ?: 0.0
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    advanceDialogTarget?.let { (worker, log) ->
        AdvanceEntryDialog(
            workerName = worker.name,
            dateLabel = selectedDate,
            initialAdvance = log?.advancePaid ?: 0.0,
            initialNotes = log?.notes ?: "",
            onDismiss = { advanceDialogTarget = null },
            onSave = { amount, notes ->
                viewModel.saveLog(
                    date = selectedDate,
                    workerId = worker.id,
                    attendance = log?.attendance ?: 1.0,
                    advancePaid = amount,
                    notes = notes,
                    otHours = log?.overtimeHours ?: 0.0
                )
                advanceDialogTarget = null
            }
        )
    }
}

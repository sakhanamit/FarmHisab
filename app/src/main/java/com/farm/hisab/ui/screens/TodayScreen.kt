package com.farm.hisab.ui.screens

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
import com.farm.hisab.FarmPlot
import com.farm.hisab.FarmViewModel
import com.farm.hisab.TodaySummaryStats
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
    val farms by viewModel.farms.collectAsState()
    val dailyLogs by viewModel.dailyLogsForSelectedDate.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()
    val context = LocalContext.current

    TodayScreenContent(
        selectedDate = selectedDate,
        todayDateString = viewModel.todayDateString,
        workers = workers,
        farms = farms,
        dailyLogs = dailyLogs,
        todayStats = todayStats,
        onSetSelectedDate = { viewModel.setSelectedDate(it) },
        onSaveLog = { date, workerId, attendance, advancePaid, notes, otHours ->
            viewModel.saveLog(date, workerId, attendance, advancePaid, notes, otHours)
        },
        onPayCrewToLedger = { worker, amount, farmId, date, notes, category ->
            viewModel.payCrewToLedger(worker, amount, farmId, date, notes, category)
        },
        onSelectWorker = onSelectWorker
    )
}

@Composable
fun TodayScreenContent(
    selectedDate: String,
    todayDateString: String,
    workers: List<Worker>,
    farms: List<FarmPlot>,
    dailyLogs: List<DailyLog>,
    todayStats: TodaySummaryStats,
    onSetSelectedDate: (String) -> Unit = {},
    onSaveLog: (date: String, workerId: Int, attendance: Double, advancePaid: Double, notes: String, otHours: Double) -> Unit = { _, _, _, _, _, _ -> },
    onPayCrewToLedger: (Worker, Double, Int?, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onSelectWorker: (Worker) -> Unit = {}
) {
    var filterType by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var linkedFarmId by remember { mutableStateOf<Int?>(null) } // null = Daily Book
    var advanceDialogTarget by remember { mutableStateOf<Pair<Worker, DailyLog?>?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val prettyFormatter = remember { SimpleDateFormat("EEE, dd-MM-yyyy", Locale.getDefault()) }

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
            onSetSelectedDate(dateFormatter.format(cal.time))
        } catch (_: Exception) {
            onSetSelectedDate(todayDateString)
        }
    }

    var showMiniCalendar by remember { mutableStateOf(false) }

    fun openCalendarPicker() {
        showMiniCalendar = true
    }

    val filteredWorkers = remember(workers, filterType, searchQuery) {
        workers.filter { worker ->
            val matchesType = when (filterType) {
                "PERMANENT" -> worker.type == "PERMANENT" || worker.type == "REGULAR"
                "TEMPORARY" -> worker.type == "TEMPORARY"
                "DRIVER" -> worker.type == "DRIVER"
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
                                    text = if (selectedDate == todayDateString) "Today • $prettyDate" else prettyDate,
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
                                val strings = com.farm.hisab.LocalAppStrings.current
                                Text(strings.presentToday, style = MaterialTheme.typography.labelMedium, color = PresentGreen)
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
                                val strings = com.farm.hisab.LocalAppStrings.current
                                Text(strings.advancesPaid, style = MaterialTheme.typography.labelMedium, color = TemporaryOrange)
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
                    listOf("ALL" to "All", "PERMANENT" to "Staff", "TEMPORARY" to "Daily", "DRIVER" to "Drivers").forEach { (key, label) ->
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

                val strings = com.farm.hisab.LocalAppStrings.current
                // Link attendance & cash advances to a specific Farm or Daily Book
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.linkAttendanceTo,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = linkedFarmId == null,
                                onClick = { linkedFarmId = null },
                                label = { Text(strings.dailyBook, fontSize = 12.sp) }
                            )
                        }
                        items(farms, key = { it.id }) { farm ->
                            FilterChip(
                                selected = linkedFarmId == farm.id,
                                onClick = { linkedFarmId = farm.id },
                                label = { Text(farm.name, fontSize = 12.sp) }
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
                                val linkedName = farms.find { it.id == linkedFarmId }?.name ?: "Daily Book"
                                val existingNotes = log?.notes ?: ""
                                val updatedNotes = if (existingNotes.isBlank()) "[$linkedName]" else existingNotes
                                onSaveLog(
                                    selectedDate,
                                    worker.id,
                                    newAttendance,
                                    log?.advancePaid ?: 0.0,
                                    updatedNotes,
                                    log?.overtimeHours ?: 0.0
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
            dateLabel = formatDateDdMmYyyy(selectedDate),
            initialAdvance = log?.advancePaid ?: 0.0,
            initialNotes = log?.notes ?: "",
            onDismiss = { advanceDialogTarget = null },
            onSave = { amount, notes ->
                val linkedName = farms.find { it.id == linkedFarmId }?.name ?: "Daily Book"
                onSaveLog(
                    selectedDate,
                    worker.id,
                    log?.attendance ?: 1.0,
                    amount,
                    notes.ifBlank { "[$linkedName]" },
                    log?.overtimeHours ?: 0.0
                )
                if (amount > 0.0) {
                    onPayCrewToLedger(
                        worker,
                        amount,
                        linkedFarmId,
                        formatDateDdMmYyyy(selectedDate),
                        notes.ifBlank { "Cash Advance ($linkedName)" },
                        if (linkedFarmId != null) "Labour" else "Labour Advance"
                    )
                }
                advanceDialogTarget = null
            }
        )
    }

    if (showMiniCalendar) {
        MiniCalendarDialog(
            initialDate = formatDateDdMmYyyy(selectedDate),
            onDismiss = { showMiniCalendar = false },
            onDateSelected = { picked ->
                onSetSelectedDate(toIsoDateYyyyMmDd(picked))
                showMiniCalendar = false
            }
        )
    }
}

package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.DailyLog
import com.farm.hisab.FarmPlot
import com.farm.hisab.FarmViewModel
import com.farm.hisab.TodaySummaryStats
import com.farm.hisab.Worker
import com.farm.hisab.isDailyWageWorker
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

private val DAILY_WAGE_ACTIVITIES = listOf(
    "Land Preparation",
    "Sowing",
    "Irrigation",
    "Fertilizer",
    "Spraying",
    "Weeding",
    "Harvesting",
    "+ Custom"
)

private data class DailyWorkDialogRequest(
    val worker: Worker,
    val existingLog: DailyLog?
)

@Composable
fun TodayScreen(
    viewModel: FarmViewModel,
    externalSearchQuery: String = "",
    onSelectWorker: (Worker) -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val dailyLogs by viewModel.dailyLogsForSelectedDate.collectAsState()
    val monthlyLogs by viewModel.monthlyLogs.collectAsState()
    val todayStats by viewModel.todayStats.collectAsState()

    TodayScreenContent(
        selectedDate = selectedDate,
        selectedMonth = selectedMonth,
        todayDateString = viewModel.todayDateString,
        workers = workers,
        farms = farms,
        dailyLogs = dailyLogs,
        monthlyLogs = monthlyLogs,
        todayStats = todayStats,
        externalSearchQuery = externalSearchQuery,
        onSetSelectedDate = { viewModel.setSelectedDate(it) },
        onSaveLog = { date, workerId, attendance, advancePaid, notes, otHours ->
            viewModel.saveLog(date, workerId, attendance, advancePaid, notes, otHours)
        },
        onSaveStaffAdvance = { date, worker, attendance, advancePaid, notes, otHours ->
            viewModel.saveStaffAdvance(date, worker, attendance, advancePaid, notes, otHours)
        },
        onSaveDailyWageLog = { oldDate, date, worker, attendance, advancePaid, farmId, activityType, notes, existingLinkedTxId ->
            viewModel.saveDailyWageLog(
                oldDate = oldDate,
                date = date,
                worker = worker,
                attendance = attendance,
                advancePaid = advancePaid,
                farmId = farmId,
                activityType = activityType,
                notes = notes,
                existingLinkedTxId = existingLinkedTxId
            )
        },
        onDeleteDailyLog = { log -> viewModel.deleteDailyLog(log) },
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
    selectedMonth: String = selectedDate.take(7),
    monthlyLogs: List<DailyLog> = dailyLogs,
    externalSearchQuery: String = "",
    onSetSelectedDate: (String) -> Unit = {},
    onSaveLog: (date: String, workerId: Int, attendance: Double, advancePaid: Double, notes: String, otHours: Double) -> Unit = { _, _, _, _, _, _ -> },
    onSaveStaffAdvance: (date: String, worker: Worker, attendance: Double, advancePaid: Double, notes: String, otHours: Double) -> Unit = { _, _, _, _, _, _ -> },
    onSaveDailyWageLog: (
        oldDate: String?,
        date: String,
        worker: Worker,
        attendance: Double,
        advancePaid: Double,
        farmId: Int?,
        activityType: String,
        notes: String,
        existingLinkedTxId: Long?
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDeleteDailyLog: (DailyLog) -> Unit = {},
    onSelectWorker: (Worker) -> Unit = {}
) {
    var filterType by remember { mutableStateOf("ALL") } // ALL, PERMANENT (Staff), TEMPORARY (Daily)
    val searchQuery = externalSearchQuery
    var advanceDialogTarget by remember { mutableStateOf<Pair<Worker, DailyLog?>?>(null) }
    var dailyWorkDialogTarget by remember { mutableStateOf<DailyWorkDialogRequest?>(null) }
    var deletingDailyLog by remember { mutableStateOf<Pair<Worker, DailyLog>?>(null) }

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

    val filteredWorkers = remember(workers, filterType, searchQuery) {
        workers.filter { worker ->
            val isDaily = isDailyWageWorker(worker)
            val matchesType = when (filterType) {
                "PERMANENT" -> !isDaily
                "TEMPORARY" -> isDaily
                else -> true
            }
            val matchesSearch = worker.name.contains(searchQuery, ignoreCase = true) ||
                worker.phone.contains(searchQuery)
            matchesType && matchesSearch
        }
    }

    // Hero stats tailored to active sub-filter
    val staffWorkers = remember(workers) { workers.filter { !isDailyWageWorker(it) } }
    val dailyWorkers = remember(workers) { workers.filter { isDailyWageWorker(it) } }

    val heroPresentCount = remember(filterType, staffWorkers, dailyLogs, todayStats) {
        if (filterType == "PERMANENT") {
            val staffIds = staffWorkers.map { it.id }.toSet()
            dailyLogs.count { it.workerId in staffIds && it.attendance > 0.0 }
        } else {
            todayStats.presentCount
        }
    }
    val heroTotalWorkers = if (filterType == "PERMANENT") staffWorkers.size else todayStats.totalWorkers
    val heroAdvanceToday = remember(filterType, staffWorkers, dailyLogs, todayStats) {
        if (filterType == "PERMANENT") {
            val staffIds = staffWorkers.map { it.id }.toSet()
            dailyLogs.filter { it.workerId in staffIds }.sumOf { it.advancePaid }
        } else {
            todayStats.totalAdvanceGivenToday
        }
    }

    val dailyMonthSummary = remember(dailyWorkers, monthlyLogs) {
        val dailyWorkerMap = dailyWorkers.associateBy { it.id }
        var totalDays = 0.0
        var totalEarned = 0.0
        var totalAdvances = 0.0
        var entryCount = 0
        monthlyLogs.forEach { log ->
            val worker = dailyWorkerMap[log.workerId] ?: return@forEach
            if (log.attendance > 0.0 || log.advancePaid > 0.0) {
                totalDays += log.attendance
                totalEarned += worker.rate * log.attendance
                totalAdvances += log.advancePaid
                entryCount++
            }
        }
        Triple(totalDays, totalEarned, totalAdvances) to entryCount
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 128.dp)
    ) {
        // Hero Summary Card: Month summary for Daily Wages, Date attendance card for Staff / All
        item {
            if (filterType == "TEMPORARY") {
                val (totals, entryCount) = dailyMonthSummary
                val (totalDays, totalEarned, totalAdvances) = totals
                LedgerCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Daily Wages • ${formatYearMonthLabel(selectedMonth)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedInk
                                )
                                Text(
                                    text = formatInr(totalEarned),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ForestPrimary
                                )
                            }
                            StatusPillTag(
                                text = "$entryCount ${if (entryCount == 1) "Work Day" else "Work Days"}",
                                bgColor = ForestTint,
                                textColor = ForestPrimary
                            )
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
                                    Text("Days Worked", style = MaterialTheme.typography.labelMedium, color = PresentGreen)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formatDaysCount(totalDays),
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
                                        text = formatInr(totalAdvances),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = SlateInk
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LedgerCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                onClick = { showMiniCalendar = true },
                                shape = RoundedCornerShape(999.dp),
                                color = ForestTint,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (selectedDate == todayDateString) "Today • $prettyDate" else prettyDate,
                                        color = ForestPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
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
                                        text = "$heroPresentCount / $heroTotalWorkers",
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
                                        text = formatInr(heroAdvanceToday),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = SlateInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Segmented Filter Control: All | Staff | Daily (NO farm-land link bar in Permanent Labour)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("ALL" to "All", "PERMANENT" to "Staff", "TEMPORARY" to "Daily").forEach { (key, label) ->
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

        if (filteredWorkers.isEmpty()) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val emptyText = when (filterType) {
                            "PERMANENT" -> "No staff workers yet"
                            "TEMPORARY" -> "No daily wage workers yet"
                            else -> "No workers match your filter"
                        }
                        Text(emptyText, fontWeight = FontWeight.SemiBold, color = SlateInk)
                        if (searchQuery.isBlank()) {
                            Text(
                                text = "Tap '+' to add a ${if (filterType == "TEMPORARY") "daily wage" else "farm"} worker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredWorkers, key = { it.id }) { worker ->
                if (isDailyWageWorker(worker)) {
                    val workerMonthLogs = remember(monthlyLogs, worker.id) {
                        monthlyLogs
                            .filter { it.workerId == worker.id && (it.attendance > 0.0 || it.advancePaid > 0.0) }
                            .sortedByDescending { it.date }
                    }
                    DailyWageWorkerCard(
                        worker = worker,
                        selectedMonth = selectedMonth,
                        monthLogs = workerMonthLogs,
                        farms = farms,
                        onOpenRegister = { onSelectWorker(worker) },
                        onLogWork = {
                            dailyWorkDialogTarget = DailyWorkDialogRequest(worker = worker, existingLog = null)
                        },
                        onEditWorkLog = { log ->
                            dailyWorkDialogTarget = DailyWorkDialogRequest(worker = worker, existingLog = log)
                        }
                    )
                } else {
                    val log = dailyLogs.find { it.workerId == worker.id }
                    StaffAttendanceCard(
                        worker = worker,
                        log = log,
                        onOpenRegister = { onSelectWorker(worker) },
                        onOpenAdvance = { advanceDialogTarget = worker to log },
                        onSelectAttendance = { newAttendance ->
                            onSaveLog(
                                selectedDate,
                                worker.id,
                                newAttendance,
                                log?.advancePaid ?: 0.0,
                                log?.notes ?: "",
                                log?.overtimeHours ?: 0.0
                            )
                        }
                    )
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
                onSaveStaffAdvance(
                    selectedDate,
                    worker,
                    log?.attendance ?: 0.0,
                    amount,
                    notes,
                    log?.overtimeHours ?: 0.0
                )
                advanceDialogTarget = null
            }
        )
    }

    dailyWorkDialogTarget?.let { request ->
        LogDailyWorkDialog(
            worker = request.worker,
            initialLog = request.existingLog,
            defaultDate = selectedDate,
            farms = farms,
            onDismiss = { dailyWorkDialogTarget = null },
            onSave = { date, attendance, advancePaid, farmId, activityType, notes ->
                onSaveDailyWageLog(
                    request.existingLog?.date,
                    date,
                    request.worker,
                    attendance,
                    advancePaid,
                    farmId,
                    activityType,
                    notes,
                    request.existingLog?.linkedTxId
                )
                dailyWorkDialogTarget = null
            },
            onDelete = request.existingLog?.let { targetLog ->
                {
                    dailyWorkDialogTarget = null
                    deletingDailyLog = request.worker to targetLog
                }
            }
        )
    }

    deletingDailyLog?.let { (worker, log) ->
        AlertDialog(
            onDismissRequest = { deletingDailyLog = null },
            containerColor = CardSurface,
            title = { Text("Delete Work Entry?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = {
                val advNote = if (log.advancePaid > 0.0) " Its linked advance of ${formatInr(log.advancePaid)} will also be removed from the ledger." else ""
                Text("Delete ${worker.name}'s work log for ${formatDateDdMmYyyy(log.date)}?$advNote")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDailyLog(log)
                        deletingDailyLog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDailyLog = null }) { Text("Cancel", color = MutedInk) }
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

@Composable
private fun StaffAttendanceCard(
    worker: Worker,
    log: DailyLog?,
    onOpenRegister: () -> Unit,
    onOpenAdvance: () -> Unit,
    onSelectAttendance: (Double) -> Unit
) {
    LedgerCard(onClick = onOpenRegister) {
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
                        .clickable { onOpenAdvance() },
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
                onSelect = onSelectAttendance
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyWageWorkerCard(
    worker: Worker,
    selectedMonth: String,
    monthLogs: List<DailyLog>,
    farms: List<FarmPlot>,
    onOpenRegister: () -> Unit,
    onLogWork: () -> Unit,
    onEditWorkLog: (DailyLog) -> Unit
) {
    val totalDays = remember(monthLogs) { monthLogs.sumOf { it.attendance } }
    val totalEarned = worker.rate * totalDays
    val totalAdvance = remember(monthLogs) { monthLogs.sumOf { it.advancePaid } }

    LedgerCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenRegister() }
                        .padding(end = 8.dp)
                ) {
                    WorkerAvatar(worker)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Spacer(modifier = Modifier.height(2.dp))
                        WorkerTypeChip(worker)
                    }
                }

                Surface(
                    onClick = onLogWork,
                    shape = RoundedCornerShape(999.dp),
                    color = ForestPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Log Work",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Log Work",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (monthLogs.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SubtleSurface
                ) {
                    Text(
                        text = "No work days logged in ${formatYearMonthLabel(selectedMonth)}. Tap '+ Log Work' to record a day.",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                }
            } else {
                // Monthly tally strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SubtleSurface)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatDaysCount(totalDays)} ${if (totalDays == 1.0) "day" else "days"} • Earned ${formatInr(totalEarned)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk
                    )
                    Text(
                        text = "Adv ${formatInr(totalAdvance)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (totalAdvance > 0) TemporaryOrange else MutedInk
                    )
                }

                // Logged work days (only days they actually worked / got advance)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    monthLogs.forEach { entry ->
                        val farmName = entry.farmId?.let { id ->
                            farms.find { it.id == id }?.name?.let { normalizePlotName(it) }
                        }
                        val (dayLabel, dayBg, dayFg) = when {
                            entry.attendance >= 0.75 -> Triple("Full Day", PresentTint, PresentGreen)
                            entry.attendance > 0.0 -> Triple("Half Day", HalfTint, HalfAmber)
                            else -> Triple("Advance Only", AmberTint, TemporaryOrange)
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onEditWorkLog(entry) },
                            shape = RoundedCornerShape(12.dp),
                            color = CanvasBg,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = formatDateDdMmYyyy(entry.date),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateInk
                                        )
                                        StatusPillTag(text = dayLabel, bgColor = dayBg, textColor = dayFg)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (entry.advancePaid > 0.0) {
                                            StatusPillTag(
                                                text = "Adv ${formatInr(entry.advancePaid)}",
                                                bgColor = AmberTint,
                                                textColor = TemporaryOrange
                                            )
                                        }
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Work Entry",
                                            tint = MutedInk,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (entry.activityType.isNotBlank()) {
                                        StatusPillTag(
                                            text = entry.activityType,
                                            bgColor = ForestTint,
                                            textColor = ForestPrimary
                                        )
                                    }
                                    StatusPillTag(
                                        text = farmName ?: "Daily Book",
                                        bgColor = SubtleSurface,
                                        textColor = SlateInk
                                    )
                                }

                                if (entry.notes.isNotBlank()) {
                                    Text(
                                        text = entry.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
internal fun LogDailyWorkDialog(
    worker: Worker,
    initialLog: DailyLog?,
    defaultDate: String,
    farms: List<FarmPlot>,
    onDismiss: () -> Unit,
    onSave: (
        date: String,
        attendance: Double,
        advancePaid: Double,
        farmId: Int?,
        activityType: String,
        notes: String
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEditing = initialLog != null
    var date by remember { mutableStateOf(initialLog?.date ?: defaultDate) }
    var attendance by remember {
        mutableDoubleStateOf(
            when {
                initialLog == null -> 1.0
                initialLog.attendance in 0.1..0.74 -> 0.5
                else -> 1.0
            }
        )
    }
    var selectedFarmId by remember { mutableStateOf(initialLog?.farmId) }
    val initialAct = initialLog?.activityType.orEmpty().ifBlank { "Sowing" }
    val inCore = DAILY_WAGE_ACTIVITIES.contains(initialAct)
    var activityChoice by remember { mutableStateOf(if (inCore) initialAct else "+ Custom") }
    var customActivity by remember { mutableStateOf(if (inCore) "" else initialAct) }
    var advanceText by remember {
        mutableStateOf(
            initialLog?.advancePaid?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var notes by remember { mutableStateOf(initialLog?.notes.orEmpty()) }

    val effectiveActivity = if (activityChoice == "+ Custom") customActivity.trim() else activityChoice
    val advanceVal = advanceText.toDoubleOrNull() ?: 0.0
    val isValid = effectiveActivity.isNotBlank() && advanceVal >= 0.0

    FarmCardFormDialog(
        title = if (isEditing) "Edit Daily Work" else "Log Daily Work",
        subtitle = "${worker.name} • ${formatInr(worker.rate)}/day",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = if (isEditing) "Update Entry" else "Save Work",
        confirmEnabled = isValid,
        confirmColor = ForestPrimary,
        onConfirm = {
            if (isValid) {
                onSave(
                    toIsoDateYyyyMmDd(date),
                    attendance,
                    advanceVal.coerceAtLeast(0.0),
                    selectedFarmId,
                    effectiveActivity,
                    notes.trim()
                )
            }
        },
        secondaryActionText = if (onDelete != null) "Delete This Entry" else null,
        onSecondaryAction = onDelete
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniCalendarDateField(
                value = date,
                onDateSelected = { selected ->
                    date = toIsoDateYyyyMmDd(selected)
                },
                label = "Date Worked"
            )

            Text(
                text = "Work Day Type",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MutedInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(1.0, "Full Day", PresentGreen to PresentTint),
                    Triple(0.5, "Half Day", HalfAmber to HalfTint)
                ).forEach { (value, label, colors) ->
                    val selected = attendance == value
                    val estWage = worker.rate * value
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { attendance = value },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.first else SubtleSurface,
                        border = BorderStroke(1.dp, if (selected) colors.first else CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else SlateInk
                            )
                            Text(
                                text = formatInr(estWage),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White.copy(alpha = 0.9f) else MutedInk
                            )
                        }
                    }
                }
            }

            Text(
                text = "Farm Land",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MutedInk
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedFarmId == null,
                        onClick = { selectedFarmId = null },
                        label = { Text("Daily Book") }
                    )
                }
                items(farms, key = { it.id }) { farm ->
                    FilterChip(
                        selected = selectedFarmId == farm.id,
                        onClick = { selectedFarmId = farm.id },
                        label = { Text(normalizePlotName(farm.name)) }
                    )
                }
            }
            if (farms.isEmpty()) {
                Text(
                    text = "Tip: Add farm plots in the Farms tab to link daily wage work to a plot.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk
                )
            }

            Text(
                text = "Activity",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MutedInk
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DAILY_WAGE_ACTIVITIES) { act ->
                    FilterChip(
                        selected = activityChoice == act,
                        onClick = { activityChoice = act },
                        label = {
                            Text(act, fontWeight = if (act == "+ Custom") FontWeight.Bold else FontWeight.Normal)
                        }
                    )
                }
            }
            if (activityChoice == "+ Custom") {
                OutlinedTextField(
                    value = customActivity,
                    onValueChange = { customActivity = it },
                    label = { Text("Custom Activity Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = advanceText,
                onValueChange = { advanceText = it },
                label = { Text("Advance Paid (₹, optional)") },
                placeholder = { Text("0 if no advance") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(100, 200, 500, 1000).forEach { quick ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val curr = advanceText.toIntOrNull() ?: 0
                                advanceText = (curr + quick).toString()
                            },
                        color = AmberTint,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "+₹$quick",
                            modifier = Modifier.padding(vertical = 6.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = TemporaryOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (advanceVal > 0.0) {
                Text(
                    text = "Advance of ${formatInr(advanceVal)} will be synced to ${selectedFarmId?.let { id -> farms.find { it.id == id }?.name?.let { normalizePlotName(it) } } ?: "Daily Book"}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestPrimary
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

private fun formatDaysCount(days: Double): String {
    return if (days % 1.0 == 0.0) days.toInt().toString() else String.format(Locale.US, "%.1f", days)
}

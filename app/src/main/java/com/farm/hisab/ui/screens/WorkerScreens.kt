package com.farm.hisab.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.DailyLog
import com.farm.hisab.FarmViewModel
import com.farm.hisab.ReportExporter
import com.farm.hisab.Worker
import com.farm.hisab.WorkerReportType
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerRegisterScreen(
    worker: Worker,
    viewModel: FarmViewModel,
    onBack: () -> Unit,
    onOpenReport: () -> Unit
) {
    BackHandler { onBack() }

    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val monthlyLogs by viewModel.monthlyLogs.collectAsState()
    val summary by viewModel.selectedWorkerSummary.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val context = LocalContext.current

    var showMonthPicker by remember { mutableStateOf(false) }
    var advanceDialogTarget by remember { mutableStateOf<Pair<String, DailyLog?>?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditWorkerDialog by remember { mutableStateOf(false) }
    var showDeleteWorkerDialog by remember { mutableStateOf(false) }

    val monthFormatter = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()) }

    val daysInMonthList = remember(selectedMonth, monthlyLogs, worker.joiningDate, worker.type) {
        try {
            val date = monthFormatter.parse(selectedMonth) ?: Date()
            val cal = Calendar.getInstance().apply { time = date }
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val dayFormatter = SimpleDateFormat("dd EEE", Locale.getDefault())
            val dateStrFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val isPermanent = worker.type == "PERMANENT" || worker.type == "REGULAR" || worker.type == "DRIVER"
            val joiningIso = worker.joiningDate.trim().takeIf { it.length >= 10 }

            (1..maxDay).mapNotNull { day ->
                cal.set(Calendar.DAY_OF_MONTH, day)
                val fullDateStr = dateStrFormatter.format(cal.time)
                if (isPermanent && joiningIso != null && fullDateStr < joiningIso) {
                    return@mapNotNull null
                }
                val dayLabel = dayFormatter.format(cal.time)
                val existingLog = monthlyLogs.find { it.workerId == worker.id && it.date == fullDateStr }
                Triple(fullDateStr, dayLabel, existingLog)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun shareToWorkerWhatsApp() {
        val text = "Hi ${worker.name},\nYour Farm Hisab for ${formatYearMonthLabel(selectedMonth)}:\nDays Worked: ${summary?.totalAttendanceDays ?: 0.0}\nGross Salary: ₹${summary?.grossSalary?.toInt() ?: 0}\nAdvance Paid: ₹${summary?.totalAdvancePaid?.toInt() ?: 0}\nNet Balance Due: ₹${summary?.netPayable?.toInt() ?: 0}"
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=91${worker.phone}&text=${Uri.encode(text)}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Hisab"))
        }
    }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(formatYearMonthLabel(selectedMonth), style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showMonthPicker = true }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Month", tint = ForestPrimary)
                    }
                    IconButton(onClick = onOpenReport) {
                        Icon(Icons.Default.Assessment, contentDescription = "Worker Report", tint = ForestPrimary)
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = SlateInk)
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (worker.phone.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Call Worker") },
                                    leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = ForestPrimary) },
                                    onClick = {
                                        showOverflowMenu = false
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}")))
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Edit Worker") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = SlateInk) },
                                onClick = {
                                    showOverflowMenu = false
                                    showEditWorkerDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Remove Worker", color = AbsentRed) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AbsentRed) },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteWorkerDialog = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
            )
        },
        bottomBar = {
            Surface(color = CardSurface, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenReport,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Full Report", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { shareToWorkerWhatsApp() },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = ForestPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Net Balance", style = MaterialTheme.typography.labelMedium, color = ForestTint)
                            Text("₹${summary?.netPayable?.toInt() ?: 0}", color = AmberTint, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("Earned ₹${summary?.grossSalary?.toInt() ?: 0} • Adv ₹${summary?.totalAdvancePaid?.toInt() ?: 0}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            if (worker.joiningDate.isNotBlank()) {
                                Text(
                                    "Joined ${formatDateDdMmYyyy(worker.joiningDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ForestTint.copy(alpha = 0.9f)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${summary?.totalAttendanceDays ?: 0.0} days", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            val fullAbs = summary?.absentDaysCount ?: 0
                            val halfAbs = summary?.halfDaysCount ?: 0
                            Text("P:${summary?.fullDaysCount ?: 0} • Abs:${fullAbs}F/${halfAbs}H", style = MaterialTheme.typography.labelSmall, color = ForestTint)
                        }
                    }
                }
            }

            items(daysInMonthList, key = { it.first }) { (fullDate, dayLabel, log) ->
                val farmName = log?.farmId?.let { id -> farms.find { it.id == id }?.name?.let { normalizePlotName(it) } }
                val metaText = remember(log, farmName) {
                    listOfNotNull(
                        log?.activityType?.takeIf { it.isNotBlank() },
                        farmName
                    ).joinToString(" • ")
                }
                LedgerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateInk,
                                modifier = Modifier.width(56.dp)
                            )

                            AttendanceSegmentedRow(
                                attendance = log?.attendance,
                                onSelect = { newAtt ->
                                    viewModel.saveLog(
                                        date = fullDate,
                                        workerId = worker.id,
                                        attendance = newAtt,
                                        advancePaid = log?.advancePaid ?: 0.0,
                                        notes = log?.notes ?: ""
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )

                            val adv = log?.advancePaid ?: 0.0
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { advanceDialogTarget = fullDate to log },
                                color = if (adv > 0) AmberTint else SubtleSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = if (adv > 0) TemporaryOrange else MutedInk, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = if (adv > 0) "${adv.toInt()}" else "Adv",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (adv > 0) TemporaryOrange else MutedInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (metaText.isNotBlank()) {
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestPrimary,
                                fontWeight = FontWeight.Medium
                            )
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

    advanceDialogTarget?.let { (dateStr, log) ->
        AdvanceEntryDialog(
            workerName = worker.name,
            dateLabel = dateStr,
            initialAdvance = log?.advancePaid ?: 0.0,
            initialNotes = log?.notes ?: "",
            onDismiss = { advanceDialogTarget = null },
            onSave = { amt, notes ->
                viewModel.saveLog(
                    date = dateStr,
                    workerId = worker.id,
                    attendance = log?.attendance ?: 0.0,
                    advancePaid = amt,
                    notes = notes
                )
                advanceDialogTarget = null
            }
        )
    }

    if (showEditWorkerDialog) {
        EditWorkerDialog(
            worker = worker,
            onDismiss = { showEditWorkerDialog = false },
            onSave = { updated ->
                viewModel.updateWorker(updated)
                showEditWorkerDialog = false
            }
        )
    }

    if (showDeleteWorkerDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteWorkerDialog = false },
            containerColor = CardSurface,
            title = { Text("Remove Worker?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${worker.name} from active workers?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorker(worker)
                        showDeleteWorkerDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteWorkerDialog = false }) {
                    Text("Cancel", color = MutedInk)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerReportScreen(
    worker: Worker,
    viewModel: FarmViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val reportMonths by viewModel.reportMonths.collectAsState()
    val reportLogs by viewModel.reportLogs.collectAsState()
    val context = LocalContext.current

    var reportType by remember { mutableStateOf(WorkerReportType.BRIEF) }

    val reportData = remember(worker, reportMonths, reportType, reportLogs) {
        if (reportMonths.isNotEmpty()) {
            ReportExporter.buildReportData(
                worker = worker,
                selectedMonths = reportMonths,
                reportType = reportType,
                allReportLogs = reportLogs
            )
        } else null
    }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("${worker.name} • Report", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        if (worker.phone.isNotBlank()) {
                            Text(worker.phone, style = MaterialTheme.typography.labelMedium, color = MutedInk)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
            )
        },
        bottomBar = {
            if (reportData != null) {
                Surface(color = CardSurface, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { com.farm.hisab.ReportExporter.sharePdf(context, reportData) },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Share PDF", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { com.farm.hisab.ReportExporter.shareExcelCsv(context, reportData) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Share Excel", color = ForestPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = { com.farm.hisab.ReportExporter.downloadPdf(context, reportData) },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Download PDF", tint = ForestPrimary)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SubtleSurface)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        com.farm.hisab.WorkerReportType.entries.forEach { type ->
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
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ForestPrimary else MutedInk
                                )
                            }
                        }
                    }
                }
            }

            if (reportData != null) {
                item { WorkerReportSummaryCard(data = reportData) }
                if (reportData.reportType == com.farm.hisab.WorkerReportType.DETAILED) {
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
            }
        }
    }
}

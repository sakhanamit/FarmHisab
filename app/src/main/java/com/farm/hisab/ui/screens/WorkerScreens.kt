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
import androidx.compose.material.icons.filled.CurrencyRupee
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
import com.farm.hisab.Worker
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
    val context = LocalContext.current

    var showMonthPicker by remember { mutableStateOf(false) }
    var advanceDialogTarget by remember { mutableStateOf<Pair<String, DailyLog?>?>(null) }

    val monthFormatter = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()) }

    val daysInMonthList = remember(selectedMonth, monthlyLogs) {
        try {
            val date = monthFormatter.parse(selectedMonth) ?: Date()
            val cal = Calendar.getInstance().apply { time = date }
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val dayFormatter = SimpleDateFormat("dd EEE", Locale.getDefault())
            val dateStrFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

            (1..maxDay).map { day ->
                cal.set(Calendar.DAY_OF_MONTH, day)
                val fullDateStr = dateStrFormatter.format(cal.time)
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
                        Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                            Text("₹${summary?.netPayable?.toInt() ?: 0}", color = AmberTint, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                            Text("Earned ₹${summary?.grossSalary?.toInt() ?: 0} • Adv ₹${summary?.totalAdvancePaid?.toInt() ?: 0}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${summary?.totalAttendanceDays ?: 0.0} days", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("P:${summary?.fullDaysCount ?: 0} ½:${summary?.halfDaysCount ?: 0} A:${summary?.absentDaysCount ?: 0}", style = MaterialTheme.typography.labelSmall, color = ForestTint)
                        }
                    }
                }
            }

            items(daysInMonthList, key = { it.first }) { (fullDate, dayLabel, log) ->
                LedgerCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    attendance = log?.attendance ?: 1.0,
                    advancePaid = amt,
                    notes = notes
                )
                advanceDialogTarget = null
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
    val summary by viewModel.selectedWorkerReportSummary.collectAsState()
    val context = LocalContext.current

    fun shareWorkerReport() {
        val monthsStr = if (reportMonths.isEmpty()) "No months" else reportMonths.joinToString(", ") { formatYearMonthLabel(it) }
        val text = "Worker Report: ${worker.name}\nMonths: $monthsStr\nPresent: ${summary?.fullDaysCount ?: 0} | Half: ${summary?.halfDaysCount ?: 0} | Absent: ${summary?.absentDaysCount ?: 0}\nTotal Days: ${summary?.totalAttendanceDays ?: 0.0}\nTotal Earnings: ₹${summary?.grossSalary?.toInt() ?: 0}\nTotal Advance: ₹${summary?.totalAdvancePaid?.toInt() ?: 0}\nNet Balance Due: ₹${summary?.netPayable?.toInt() ?: 0}"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Worker Report"))
    }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("${worker.name} • Report", fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
            Surface(color = CardSurface, shadowElevation = 4.dp) {
                Button(
                    onClick = { shareWorkerReport() },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Report", fontWeight = FontWeight.Bold)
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Attendance Summary", style = MaterialTheme.typography.titleMedium, color = SlateInk)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = PresentTint) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Full (P)", style = MaterialTheme.typography.labelMedium, color = PresentGreen)
                                    Text("${summary?.fullDaysCount ?: 0}", style = MaterialTheme.typography.titleLarge, color = PresentGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = HalfTint) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Half (½)", style = MaterialTheme.typography.labelMedium, color = HalfAmber)
                                    Text("${summary?.halfDaysCount ?: 0}", style = MaterialTheme.typography.titleLarge, color = HalfAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Absent (A)", style = MaterialTheme.typography.labelMedium, color = AbsentRed)
                                    Text("${summary?.absentDaysCount ?: 0}", style = MaterialTheme.typography.titleLarge, color = AbsentRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = CardBorder)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Earnings", color = MutedInk)
                            Text("₹${String.format(Locale.getDefault(), "%.2f", summary?.grossSalary ?: 0.0)}", fontWeight = FontWeight.Bold, color = SlateInk)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Advance Paid", color = MutedInk)
                            Text("₹${String.format(Locale.getDefault(), "%.2f", summary?.totalAdvancePaid ?: 0.0)}", fontWeight = FontWeight.Bold, color = AbsentRed)
                        }
                        HorizontalDivider(color = CardBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Balance Due", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                            Text(
                                text = "₹${String.format(Locale.getDefault(), "%.2f", summary?.netPayable ?: 0.0)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if ((summary?.netPayable ?: 0.0) >= 0) ForestPrimary else AbsentRed
                            )
                        }
                    }
                }
            }
        }
    }
}

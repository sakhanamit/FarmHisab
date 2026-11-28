package com.farm.hisab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class WorkerMonthlySummary(
    val worker: Worker,
    val totalAttendanceDays: Double = 0.0,
    val fullDaysCount: Int = 0,
    val halfDaysCount: Int = 0,
    val absentDaysCount: Int = 0,
    val totalOvertimeHours: Double = 0.0,
    val totalAdvancePaid: Double = 0.0,
    val grossSalary: Double = 0.0,
    val netPayable: Double = 0.0
)

data class OverallMonthStats(
    val totalGrossPayable: Double = 0.0,
    val totalAdvanceGiven: Double = 0.0,
    val totalNetPayable: Double = 0.0,
    val totalDaysWorked: Double = 0.0,
    val totalFullDays: Int = 0,
    val totalHalfDays: Int = 0,
    val totalAbsences: Int = 0
)

data class TodaySummaryStats(
    val presentCount: Int = 0,
    val totalWorkers: Int = 0,
    val totalAdvanceGivenToday: Double = 0.0
)

class FarmViewModel(application: Application) : AndroidViewModel(application) {
    private val dao: FarmDao = FarmDatabase.getDatabase(application).farmDao()

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val monthFormatter = SimpleDateFormat("yyyy-MM", Locale.getDefault())

    val todayDateString: String = dateFormatter.format(Date())
    val currentMonthString: String = monthFormatter.format(Date())

    val selectedDate = MutableStateFlow(todayDateString)
    val selectedMonth = MutableStateFlow(currentMonthString)
    val reportMonths = MutableStateFlow(listOf(currentMonthString))
    val selectedWorkerId = MutableStateFlow<Int?>(null)
    val currentTab = MutableStateFlow(0) // 0 = Today, 1 = Hisab, 2 = Crew, 3 = Reports

    val workers: StateFlow<List<Worker>> = dao.getAllActiveWorkers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedWorker: StateFlow<Worker?> = combine(workers, selectedWorkerId) { list, id ->
        if (id != null) list.find { it.id == id } else list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyLogsForSelectedDate: StateFlow<List<DailyLog>> = selectedDate
        .flatMapLatest { date -> dao.getLogsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthlyLogs: StateFlow<List<DailyLog>> = selectedMonth
        .flatMapLatest { month -> dao.getLogsForMonth(month) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlySummaries: StateFlow<List<WorkerMonthlySummary>> = combine(
        workers,
        monthlyLogs
    ) { workerList, logs ->
        buildSummaries(workerList, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedWorkerSummary: StateFlow<WorkerMonthlySummary?> = combine(
        selectedWorker,
        monthlySummaries
    ) { worker, summaries ->
        if (worker != null) summaries.find { it.worker.id == worker.id } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayStats: StateFlow<TodaySummaryStats> = combine(
        workers,
        dailyLogsForSelectedDate
    ) { workerList, logs ->
        val present = logs.count { it.attendance > 0.0 }
        val totalAdvance = logs.sumOf { it.advancePaid }
        TodaySummaryStats(
            presentCount = present,
            totalWorkers = workerList.size,
            totalAdvanceGivenToday = totalAdvance
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodaySummaryStats())

    val overallMonthStats: StateFlow<OverallMonthStats> = monthlySummaries.map { summaries ->
        calculateOverallStats(summaries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallMonthStats())

    @OptIn(ExperimentalCoroutinesApi::class)
    val reportLogs: StateFlow<List<DailyLog>> = reportMonths
        .flatMapLatest { months ->
            if (months.isEmpty()) flowOf(emptyList())
            else dao.getLogsForMonths(months)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportSummaries: StateFlow<List<WorkerMonthlySummary>> = combine(
        workers,
        reportLogs
    ) { workerList, logs ->
        buildSummaries(workerList, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportOverallStats: StateFlow<OverallMonthStats> = reportSummaries.map { summaries ->
        calculateOverallStats(summaries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallMonthStats())

    val selectedWorkerReportSummary: StateFlow<WorkerMonthlySummary?> = combine(
        selectedWorker,
        reportSummaries
    ) { worker, summaries ->
        if (worker != null) summaries.find { it.worker.id == worker.id } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun buildSummaries(workerList: List<Worker>, logs: List<DailyLog>): List<WorkerMonthlySummary> {
        return workerList.map { worker ->
            val workerLogs = logs.filter { it.workerId == worker.id }
            val fullDays = workerLogs.count { it.attendance == 1.0 }
            val halfDays = workerLogs.count { it.attendance == 0.5 }
            val absentDays = workerLogs.count { it.attendance == 0.0 }
            val totalAttendance = workerLogs.sumOf { it.attendance }
            val totalAdvance = workerLogs.sumOf { it.advancePaid }
            val totalOT = workerLogs.sumOf { it.overtimeHours }

            val gross = if (worker.type == "PERMANENT" || worker.type == "REGULAR") {
                (worker.rate / 30.0) * totalAttendance
            } else {
                worker.rate * totalAttendance
            }
            WorkerMonthlySummary(
                worker = worker,
                totalAttendanceDays = totalAttendance,
                fullDaysCount = fullDays,
                halfDaysCount = halfDays,
                absentDaysCount = absentDays,
                totalOvertimeHours = totalOT,
                totalAdvancePaid = totalAdvance,
                grossSalary = gross,
                netPayable = gross - totalAdvance
            )
        }
    }

    private fun calculateOverallStats(summaries: List<WorkerMonthlySummary>): OverallMonthStats {
        var gross = 0.0
        var advance = 0.0
        var net = 0.0
        var days = 0.0
        var full = 0
        var half = 0
        var absent = 0
        summaries.forEach { s ->
            gross += s.grossSalary
            advance += s.totalAdvancePaid
            net += s.netPayable
            days += s.totalAttendanceDays
            full += s.fullDaysCount
            half += s.halfDaysCount
            absent += s.absentDaysCount
        }
        return OverallMonthStats(
            totalGrossPayable = gross,
            totalAdvanceGiven = advance,
            totalNetPayable = net,
            totalDaysWorked = days,
            totalFullDays = full,
            totalHalfDays = half,
            totalAbsences = absent
        )
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            dao.getAllWorkers().firstOrNull()?.let { list ->
                if (list.isEmpty()) {
                    dao.saveWorker(Worker(name = "Chander Mohan", phone = "9105730272", type = "PERMANENT", rate = 12000.0))
                    dao.saveWorker(Worker(name = "Massi", phone = "9876543210", type = "TEMPORARY", rate = 450.0))
                    dao.saveWorker(Worker(name = "Ramesh Kumar", phone = "9876543211", type = "PERMANENT", rate = 10000.0))
                    dao.saveWorker(Worker(name = "Suresh Patel", phone = "9876543212", type = "TEMPORARY", rate = 400.0))
                }
            }
        }
    }

    fun saveLog(date: String, workerId: Int, attendance: Double, advancePaid: Double, notes: String = "", otHours: Double = 0.0) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.saveLog(DailyLog(date = date, workerId = workerId, attendance = attendance, advancePaid = advancePaid, overtimeHours = otHours, notes = notes))
        }
    }

    fun toggleAttendance(date: String, workerId: Int, currentAttendance: Double) {
        val nextAttendance = when (currentAttendance) {
            1.0 -> 0.5
            0.5 -> 0.0
            else -> 1.0
        }
        val existingLog = monthlyLogs.value.find { it.date == date && it.workerId == workerId }
        val currentAdvance = existingLog?.advancePaid ?: 0.0
        val currentNotes = existingLog?.notes ?: ""
        saveLog(date, workerId, nextAttendance, currentAdvance, currentNotes)
    }

    fun saveWorker(worker: Worker) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.saveWorker(worker)
        }
    }

    fun updateWorker(worker: Worker) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateWorker(worker)
        }
    }

    fun deleteWorker(worker: Worker) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateWorker(worker.copy(isActive = false))
        }
    }

    fun setSelectedDate(date: String) {
        selectedDate.value = date
        if (date.length >= 7) {
            selectedMonth.value = date.substring(0, 7)
        }
    }

    fun setSelectedMonth(yearMonth: String) {
        selectedMonth.value = yearMonth
    }

    fun toggleReportMonth(yearMonth: String) {
        val current = reportMonths.value.toMutableList()
        if (current.contains(yearMonth)) {
            current.remove(yearMonth)
        } else {
            current.add(yearMonth)
        }
        reportMonths.value = current.sorted()
    }

    fun setReportMonths(months: List<String>) {
        reportMonths.value = months.distinct().sorted()
    }

    fun selectWorker(workerId: Int) {
        selectedWorkerId.value = workerId
    }

    fun setCurrentTab(tab: Int) {
        currentTab.value = tab
    }
}

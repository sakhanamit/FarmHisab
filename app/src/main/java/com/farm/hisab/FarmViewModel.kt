package com.farm.hisab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.*

fun isDailyWageWorker(worker: Worker): Boolean =
    worker.type.equals("TEMPORARY", ignoreCase = true) || worker.type.equals("DAILY", ignoreCase = true)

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

data class CropProfitSummary(
    val crop: CropSeason,
    val income: Double,
    val expense: Double,
    val profit: Double
)

data class PartyLedgerSummary(
    val party: Party,
    val totalIncome: Double,
    val totalExpense: Double,
    val pendingReceivable: Double,
    val pendingPayable: Double
)

data class ContractSummary(
    val contract: Contract,
    val deliveredQty: Double,
    val totalAmount: Double,
    val receivedAmount: Double,
    val dueAmount: Double,
    val deliveries: List<ContractDelivery>
)

class FarmViewModel(application: Application) : AndroidViewModel(application) {
    private val db: FarmDatabase = FarmDatabase.getDatabase(application)
    private val dao: FarmDao = db.farmDao()

    val todayDateString: String
        get() = LocalDate.now().toString()
    val currentMonthString: String
        get() = YearMonth.now().toString()

    val selectedDate = MutableStateFlow(todayDateString)
    val selectedMonth = MutableStateFlow(currentMonthString)
    val reportMonths = MutableStateFlow(listOf(currentMonthString))
    val selectedWorkerId = MutableStateFlow<Int?>(null)
    val selectedFarmFilterId = MutableStateFlow<Int?>(null) // null = All Farms
    val currentTab = MutableStateFlow(0)

    // --- Group Attendance / Gang Leader Entries (Dec 2026 spec) ---
    val groupLabourEntries: StateFlow<List<GroupLabourEntry>> = dao.getAllGroupLabourEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Labour Flows ---
    val workers: StateFlow<List<Worker>> = dao.getAllActiveWorkers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkers: StateFlow<List<Worker>> = dao.getAllWorkers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailyLogs: StateFlow<List<DailyLog>> = dao.getAllLogs()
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

    // --- Farm Hisab, Crops, Activities, Khata, Contracts Flows ---
    val farms: StateFlow<List<FarmPlot>> = dao.getAllFarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cropSeasons: StateFlow<List<CropSeason>> = dao.getAllCropSeasons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCropSeasons: StateFlow<List<CropSeason>> = cropSeasons.map { list ->
        list.filter { !it.isArchived }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<ExpenseCategory>> = dao.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val parties: StateFlow<List<Party>> = dao.getAllParties()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<FarmTransaction>> = dao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Unfiltered active transactions (excludes archived crops, independent of Entries farm filter)
    val unfilteredActiveTransactions: StateFlow<List<FarmTransaction>> = combine(
        allTransactions,
        cropSeasons
    ) { txs, crops ->
        val archivedCropIds = crops.filter { it.isArchived }.map { it.id }.toSet()
        txs.filter { tx -> tx.cropSeasonId == null || !archivedCropIds.contains(tx.cropSeasonId) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active transactions exclude archived crops and optionally filter by selected farm
    val activeTransactions: StateFlow<List<FarmTransaction>> = combine(
        unfilteredActiveTransactions,
        selectedFarmFilterId
    ) { txs, farmFilter ->
        if (farmFilter == null) txs else txs.filter { it.farmId == farmFilter }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activities: StateFlow<List<FarmActivity>> = dao.getAllActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contracts: StateFlow<List<Contract>> = dao.getAllContracts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contractDeliveries: StateFlow<List<ContractDelivery>> = dao.getAllContractDeliveries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contractSummaries: StateFlow<List<ContractSummary>> = combine(
        contracts,
        contractDeliveries
    ) { contractList, deliveries ->
        contractList.map { c ->
            val dList = deliveries.filter { it.contractId == c.id }
            val qty = dList.sumOf { it.quantity }
            val amt = dList.sumOf { it.amount }
            val rec = dList.sumOf { it.receivedAmount }
            ContractSummary(
                contract = c,
                deliveredQty = qty,
                totalAmount = amt,
                receivedAmount = rec,
                dueAmount = amt - rec,
                deliveries = dList
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cropProfitSummaries: StateFlow<List<CropProfitSummary>> = combine(
        activeCropSeasons,
        allTransactions,
        activities
    ) { crops, txs, acts ->
        crops.map { crop ->
            val cropTxs = txs.filter { it.cropSeasonId == crop.id }
            val inc = cropTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
            val exp = cropTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } +
                acts.filter { it.cropSeasonId == crop.id }.sumOf { it.cost }
            CropProfitSummary(crop = crop, income = inc, expense = exp, profit = inc - exp)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val partyLedgerSummaries: StateFlow<List<PartyLedgerSummary>> = combine(
        parties,
        allTransactions
    ) { partyList, txs ->
        partyList.map { party ->
            val pTxs = txs.filter { it.partyId == party.id }
            val inc = pTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
            val exp = pTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
            val recDue = pTxs.filter { it.type == "INCOME" }.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0.0) }
            val payDue = pTxs.filter { it.type == "EXPENSE" }.sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0.0) }
            PartyLedgerSummary(
                party = party,
                totalIncome = inc,
                totalExpense = exp,
                pendingReceivable = recDue,
                pendingPayable = payDue
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Daily Book starts clean without preloaded overhead categories
    }

    private fun buildSummaries(workerList: List<Worker>, logs: List<DailyLog>): List<WorkerMonthlySummary> {
        return workerList.map { worker ->
            val isPermanent = worker.type == "PERMANENT" || worker.type == "REGULAR" || worker.type == "DRIVER"
            val joiningIso = worker.joiningDate.trim().takeIf { it.length >= 10 }
            val workerLogs = logs.filter { log ->
                log.workerId == worker.id && (
                    !isPermanent || joiningIso == null || log.date >= joiningIso
                )
            }
            val fullDays = workerLogs.count { it.attendance == 1.0 }
            val halfDays = workerLogs.count { it.attendance == 0.5 }
            val absentDays = workerLogs.count { it.attendance == 0.0 }
            val totalAttendance = workerLogs.sumOf { it.attendance }
            val totalAdvance = workerLogs.sumOf { it.advancePaid }
            val totalOT = workerLogs.sumOf { it.overtimeHours }
            val gross = if (isPermanent) {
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
        return OverallMonthStats(gross, advance, net, days, full, half, absent)
    }

    // --- Labour Actions ---
    fun saveLog(date: String, workerId: Int, attendance: Double, advancePaid: Double, notes: String = "", otHours: Double = 0.0) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getLogForDateAndWorker(date, workerId)
            dao.saveLog(
                DailyLog(
                    date = date,
                    workerId = workerId,
                    attendance = attendance,
                    advancePaid = advancePaid,
                    overtimeHours = otHours,
                    notes = notes,
                    farmId = existing?.farmId,
                    activityType = existing?.activityType.orEmpty(),
                    linkedTxId = existing?.linkedTxId
                )
            )
        }
    }

    /**
     * Records or updates an advance for a permanent/staff worker without linking to any farm plot.
     * Maintains at most one synced Daily Book expense transaction per (date, worker).
     */
    fun saveStaffAdvance(
        date: String,
        worker: Worker,
        attendance: Double,
        advancePaid: Double,
        notes: String = "",
        otHours: Double = 0.0
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanAdvance = advancePaid.coerceAtLeast(0.0)
            val cleanNotes = notes.trim()
            db.runInTransaction {
                val existing = dao.getLogForDateAndWorker(date, worker.id)
                val linkedTxId = if (cleanAdvance > 0.0) {
                    val txNotes = buildString {
                        append("Wage Advance: ${worker.name}")
                        if (cleanNotes.isNotBlank()) append(" — $cleanNotes")
                    }
                    dao.saveTransaction(
                        FarmTransaction(
                            id = existing?.linkedTxId?.toInt() ?: 0,
                            date = date,
                            type = "EXPENSE",
                            category = "Labour Advance",
                            farmId = null,
                            cropSeasonId = null,
                            partyId = null,
                            totalAmount = cleanAdvance,
                            paidAmount = cleanAdvance,
                            paymentStatus = "PAID",
                            notes = txNotes
                        )
                    )
                } else {
                    existing?.linkedTxId?.let { dao.deleteTransactionById(it.toInt()) }
                    null
                }
                dao.saveLog(
                    DailyLog(
                        date = date,
                        workerId = worker.id,
                        attendance = attendance,
                        advancePaid = cleanAdvance,
                        overtimeHours = otHours,
                        notes = cleanNotes,
                        farmId = null,
                        activityType = "",
                        linkedTxId = linkedTxId
                    )
                )
            }
        }
    }

    /**
     * Creates or updates a daily-wage work entry (date, Full/Half day, advance, farm plot, activity).
     * Handles date moves cleanly and syncs advance expenses to the ledger without duplication.
     */
    fun saveDailyWageLog(
        oldDate: String?,
        date: String,
        worker: Worker,
        attendance: Double,
        advancePaid: Double,
        farmId: Int?,
        activityType: String,
        notes: String = "",
        existingLinkedTxId: Long? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val normalizedDate = date.trim()
            if (normalizedDate.isBlank()) return@launch
            val cleanAdvance = advancePaid.coerceAtLeast(0.0)
            val cleanActivity = activityType.trim()
            val cleanNotes = notes.trim()
            val normalizedAttendance = if (attendance >= 0.75) 1.0 else if (attendance > 0.0) 0.5 else 0.0

            db.runInTransaction {
                // If editing an entry and its date changed, remove the previous row (and note its txId).
                var txIdToReuse = existingLinkedTxId
                if (!oldDate.isNullOrBlank() && oldDate != normalizedDate) {
                    val oldRow = dao.getLogForDateAndWorker(oldDate, worker.id)
                    if (txIdToReuse == null) txIdToReuse = oldRow?.linkedTxId
                    dao.deleteLog(oldDate, worker.id)
                }

                // Also avoid leaking a linked tx if another entry already existed on the target date.
                val targetRow = dao.getLogForDateAndWorker(normalizedDate, worker.id)
                if (targetRow?.linkedTxId != null && targetRow.linkedTxId != txIdToReuse) {
                    dao.deleteTransactionById(targetRow.linkedTxId.toInt())
                } else if (txIdToReuse == null) {
                    txIdToReuse = targetRow?.linkedTxId
                }

                val dayLabel = when (normalizedAttendance) {
                    1.0 -> "Full Day"
                    0.5 -> "Half Day"
                    else -> "Absent"
                }
                val linkedTxId = if (cleanAdvance > 0.0) {
                    val category = if (cleanActivity.isNotBlank()) "$cleanActivity • Labour Advance" else "Labour Advance"
                    val txNotes = buildString {
                        append("Daily: ${worker.name} • $dayLabel")
                        if (cleanActivity.isNotBlank()) append(" • $cleanActivity")
                        if (cleanNotes.isNotBlank()) append(" — $cleanNotes")
                    }
                    dao.saveTransaction(
                        FarmTransaction(
                            id = txIdToReuse?.toInt() ?: 0,
                            date = normalizedDate,
                            type = "EXPENSE",
                            category = category,
                            farmId = farmId,
                            cropSeasonId = null,
                            partyId = null,
                            totalAmount = cleanAdvance,
                            paidAmount = cleanAdvance,
                            paymentStatus = "PAID",
                            notes = txNotes
                        )
                    )
                } else {
                    txIdToReuse?.let { dao.deleteTransactionById(it.toInt()) }
                    null
                }

                dao.saveLog(
                    DailyLog(
                        date = normalizedDate,
                        workerId = worker.id,
                        attendance = normalizedAttendance,
                        advancePaid = cleanAdvance,
                        overtimeHours = targetRow?.overtimeHours ?: 0.0,
                        notes = cleanNotes,
                        farmId = farmId,
                        activityType = cleanActivity,
                        linkedTxId = linkedTxId
                    )
                )
            }
        }
    }

    fun deleteDailyLog(log: DailyLog) {
        viewModelScope.launch(Dispatchers.IO) {
            db.runInTransaction {
                log.linkedTxId?.let { txId ->
                    dao.deleteTransactionById(txId.toInt())
                }
                dao.deleteLog(log.date, log.workerId)
            }
        }
    }

    fun saveWorker(worker: Worker) = viewModelScope.launch(Dispatchers.IO) {
        if (worker.name.isBlank()) return@launch
        dao.saveWorker(worker.copy(name = worker.name.trim()))
    }
    fun updateWorker(worker: Worker) = viewModelScope.launch(Dispatchers.IO) { dao.updateWorker(worker) }
    fun deleteWorker(worker: Worker) = viewModelScope.launch(Dispatchers.IO) { dao.updateWorker(worker.copy(isActive = false)) }

    fun setSelectedDate(date: String) {
        selectedDate.value = date
        if (date.length >= 7) selectedMonth.value = date.substring(0, 7)
    }

    fun setSelectedMonth(yearMonth: String) { selectedMonth.value = yearMonth }

    fun toggleReportMonth(yearMonth: String) {
        val current = reportMonths.value.toMutableList()
        if (current.contains(yearMonth)) current.remove(yearMonth) else current.add(yearMonth)
        reportMonths.value = current.sorted()
    }

    fun setReportMonths(months: List<String>) { reportMonths.value = months.distinct().sorted() }
    fun selectWorker(workerId: Int) { selectedWorkerId.value = workerId }
    fun setCurrentTab(tab: Int) { currentTab.value = tab }
    fun setFarmFilter(farmId: Int?) { selectedFarmFilterId.value = farmId }

    // --- Farm Hisab, Crops, Activities, Khata, Contracts Actions ---
    fun saveFarm(farm: FarmPlot) = viewModelScope.launch(Dispatchers.IO) {
        if (farm.name.isBlank()) return@launch
        dao.saveFarm(farm.copy(name = farm.name.trim()))
    }
    fun deleteFarm(farm: FarmPlot) = viewModelScope.launch(Dispatchers.IO) { dao.deleteFarm(farm) }

    fun saveCropSeason(crop: CropSeason) = viewModelScope.launch(Dispatchers.IO) {
        if (crop.cropName.isBlank()) return@launch
        dao.saveCropSeason(crop.copy(cropName = crop.cropName.trim(), seasonName = crop.seasonName.trim()))
    }
    fun updateCropSeason(crop: CropSeason) = viewModelScope.launch(Dispatchers.IO) {
        if (crop.cropName.isBlank()) return@launch
        dao.updateCropSeason(crop.copy(cropName = crop.cropName.trim(), seasonName = crop.seasonName.trim()))
    }
    fun toggleArchiveCrop(crop: CropSeason) = viewModelScope.launch(Dispatchers.IO) {
        dao.updateCropSeason(crop.copy(isArchived = !crop.isArchived))
    }
    fun deleteCropSeason(crop: CropSeason) = viewModelScope.launch(Dispatchers.IO) {
        dao.deleteCropSeason(crop)
    }

    fun addCustomCategory(name: String) = viewModelScope.launch(Dispatchers.IO) {
        if (name.isNotBlank()) dao.saveCategory(ExpenseCategory(name = name.trim(), isCustom = true))
    }

    fun saveParty(party: Party) = viewModelScope.launch(Dispatchers.IO) {
        if (party.name.isBlank()) return@launch
        dao.saveParty(party.copy(name = party.name.trim()))
    }
    fun deleteParty(party: Party) = viewModelScope.launch(Dispatchers.IO) { dao.deleteParty(party) }

    fun shareAdjustedAmount(amount: Double, farm: FarmPlot?): Double {
        if (farm == null || farm.tenure != "Shared") return amount
        val pct = farm.sharePercent.coerceIn(1, 100)
        return amount * (pct / 100.0)
    }

    fun payCrewToLedger(
        worker: Worker,
        amount: Double,
        farmId: Int?,
        date: String,
        notes: String = "",
        category: String = if (farmId != null) "Harvesting Cost" else "Labour"
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (amount <= 0.0) return@launch
        val noteText = buildString {
            append("Wage: ${worker.name}")
            if (notes.isNotBlank()) append(" — ${notes.trim()}")
        }
        dao.saveTransaction(
            FarmTransaction(
                date = date,
                type = "EXPENSE",
                category = category,
                farmId = farmId,
                cropSeasonId = null,
                partyId = null,
                totalAmount = amount,
                paidAmount = amount,
                paymentStatus = "PAID",
                notes = noteText
            )
        )
    }

    fun saveTransaction(tx: FarmTransaction) = viewModelScope.launch(Dispatchers.IO) {
        if (tx.totalAmount < 0.0) return@launch
        val clampedPaid = tx.paidAmount.coerceIn(0.0, tx.totalAmount.coerceAtLeast(0.0))
        dao.saveTransaction(tx.copy(paidAmount = clampedPaid))
    }

    fun saveTransactionWithAutoAccount(
        tx: FarmTransaction,
        accountName: String?,
        accountType: String = "SHOPKEEPER"
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (tx.totalAmount <= 0.0) return@launch
        var resolvedPartyId = tx.partyId
        val trimmed = accountName?.trim().orEmpty()
        if (resolvedPartyId == null && trimmed.isNotBlank()) {
            val existing = dao.getAllParties().firstOrNull()
                ?.find { it.name.equals(trimmed, ignoreCase = true) }
            resolvedPartyId = existing?.id ?: dao.saveParty(Party(name = trimmed, role = accountType)).toInt()
        }
        val clampedPaid = tx.paidAmount.coerceIn(0.0, tx.totalAmount)
        dao.saveTransaction(tx.copy(partyId = resolvedPartyId, paidAmount = clampedPaid))
    }

    fun saveExpenseWithCrewSync(
        tx: FarmTransaction,
        worker: Worker?,
        accountName: String?
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (tx.totalAmount <= 0.0) return@launch
        var resolvedPartyId = tx.partyId
        val trimmed = accountName?.trim().orEmpty()
        if (resolvedPartyId == null && trimmed.isNotBlank()) {
            val existing = dao.getAllParties().firstOrNull()
                ?.find { it.name.equals(trimmed, ignoreCase = true) }
            resolvedPartyId = existing?.id ?: dao.saveParty(Party(name = trimmed, role = "SHOPKEEPER")).toInt()
        }
        val clampedPaid = tx.paidAmount.coerceIn(0.0, tx.totalAmount)
        val noteWithCrew = if (worker != null) {
            val base = tx.notes.trim()
            if (base.isBlank()) "Crew: ${worker.name}" else "Crew: ${worker.name} • $base"
        } else tx.notes
        dao.saveTransaction(tx.copy(partyId = resolvedPartyId, paidAmount = clampedPaid, notes = noteWithCrew))

        if (worker != null && tx.id == 0) {
            val existing = dao.getLogForDateAndWorker(tx.date, worker.id)
            val updatedLog = if (existing != null) {
                existing.copy(
                    advancePaid = existing.advancePaid + clampedPaid,
                    notes = if (existing.notes.isBlank()) tx.category else "${existing.notes}; ${tx.category}"
                )
            } else {
                // Do not auto-mark the worker Present for an advance/expense payment
                DailyLog(
                    date = tx.date,
                    workerId = worker.id,
                    attendance = 0.0,
                    advancePaid = clampedPaid,
                    notes = tx.category
                )
            }
            dao.saveLog(updatedLog)
        }
    }
    fun settleTransaction(tx: FarmTransaction) = viewModelScope.launch(Dispatchers.IO) {
        dao.updateTransaction(tx.copy(paidAmount = tx.totalAmount, paymentStatus = "PAID"))
    }

    fun setCropFieldScouted(cropId: Int, scouted: Boolean = true) = viewModelScope.launch(Dispatchers.IO) {
        dao.updateFieldScoutedFlag(cropId, scouted)
    }
    fun deleteTransaction(tx: FarmTransaction) = viewModelScope.launch(Dispatchers.IO) { dao.deleteTransaction(tx) }

    fun saveActivity(activity: FarmActivity) = viewModelScope.launch(Dispatchers.IO) { dao.saveActivity(activity) }
    fun deleteActivity(activity: FarmActivity) = viewModelScope.launch(Dispatchers.IO) { dao.deleteActivity(activity) }

    fun saveContract(contract: Contract) = viewModelScope.launch(Dispatchers.IO) {
        if (contract.buyerOrCompany.isBlank() || contract.cropName.isBlank()) return@launch
        dao.saveContract(
            contract.copy(
                buyerOrCompany = contract.buyerOrCompany.trim(),
                cropName = contract.cropName.trim()
            )
        )
    }
    fun toggleContractClosed(contract: Contract) = viewModelScope.launch(Dispatchers.IO) {
        dao.updateContract(contract.copy(isClosed = !contract.isClosed))
    }
    fun saveContractDelivery(delivery: ContractDelivery) = viewModelScope.launch(Dispatchers.IO) {
        if (delivery.quantity <= 0.0) return@launch
        dao.saveContractDelivery(delivery)
    }

    // --- Group Attendance / Gang Leader CRUD (farm-linked & synced to Farm Activity Log) ---
    fun saveGroupLabourEntry(entry: GroupLabourEntry) = viewModelScope.launch(Dispatchers.IO) {
        val leader = entry.groupLeaderName.trim()
        val activity = entry.activityType.trim()
        if (leader.isBlank() || activity.isBlank() || entry.headcount < 1 || entry.totalDailyWage < 0.0 || entry.farmId <= 0) {
            return@launch
        }
        val cleanEntry = entry.copy(
            groupLeaderName = leader,
            activityType = activity,
            notes = entry.notes.trim()
        )
        val noteSuffix = buildString {
            append("${cleanEntry.headcount} ${if (cleanEntry.headcount == 1) "worker" else "workers"} • Leader: $leader")
            if (cleanEntry.notes.isNotBlank()) append(" • ${cleanEntry.notes}")
        }
        val linkedTx = FarmTransaction(
            id = cleanEntry.linkedTxId?.toInt() ?: 0,
            date = cleanEntry.date,
            type = "EXPENSE",
            farmId = cleanEntry.farmId,
            category = "$activity • Labour ($leader)",
            totalAmount = cleanEntry.totalDailyWage,
            paidAmount = cleanEntry.totalDailyWage,
            paymentStatus = "PAID",
            notes = noteSuffix
        )
        db.runInTransaction {
            val txRowId = dao.saveTransaction(linkedTx)
            dao.saveGroupLabourEntry(cleanEntry.copy(linkedTxId = txRowId))
        }
    }

    fun deleteGroupLabourEntry(entry: GroupLabourEntry) = viewModelScope.launch(Dispatchers.IO) {
        db.runInTransaction {
            entry.linkedTxId?.let { txId ->
                dao.deleteTransactionById(txId.toInt())
            }
            dao.deleteGroupLabourEntry(entry)
        }
    }
}

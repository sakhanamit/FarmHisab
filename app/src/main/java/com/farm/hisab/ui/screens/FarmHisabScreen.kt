package com.farm.hisab.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*
import java.io.File

@Composable
fun FarmHisabScreen(
    viewModel: FarmViewModel,
    initialBookMode: String = "FARM",
    searchQuery: String = "",
    onBookModeChange: (String) -> Unit = {},
    onOpenFarmDetail: (Int) -> Unit = {},
    onOpenReports: (String) -> Unit = {}
) {
    val allActive by viewModel.unfilteredActiveTransactions.collectAsState()
    val transactions = allActive
    val farms by viewModel.farms.collectAsState()
    val selectedFarmId by viewModel.selectedFarmFilterId.collectAsState()
    val crops by viewModel.activeCropSeasons.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var showAddTxDialog by remember { mutableStateOf(false) }
    var initialTxType by remember { mutableStateOf("EXPENSE") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE
    var showAddFarmDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<FarmTransaction?>(null) }

    val totalIncome = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } }
    val pendingCount = remember(transactions) { transactions.count { it.paymentStatus != "PAID" } }
    val filteredTransactions = remember(transactions, typeFilter) {
        val base = when (typeFilter) {
            "INCOME" -> transactions.filter { it.type == "INCOME" }
            "EXPENSE" -> transactions.filter { it.type == "EXPENSE" }
            else -> transactions
        }
        base.sortedWith(
            compareByDescending<FarmTransaction> { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
                .thenByDescending { it.id }
        )
    }

    fun openAttachment(path: String) {
        try {
            val file = File(path)
            if (!file.exists()) {
                Toast.makeText(context, "Attachment file not found", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = if (path.endsWith(".pdf", ignoreCase = true)) "application/pdf" else "image/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Receipt"))
        } catch (_: Exception) {
            Toast.makeText(context, "No app found to open attachment", Toast.LENGTH_SHORT).show()
        }
    }

    FarmHisabScreenContent(
        transactions = transactions,
        farms = farms,
        crops = crops,
        parties = parties,
        workers = workers,
        categories = categories,
        todayDate = viewModel.todayDateString,
        initialBookMode = initialBookMode,
        searchQuery = searchQuery,
        onBookModeChange = onBookModeChange,
        onOpenFarmDetail = onOpenFarmDetail,
        onOpenReports = onOpenReports,
        onOpenAttachment = ::openAttachment,
        onSettleTransaction = { viewModel.settleTransaction(it) },
        onDeleteTransaction = { viewModel.deleteTransaction(it) },
        onAddCustomCategory = { viewModel.addCustomCategory(it) },
        onSaveTransactionWithAutoAccount = { tx, newAccountName ->
            viewModel.saveTransactionWithAutoAccount(tx, newAccountName)
        },
        onSaveExpenseWithCrew = { tx, worker, newAccountName ->
            viewModel.saveExpenseWithCrewSync(tx, worker, newAccountName)
        },
        onSaveFarm = { name, area -> viewModel.saveFarm(FarmPlot(name = name, area = area)) }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FarmHisabScreenContent(
    transactions: List<FarmTransaction>,
    farms: List<FarmPlot>,
    crops: List<CropSeason>,
    parties: List<Party>,
    workers: List<Worker> = emptyList(),
    categories: List<ExpenseCategory>,
    todayDate: String,
    initialBookMode: String = "FARM",
    searchQuery: String = "",
    onBookModeChange: (String) -> Unit = {},
    onOpenFarmDetail: (Int) -> Unit = {},
    onOpenReports: (String) -> Unit = {},
    onOpenAttachment: (String) -> Unit = {},
    onSettleTransaction: (FarmTransaction) -> Unit = {},
    onDeleteTransaction: (FarmTransaction) -> Unit = {},
    onAddCustomCategory: (String) -> Unit = {},
    onSaveTransactionWithAutoAccount: (FarmTransaction, String?) -> Unit = { _, _ -> },
    onSaveExpenseWithCrew: (FarmTransaction, Worker?, String?) -> Unit = { tx, _, acct ->
        onSaveTransactionWithAutoAccount(tx, acct)
    },
    onSaveFarm: (String, String) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    val pagerScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = if (initialBookMode == "DAILY") 1 else 0,
        pageCount = { 2 }
    )
    var bookMode by remember(initialBookMode) { mutableStateOf(initialBookMode) } // "FARM" or "DAILY"
    LaunchedEffect(pagerState.currentPage) {
        val mode = if (pagerState.currentPage == 0) "FARM" else "DAILY"
        if (bookMode != mode) {
            bookMode = mode
            onBookModeChange(mode)
        }
    }

    var showAddTxDialog by remember { mutableStateOf(false) }
    var showFabChoiceDialog by remember { mutableStateOf(false) }
    var initialTxType by remember { mutableStateOf("EXPENSE") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, PENDING
    var showAddFarmDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<FarmTransaction?>(null) }
    var actionTargetTx by remember { mutableStateOf<FarmTransaction?>(null) }
    var editingTx by remember { mutableStateOf<FarmTransaction?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented toggle + visual page indicator dots for horizontal swipe
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("FARM" to strings.farmBook, "DAILY" to strings.dailyBook).forEachIndexed { idx, (modeKey, label) ->
                        val active = pagerState.currentPage == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    bookMode = modeKey
                                    onBookModeChange(modeKey)
                                    pagerScope.launch { pagerState.animateScrollToPage(idx) }
                                },
                            color = if (active) CardSurface else Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) ForestPrimary else MutedInk
                            )
                        }
                    }
                }
                // Unmistakable swipe indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(2) { dotIdx ->
                        val active = pagerState.currentPage == dotIdx
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) ForestPrimary else CardBorder)
                        )
                    }
                }
            }

            // Horizontally swipeable Farm Book / Daily Book with subtle side peek
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 22.dp,
                modifier = Modifier.weight(1f)
            ) { page ->
                val pageBookMode = if (page == 0) "FARM" else "DAILY"
                val pageTransactions = remember(transactions, pageBookMode, searchQuery) {
                    val scoped = if (pageBookMode == "FARM") {
                        transactions.filter { it.farmId != null || it.cropSeasonId != null }
                    } else {
                        transactions.filter { it.farmId == null && it.cropSeasonId == null }
                    }
                    if (searchQuery.isBlank()) scoped
                    else scoped.filter { tx ->
                        val fName = farms.find { it.id == tx.farmId }?.name.orEmpty()
                        tx.category.contains(searchQuery, ignoreCase = true) ||
                            tx.notes.contains(searchQuery, ignoreCase = true) ||
                            fName.contains(searchQuery, ignoreCase = true)
                    }
                }
                val totalIncome = remember(pageTransactions) { pageTransactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount } }
                val totalExpense = remember(pageTransactions) { pageTransactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } }
                val pendingCount = remember(pageTransactions) { pageTransactions.count { it.paymentStatus != "PAID" } }
                val totalYieldQuintals = remember(crops, pageTransactions, pageBookMode) {
                    if (pageBookMode == "FARM") {
                        val cropYield = crops.sumOf { it.yieldQuintals }
                        if (cropYield > 0.0) cropYield
                        else pageTransactions.filter { it.type == "INCOME" }.sumOf { it.quantity ?: 0.0 }
                    } else 0.0
                }
                val filteredTransactions = remember(pageTransactions, typeFilter) {
                    val base = when (typeFilter) {
                        "INCOME" -> pageTransactions.filter { it.type == "INCOME" }
                        "EXPENSE" -> pageTransactions.filter { it.type == "EXPENSE" }
                        "PENDING" -> pageTransactions.filter { it.paymentStatus != "PAID" }
                        else -> pageTransactions
                    }
                    base.sortedWith(
                        compareByDescending<FarmTransaction> { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
                            .thenByDescending { it.id }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp)
                ) {
                    // Summary Card (no redundant banner)
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val net = totalIncome - totalExpense
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.netProfit,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MutedInk
                                        )
                                        Text(
                                            text = com.farm.hisab.ui.components.formatInr(net),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (net >= 0) ForestPrimary else AbsentRed,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenReports(pageBookMode) },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.4f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "View Reports >",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ForestPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = com.farm.hisab.ui.components.formatIncomeArrow(totalIncome),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PresentGreen
                                    )
                                    Text(
                                        text = com.farm.hisab.ui.components.formatExpenseArrow(totalExpense),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AbsentRed
                                    )
                                }

                                com.farm.hisab.ui.components.IncomeExpenseRatioBar(
                                    income = totalIncome,
                                    expense = totalExpense,
                                    heightDp = 8
                                )

                                // Structured bottom row: Yield oval tag on left, tappable Pending > pill on right
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (pageBookMode == "FARM") {
                                        com.farm.hisab.ui.components.StatusPillTag(
                                            text = "Yield: ${String.format("%.1f", totalYieldQuintals)} qtl",
                                            bgColor = ForestTint,
                                            textColor = ForestPrimary
                                        )
                                    } else {
                                        com.farm.hisab.ui.components.StatusPillTag(
                                            text = "${pageTransactions.size} Entries",
                                            bgColor = SubtleSurface,
                                            textColor = MutedInk
                                        )
                                    }
                                    if (pendingCount > 0) {
                                        com.farm.hisab.ui.components.StatusPillTag(
                                            text = "$pendingCount Pending >",
                                            bgColor = AmberTint,
                                            textColor = TemporaryOrange,
                                            borderColor = HarvestAmber.copy(alpha = 0.5f),
                                            onClick = { typeFilter = "PENDING" }
                                        )
                                    } else {
                                        com.farm.hisab.ui.components.StatusPillTag(
                                            text = "All Settled",
                                            bgColor = PresentTint,
                                            textColor = PresentGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pill Filter Row: All, Income, Expense, Pending
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to strings.allLabel,
                                "INCOME" to strings.income,
                                "EXPENSE" to strings.expense,
                                "PENDING" to strings.pending
                            ).forEach { (key, label) ->
                                val active = typeFilter == key
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { typeFilter = key },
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

                    if (filteredTransactions.isEmpty()) {
                        item {
                            LedgerCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(ForestTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(24.dp))
                                    }
                                    Text("No entries yet", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                                    Text("Tap '+' to add an income or expense entry.", color = MutedInk, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        items(filteredTransactions, key = { it.id }) { tx ->
                            val cropName = crops.find { it.id == tx.cropSeasonId }?.cropName
                            val partyName = parties.find { it.id == tx.partyId }?.name
                            val farmNameRaw = farms.find { it.id == tx.farmId }?.name
                            val farmName = farmNameRaw?.let { com.farm.hisab.ui.components.normalizePlotName(it) }
                            val isIncome = tx.type == "INCOME"
                            val (statusLabel, statusBg, statusFg) = when (tx.paymentStatus) {
                                "PAID" -> Triple(strings.paid, PresentTint, PresentGreen)
                                "PART_PAID" -> Triple(strings.partPaid, HalfTint, HalfAmber)
                                else -> Triple("Pending Udhaar", AbsentTint, AbsentRed)
                            }

                            LedgerCard(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { actionTargetTx = tx }
                                    )
                            ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(tx.category, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                                val formattedDate = com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date)
                                                val meta = listOfNotNull(formattedDate, cropName, partyName).joinToString(" • ")
                                                Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                            }
                                            Text(
                                                text = if (isIncome) com.farm.hisab.ui.components.formatIncomeArrow(tx.totalAmount)
                                                else com.farm.hisab.ui.components.formatExpenseArrow(tx.totalAmount),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isIncome) PresentGreen else AbsentRed,
                                                maxLines = 1
                                            )
                                        }

                                        if (tx.quantity != null && tx.rate != null) {
                                            Text(
                                                text = "Qty: ${tx.quantity} × ₹${tx.rate.toInt()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedInk
                                            )
                                        }

                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (farmName != null && tx.farmId != null) {
                                                com.farm.hisab.ui.components.StatusPillTag(
                                                    text = farmName,
                                                    bgColor = ForestTint,
                                                    textColor = ForestPrimary,
                                                    borderColor = ForestPrimary.copy(alpha = 0.25f),
                                                    onClick = { onOpenFarmDetail(tx.farmId) }
                                                )
                                            } else {
                                                com.farm.hisab.ui.components.StatusPillTag(
                                                    text = "General",
                                                    bgColor = SubtleSurface,
                                                    textColor = MutedInk
                                                )
                                            }
                                            com.farm.hisab.ui.components.StatusPillTag(
                                                text = statusLabel,
                                                bgColor = statusBg,
                                                textColor = statusFg
                                            )
                                            if (tx.paymentStatus != "PAID" && tx.dueDate.isNotBlank()) {
                                                com.farm.hisab.ui.components.StatusPillTag(
                                                    text = "Due ${com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.dueDate)}",
                                                    bgColor = AbsentTint,
                                                    textColor = AbsentRed
                                                )
                                            }
                                            if (tx.attachmentPath.isNotBlank()) {
                                                com.farm.hisab.ui.components.StatusPillTag(
                                                    text = "Bill",
                                                    bgColor = PermanentTint,
                                                    textColor = PermanentBlue,
                                                    onClick = { onOpenAttachment(tx.attachmentPath) }
                                                )
                                            }
                                        }

                                        if (tx.paymentStatus != "PAID") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onSettleTransaction(tx) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    border = BorderStroke(1.dp, ForestPrimary),
                                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = strings.markPaid,
                                                        color = ForestPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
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
        }

        // Compact forest green circular '+' FAB anchored cleanly at bottom-right
        FloatingActionButton(
            onClick = { showFabChoiceDialog = true },
            shape = CircleShape,
            containerColor = ForestPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 14.dp)
                .size(50.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Entry", modifier = Modifier.size(24.dp))
        }
    }

    if (showFabChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showFabChoiceDialog = false },
            containerColor = CardSurface,
            title = { Text("Add to ${if (bookMode == "FARM") strings.farmBook else strings.dailyBook}", fontWeight = FontWeight.Bold, color = SlateInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showFabChoiceDialog = false
                            initialTxType = "INCOME"
                            showAddTxDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                    ) {
                        Text("+ ${strings.income}", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showFabChoiceDialog = false
                            initialTxType = "EXPENSE"
                            showAddTxDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.5.dp, AbsentRed)
                    ) {
                        Text("+ ${strings.expense}", fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFabChoiceDialog = false }) { Text("Cancel", color = MutedInk) }
            }
        )
    }

    if (showAddTxDialog) {
        AddFarmTransactionDialog(
            initialType = initialTxType,
            todayDate = todayDate,
            farms = farms,
            crops = crops,
            parties = parties,
            workers = workers,
            categories = categories,
            enforcedBookMode = bookMode,
            onAddCustomCategory = onAddCustomCategory,
            onDismiss = { showAddTxDialog = false },
            onSave = { tx, newAccountName ->
                onSaveTransactionWithAutoAccount(tx, newAccountName)
                showAddTxDialog = false
            },
            onSaveExpenseWithCrew = { tx, worker, newAccountName ->
                onSaveExpenseWithCrew(tx, worker, newAccountName)
                showAddTxDialog = false
            }
        )
    }

    if (showAddFarmDialog) {
        AddFarmPlotDialog(
            onDismiss = { showAddFarmDialog = false },
            onSave = { name, area ->
                onSaveFarm(name, area)
                showAddFarmDialog = false
            }
        )
    }

    actionTargetTx?.let { tx ->
        val isIncome = tx.type == "INCOME"
        AlertDialog(
            onDismissRequest = { actionTargetTx = null },
            containerColor = CardSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = tx.category,
                    fontWeight = FontWeight.Bold,
                    color = SlateInk
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date)} • ${if (isIncome) com.farm.hisab.ui.components.formatIncomeArrow(tx.totalAmount) else com.farm.hisab.ui.components.formatExpenseArrow(tx.totalAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isIncome) PresentGreen else AbsentRed
                    )
                    if (tx.notes.isNotBlank()) {
                        Text(tx.notes, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    }
                    OutlinedButton(
                        onClick = {
                            editingTx = tx
                            actionTargetTx = null
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, ForestPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Entry", color = ForestPrimary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            deletingTx = tx
                            actionTargetTx = null
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Entry", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetTx = null }) {
                    Text("Close", color = MutedInk)
                }
            }
        )
    }

    editingTx?.let { tx ->
        var category by remember(tx.id) { mutableStateOf(tx.category) }
        var amountText by remember(tx.id) {
            mutableStateOf(if (tx.totalAmount % 1.0 == 0.0) tx.totalAmount.toInt().toString() else tx.totalAmount.toString())
        }
        var date by remember(tx.id) { mutableStateOf(tx.date) }
        var isPaid by remember(tx.id) { mutableStateOf(tx.paymentStatus == "PAID") }
        var selectedFarmId by remember(tx.id) { mutableStateOf(tx.farmId) }
        var notes by remember(tx.id) { mutableStateOf(tx.notes) }

        com.farm.hisab.ui.components.FarmCardFormDialog(
            title = "Edit Entry",
            subtitle = if (tx.type == "INCOME") strings.income else strings.expense,
            titleColor = if (tx.type == "INCOME") PresentGreen else ForestPrimary,
            onDismiss = { editingTx = null },
            confirmText = "Update Entry",
            confirmEnabled = category.isNotBlank() && (amountText.toDoubleOrNull() ?: -1.0) >= 0.0,
            onConfirm = {
                val amt = (amountText.toDoubleOrNull() ?: tx.totalAmount).coerceAtLeast(0.0)
                onSaveTransactionWithAutoAccount(
                    tx.copy(
                        category = category.trim(),
                        totalAmount = amt,
                        paidAmount = if (isPaid || amt <= 0.0) amt else 0.0,
                        paymentStatus = if (isPaid || amt <= 0.0) "PAID" else "PENDING",
                        date = date.trim(),
                        farmId = selectedFarmId,
                        notes = notes.trim()
                    ),
                    null
                )
                editingTx = null
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category / Item") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isPaid, onClick = { isPaid = true }, label = { Text(strings.paid) })
                    FilterChip(selected = !isPaid, onClick = { isPaid = false }, label = { Text("Pending / Udhaar") })
                }
                if (farms.isNotEmpty()) {
                    Text("Farm Plot", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = selectedFarmId == null, onClick = { selectedFarmId = null }, label = { Text("General") })
                        }
                        items(farms) { farm ->
                            FilterChip(
                                selected = selectedFarmId == farm.id,
                                onClick = { selectedFarmId = farm.id },
                                label = { Text(com.farm.hisab.ui.components.normalizePlotName(farm.name)) }
                            )
                        }
                    }
                }
                com.farm.hisab.ui.components.MiniCalendarDateField(
                    value = date,
                    onDateSelected = { date = it },
                    label = "Date"
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (deletingTx != null) {
        AlertDialog(
            onDismissRequest = { deletingTx = null },
            containerColor = CardSurface,
            title = { Text("Delete Entry?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = { Text("Delete ${deletingTx!!.category} (₹${deletingTx!!.totalAmount.toInt()}) permanently?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(deletingTx!!)
                        deletingTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingTx = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AddFarmTransactionDialog(
    initialType: String = "EXPENSE",
    todayDate: String,
    farms: List<FarmPlot>,
    crops: List<CropSeason>,
    parties: List<Party>,
    workers: List<Worker> = emptyList(),
    categories: List<ExpenseCategory>,
    enforcedBookMode: String? = null,
    onAddCustomCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction, String?) -> Unit,
    onSaveExpenseWithCrew: (FarmTransaction, Worker?, String?) -> Unit = { tx, _, acct -> onSave(tx, acct) }
) {
    if (initialType == "INCOME") {
        AddFarmIncomeDialog(
            todayDate = todayDate,
            farms = farms,
            crops = crops,
            parties = parties,
            enforcedBookMode = enforcedBookMode,
            onDismiss = onDismiss,
            onSave = onSave
        )
    } else {
        AddFarmExpenseDialog(
            todayDate = todayDate,
            farms = farms,
            crops = crops,
            parties = parties,
            workers = workers,
            categories = categories,
            enforcedBookMode = enforcedBookMode,
            onDismiss = onDismiss,
            onSave = onSaveExpenseWithCrew
        )
    }
}

@Composable
fun AddFarmIncomeDialog(
    todayDate: String,
    farms: List<FarmPlot>,
    crops: List<CropSeason>,
    parties: List<Party>,
    enforcedBookMode: String? = null,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction, String?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var category by remember { mutableStateOf("Crop Sale") }
    var totalText by remember { mutableStateOf("") }
    var isCredit by remember { mutableStateOf(false) } // false = Received, true = Credit
    var receivedNowText by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(com.farm.hisab.ui.components.formatDateDdMmYyyy(todayDate)) }
    var qtyText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedFarmId by remember(enforcedBookMode, farms) {
        mutableStateOf<Int?>(if (enforcedBookMode == "FARM") farms.firstOrNull()?.id else null)
    }
    var selectedCropId by remember { mutableStateOf<Int?>(null) }
    var farmMenuExpanded by remember { mutableStateOf(false) }
    var cropMenuExpanded by remember { mutableStateOf(false) }
    var selectedPartyId by remember { mutableStateOf<Int?>(null) }
    var newBuyerName by remember { mutableStateOf("") }
    var showMoreDetails by remember { mutableStateOf(false) }

    com.farm.hisab.ui.components.FarmCardFormDialog(
        title = "+ ${strings.income}",
        subtitle = if (enforcedBookMode == "DAILY") strings.dailyBook else strings.farmBook,
        titleColor = PresentGreen,
        onDismiss = onDismiss,
        confirmText = "Save",
        confirmColor = PresentGreen,
        onConfirm = {
            val total = totalText.toDoubleOrNull() ?: 0.0
            if (total <= 0.0) {
                Toast.makeText(context, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                return@FarmCardFormDialog
            }
            if (enforcedBookMode == "FARM" && selectedFarmId == null) {
                Toast.makeText(context, "Please select a farm plot", Toast.LENGTH_SHORT).show()
                return@FarmCardFormDialog
            }
            val finalFarmId = if (enforcedBookMode == "DAILY") null else selectedFarmId
            val finalCropId = if (enforcedBookMode == "DAILY") null else selectedCropId
            val paid = if (!isCredit) total else (receivedNowText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, total)
            val status = when {
                !isCredit || paid >= total -> "PAID"
                paid > 0.0 -> "PART_PAID"
                else -> "PENDING"
            }
            val newAcct = if (selectedPartyId == null && newBuyerName.isNotBlank()) newBuyerName.trim() else null
            onSave(
                FarmTransaction(
                    date = com.farm.hisab.ui.components.toIsoDateYyyyMmDd(entryDate.trim()),
                    type = "INCOME",
                    farmId = finalFarmId,
                    cropSeasonId = finalCropId,
                    partyId = selectedPartyId,
                    category = category.trim().ifBlank { "Crop Sale" },
                    quantity = qtyText.toDoubleOrNull(),
                    rate = rateText.toDoubleOrNull(),
                    totalAmount = total,
                    paidAmount = paid,
                    paymentStatus = status,
                    dueDate = if (status != "PAID" && dueDate.isNotBlank()) com.farm.hisab.ui.components.toIsoDateYyyyMmDd(dueDate.trim()) else "",
                    notes = notes.trim()
                ),
                newAcct
            )
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Crop Sale", "By-Product", "Subsidy", "Other Revenue")) { chip ->
                        FilterChip(
                            selected = category == chip,
                            onClick = { category = chip },
                            label = { Text(chip, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it },
                    label = { Text("Revenue Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Revenue Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                com.farm.hisab.ui.components.MiniCalendarDateField(
                    value = entryDate,
                    onDateSelected = { entryDate = it },
                    label = "Entry Date"
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Received", true to "Credit (Udhar)").forEach { (creditMode, label) ->
                        val active = isCredit == creditMode
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { isCredit = creditMode },
                            color = if (active) (if (creditMode) HarvestAmber else PresentGreen) else SubtleSurface
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                color = if (active) Color.White else SlateInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isCredit) {
                    OutlinedTextField(
                        value = receivedNowText,
                        onValueChange = { receivedNowText = it },
                        label = { Text("Received Now ₹ (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    com.farm.hisab.ui.components.MiniCalendarDateField(
                        value = dueDate,
                        onDateSelected = { dueDate = it },
                        label = "Due Date (DD-MM-YYYY)"
                    )
                }

                if (farms.isNotEmpty() && enforcedBookMode != "DAILY") {
                    val selectedFarm = farms.find { it.id == selectedFarmId }
                    val farmLabel = selectedFarm?.let {
                        if (it.area.isNotBlank()) "${it.name} (${it.area})" else it.name
                    } ?: strings.generalDailyBook
                    Text("${strings.attachToFarmPlot}:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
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
                                Text(farmLabel, color = SlateInk, fontWeight = FontWeight.Medium)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                            }
                        }
                        DropdownMenu(
                            expanded = farmMenuExpanded,
                            onDismissRequest = { farmMenuExpanded = false }
                        ) {
                            if (enforcedBookMode != "FARM") {
                                DropdownMenuItem(
                                    text = { Text(strings.generalDailyBook) },
                                    onClick = {
                                        selectedFarmId = null
                                        selectedCropId = null
                                        farmMenuExpanded = false
                                    }
                                )
                            }
                            farms.forEach { farm ->
                                val label = if (farm.area.isNotBlank()) "${farm.name} (${farm.area})" else farm.name
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedFarmId = farm.id
                                        selectedCropId = null
                                        farmMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    val farmCrops = remember(crops, selectedFarmId) {
                        if (selectedFarmId == null) emptyList() else crops.filter { it.farmId == selectedFarmId }
                    }
                    if (farmCrops.isNotEmpty()) {
                        val selectedCrop = farmCrops.find { it.id == selectedCropId }
                        val cropLabel = selectedCrop?.let { "${it.cropName} (${it.seasonName})" } ?: "All Crops on Farm"
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { cropMenuExpanded = true },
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
                                    Text("Crop: $cropLabel", color = SlateInk, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                                }
                            }
                            DropdownMenu(
                                expanded = cropMenuExpanded,
                                onDismissRequest = { cropMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All Crops on Farm") },
                                    onClick = {
                                        selectedCropId = null
                                        cropMenuExpanded = false
                                    }
                                )
                                farmCrops.forEach { crop ->
                                    DropdownMenuItem(
                                        text = { Text("${crop.cropName} (${crop.seasonName})") },
                                        onClick = {
                                            selectedCropId = crop.id
                                            cropMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { showMoreDetails = !showMoreDetails },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        if (showMoreDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = ForestPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (showMoreDetails) strings.lessDetails else strings.moreDetails,
                        color = ForestPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                if (showMoreDetails) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = {
                                qtyText = it
                                val q = it.toDoubleOrNull()
                                val r = rateText.toDoubleOrNull()
                                if (q != null && r != null) totalText = (q * r).toInt().toString()
                            },
                            label = { Text("Qty (qtl)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = {
                                rateText = it
                                val q = qtyText.toDoubleOrNull()
                                val r = it.toDoubleOrNull()
                                if (q != null && r != null) totalText = (q * r).toInt().toString()
                            },
                            label = { Text("Rate ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    if (parties.isNotEmpty()) {
                        Text("Buyer / Mandi Account:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedPartyId == null,
                                    onClick = { selectedPartyId = null },
                                    label = { Text("None / New") }
                                )
                            }
                            items(parties) { p ->
                                FilterChip(
                                    selected = selectedPartyId == p.id,
                                    onClick = {
                                        selectedPartyId = if (selectedPartyId == p.id) null else p.id
                                        if (selectedPartyId != null) newBuyerName = ""
                                    },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                    }
                    if (selectedPartyId == null) {
                        OutlinedTextField(
                            value = newBuyerName,
                            onValueChange = { newBuyerName = it },
                            label = { Text("Buyer / Vyapari Name (opt)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
    }
}

@Composable
fun AddFarmExpenseDialog(
    todayDate: String,
    farms: List<FarmPlot>,
    crops: List<CropSeason>,
    parties: List<Party>,
    workers: List<Worker> = emptyList(),
    categories: List<ExpenseCategory>,
    enforcedBookMode: String? = null,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction, Worker?, String?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var isFarmRelated by remember(enforcedBookMode) { mutableStateOf(enforcedBookMode == "FARM") }
    var showMoreDetails by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("") }
    var selectedWorkerId by remember { mutableStateOf<Int?>(null) }
    var linkMenuExpanded by remember { mutableStateOf(false) }

    var qtyText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var paymentStatus by remember { mutableStateOf("PAID") }
    var paidText by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(com.farm.hisab.ui.components.formatDateDdMmYyyy(todayDate)) }
    var notes by remember { mutableStateOf("") }
    var showDescSuggestions by remember { mutableStateOf(false) }
    var selectedFarmId by remember(enforcedBookMode, farms) {
        mutableStateOf<Int?>(if (enforcedBookMode == "FARM") farms.firstOrNull()?.id else null)
    }
    var selectedCropId by remember { mutableStateOf<Int?>(null) }
    var farmMenuExpanded by remember { mutableStateOf(false) }
    var cropMenuExpanded by remember { mutableStateOf(false) }
    var selectedPartyId by remember { mutableStateOf<Int?>(null) }
    var newAccountName by remember { mutableStateOf("") }
    var createSeparateAccount by remember { mutableStateOf(true) }
    var attachmentPath by remember { mutableStateOf("") }

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri) ?: ""
                val ext = if (mime.contains("pdf")) "pdf" else "jpg"
                val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "bill_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                attachmentPath = dest.absolutePath
            } catch (_: Exception) {
                Toast.makeText(context, "Failed to attach file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    com.farm.hisab.ui.components.FarmCardFormDialog(
        title = "+ ${strings.expense}",
        subtitle = if (enforcedBookMode == "DAILY") strings.dailyBook else strings.farmBook,
        titleColor = AbsentRed,
        onDismiss = onDismiss,
        confirmText = "Save",
        confirmColor = AbsentRed,
        onConfirm = {
            val total = totalText.toDoubleOrNull() ?: 0.0
            val chosenWorker = workers.find { it.id == selectedWorkerId }
            if (isFarmRelated && selectedFarmId == null && chosenWorker == null) {
                Toast.makeText(context, "Please select a farm plot", Toast.LENGTH_SHORT).show()
                return@FarmCardFormDialog
            }
            if (total > 0.0) {
                val paid = when (paymentStatus) {
                    "PAID" -> total
                    "PART_PAID" -> (paidText.toDoubleOrNull() ?: 0.0).coerceAtMost(total)
                    else -> 0.0
                }
                val accountToCreate = if (selectedPartyId == null && createSeparateAccount && newAccountName.isNotBlank()) {
                    newAccountName.trim()
                } else null
                onSave(
                    FarmTransaction(
                        date = com.farm.hisab.ui.components.toIsoDateYyyyMmDd(entryDate.trim()),
                        type = "EXPENSE",
                        farmId = if (isFarmRelated) selectedFarmId else null,
                        cropSeasonId = if (isFarmRelated) selectedCropId else null,
                        partyId = selectedPartyId,
                        category = category.trim().ifBlank { if (chosenWorker != null) strings.chipLabour else "General Overhead" },
                        quantity = if (isFarmRelated) qtyText.toDoubleOrNull() else null,
                        rate = if (isFarmRelated) rateText.toDoubleOrNull() else null,
                        totalAmount = total,
                        paidAmount = paid,
                        paymentStatus = paymentStatus,
                        dueDate = if (paymentStatus != "PAID" && dueDate.isNotBlank()) com.farm.hisab.ui.components.toIsoDateYyyyMmDd(dueDate.trim()) else "",
                        notes = notes.trim(),
                        attachmentPath = attachmentPath
                    ),
                    chosenWorker,
                    accountToCreate
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                if (enforcedBookMode == "DAILY") {
                    // Daily Book streamlined flow: 1. Date -> 2. Amount -> 3. Description (Crew & Saved Category auto-popup)
                    com.farm.hisab.ui.components.MiniCalendarDateField(
                        value = entryDate,
                        onDateSelected = { entryDate = it },
                        label = "Date (DD-MM-YYYY)"
                    )

                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it },
                        label = { Text("Expense Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    val query = category.trim()
                    val matchedWorkers = remember(query, workers) {
                        if (query.isBlank()) emptyList()
                        else workers.filter { it.name.contains(query, ignoreCase = true) }
                    }
                    val allSavedCategories = remember(categories, strings) {
                        (categories.map { it.name } + listOf(
                            strings.chipDiesel,
                            strings.chipTractor,
                            strings.chipLabour,
                            "Equipment",
                            "Other"
                        )).map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
                    }
                    val matchedCategories = remember(query, allSavedCategories) {
                        if (query.isBlank()) emptyList()
                        else allSavedCategories.filter { it.contains(query, ignoreCase = true) }
                    }

                    OutlinedTextField(
                        value = category,
                        onValueChange = { newVal ->
                            category = newVal
                            val linked = workers.find { it.id == selectedWorkerId }
                            if (linked != null && !linked.name.equals(newVal.trim(), ignoreCase = true)) {
                                selectedWorkerId = null
                            }
                            showDescSuggestions = newVal.trim().isNotEmpty()
                        },
                        label = { Text("Description") },
                        placeholder = { Text("Type crew name or category...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val linkedWorker = workers.find { it.id == selectedWorkerId }
                    if (linkedWorker != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PermanentTint,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Linked to Crew: ${linkedWorker.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PermanentBlue
                                )
                                Text(
                                    "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsentRed,
                                    modifier = Modifier.clickable { selectedWorkerId = null }
                                )
                            }
                        }
                    }

                    if (showDescSuggestions && (matchedWorkers.isNotEmpty() || matchedCategories.isNotEmpty())) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.4f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                matchedWorkers.take(5).forEach { w ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedWorkerId = w.id
                                                category = w.name
                                                showDescSuggestions = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(w.name, fontWeight = FontWeight.SemiBold, color = SlateInk)
                                        Surface(shape = RoundedCornerShape(6.dp), color = PermanentTint) {
                                            Text(
                                                "Crew",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PermanentBlue
                                            )
                                        }
                                    }
                                }
                                matchedCategories.take(5).forEach { catName ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedWorkerId = null
                                                category = catName
                                                showDescSuggestions = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(catName, fontWeight = FontWeight.Medium, color = SlateInk)
                                        Surface(shape = RoundedCornerShape(6.dp), color = ForestTint) {
                                            Text(
                                                "Category",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
                } else {
                    // 2-Section Entry Scope: General vs Farm Related (hidden when strictly enforced by book tab)
                    if (enforcedBookMode == null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "General", true to "Farm Related").forEach { (farmMode, label) ->
                                val active = isFarmRelated == farmMode
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                        isFarmRelated = farmMode
                                        if (farmMode && selectedFarmId == null && selectedWorkerId == null) {
                                            selectedFarmId = farms.firstOrNull()?.id
                                        }
                                        if (!farmMode) {
                                            selectedFarmId = null
                                            selectedCropId = null
                                        }
                                    },
                                    color = if (active) HarvestAmber else SubtleSurface
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        textAlign = TextAlign.Center,
                                        fontSize = 12.sp,
                                        color = if (active) Color(0xFF1E2922) else SlateInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Single optional Link Selector: Assign to Plot OR Crew Member
                    val selectedFarm = farms.find { it.id == selectedFarmId }
                    val selectedWorker = workers.find { it.id == selectedWorkerId }
                    val linkLabel = when {
                        selectedFarm != null -> "Plot: ${selectedFarm.name}"
                        selectedWorker != null -> "Crew: ${selectedWorker.name}"
                        else -> "None (${strings.generalDailyBook})"
                    }
                    Text("Link to Plot or Crew (optional):", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { linkMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selectedFarmId != null || selectedWorkerId != null) ForestPrimary else CardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(linkLabel, color = SlateInk, fontWeight = FontWeight.Medium)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                            }
                        }
                        DropdownMenu(
                            expanded = linkMenuExpanded,
                            onDismissRequest = { linkMenuExpanded = false }
                        ) {
                            if (enforcedBookMode != "FARM") {
                                DropdownMenuItem(
                                    text = { Text("None (${strings.generalDailyBook})") },
                                    onClick = {
                                        selectedFarmId = null
                                        selectedCropId = null
                                        selectedWorkerId = null
                                        isFarmRelated = false
                                        linkMenuExpanded = false
                                    }
                                )
                            }
                            if (farms.isNotEmpty() && enforcedBookMode != "DAILY") {
                                if (enforcedBookMode != "FARM") HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "— ${strings.navMyFarms} —",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MutedInk
                                        )
                                    },
                                    onClick = {},
                                    enabled = false
                                )
                                farms.forEach { farm ->
                                    val lbl = if (farm.area.isNotBlank()) "Plot: ${farm.name} (${farm.area})" else "Plot: ${farm.name}"
                                    DropdownMenuItem(
                                        text = { Text(lbl) },
                                        onClick = {
                                            selectedFarmId = farm.id
                                            selectedCropId = null
                                            selectedWorkerId = null
                                            isFarmRelated = true
                                            linkMenuExpanded = false
                                        }
                                    )
                                }
                            }
                            if (workers.isNotEmpty() && enforcedBookMode != "FARM") {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "— ${strings.navLabour} —",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MutedInk
                                        )
                                    },
                                    onClick = {},
                                    enabled = false
                                )
                                workers.forEach { w ->
                                    DropdownMenuItem(
                                        text = { Text("Crew: ${w.name}") },
                                        onClick = {
                                            selectedWorkerId = w.id
                                            selectedFarmId = null
                                            selectedCropId = null
                                            if (category.isBlank()) category = strings.chipLabour
                                            linkMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isFarmRelated && selectedFarmId != null) {
                        val farmCrops = remember(crops, selectedFarmId) {
                            crops.filter { it.farmId == selectedFarmId }
                        }
                        if (farmCrops.isNotEmpty()) {
                            val selectedCrop = farmCrops.find { it.id == selectedCropId }
                            val cropLabel = selectedCrop?.let { "${it.cropName} (${it.seasonName})" } ?: "All Crops on Plot"
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { cropMenuExpanded = true },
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
                                        Text("Crop: $cropLabel", color = SlateInk, fontWeight = FontWeight.Medium)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MutedInk)
                                    }
                                }
                                DropdownMenu(
                                    expanded = cropMenuExpanded,
                                    onDismissRequest = { cropMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Crops on Plot") },
                                        onClick = {
                                            selectedCropId = null
                                            cropMenuExpanded = false
                                        }
                                    )
                                    farmCrops.forEach { crop ->
                                        DropdownMenuItem(
                                            text = { Text("${crop.cropName} (${crop.seasonName})") },
                                            onClick = {
                                                selectedCropId = crop.id
                                                cropMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it },
                        label = { Text("Expense Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    val quickChips = if (isFarmRelated) {
                        listOf(strings.chipSeed, strings.chipUrea, strings.chipSpray, "Irrigation", "Harvest", strings.chipLabour)
                    } else {
                        listOf(strings.chipDiesel, strings.chipTractor, strings.chipLabour, "Equipment", "Other")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickChips) { chipLabel ->
                            FilterChip(
                                selected = category == chipLabel,
                                onClick = { category = chipLabel },
                                label = { Text(chipLabel, fontSize = 12.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Description") },
                        placeholder = { Text(if (isFarmRelated) "e.g. Seed, Urea, Spray" else "e.g. Diesel, Tractor, Equipment") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val userCategories = remember(categories) { categories.filter { it.isCustom } }
                    if (userCategories.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(userCategories) { cat ->
                                FilterChip(
                                    selected = category == cat.name,
                                    onClick = { category = cat.name },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PAID" to strings.paid, "PART_PAID" to strings.partPaid, "PENDING" to strings.pending).forEach { (st, lbl) ->
                        FilterChip(selected = paymentStatus == st, onClick = { paymentStatus = st }, label = { Text(lbl) })
                    }
                }

                if (paymentStatus == "PART_PAID") {
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                if (paymentStatus != "PAID") {
                    com.farm.hisab.ui.components.MiniCalendarDateField(
                        value = dueDate,
                        onDateSelected = { dueDate = it },
                        label = "Due Date (DD-MM-YYYY)"
                    )
                }

                TextButton(
                    onClick = { showMoreDetails = !showMoreDetails },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        if (showMoreDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = ForestPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (showMoreDetails) strings.lessDetails else strings.moreDetails,
                        color = ForestPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                if (showMoreDetails) {
                    if (isFarmRelated) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = {
                                    qtyText = it
                                    val q = it.toDoubleOrNull()
                                    val r = rateText.toDoubleOrNull()
                                    if (q != null && r != null) totalText = (q * r).toInt().toString()
                                },
                                label = { Text("Qty (opt)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = rateText,
                                onValueChange = {
                                    rateText = it
                                    val q = qtyText.toDoubleOrNull()
                                    val r = it.toDoubleOrNull()
                                    if (q != null && r != null) totalText = (q * r).toInt().toString()
                                },
                                label = { Text("Rate ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    if (enforcedBookMode != "DAILY") {
                        com.farm.hisab.ui.components.MiniCalendarDateField(
                            value = entryDate,
                            onDateSelected = { entryDate = it },
                            label = "Entry Date"
                        )
                    }

                }

                if (showMoreDetails) {
                    if (parties.isNotEmpty()) {
                    Text("Existing Shopkeeper / Party Account:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedPartyId == null,
                                onClick = { selectedPartyId = null },
                                label = { Text("None / New") }
                            )
                        }
                        items(parties) { p ->
                            FilterChip(
                                selected = selectedPartyId == p.id,
                                onClick = {
                                    selectedPartyId = if (selectedPartyId == p.id) null else p.id
                                    if (selectedPartyId != null) newAccountName = ""
                                },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }

                if (selectedPartyId == null) {
                    OutlinedTextField(
                        value = newAccountName,
                        onValueChange = { newAccountName = it },
                        label = { Text("Shopkeeper / Credit Account Name (optional)") },
                        placeholder = { Text("e.g. Sharma Agro / Fuel Pump") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (newAccountName.isNotBlank() || paymentStatus != "PAID") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SubtleSurface)
                                .clickable { createSeparateAccount = !createSeparateAccount }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = createSeparateAccount,
                                onCheckedChange = { createSeparateAccount = it }
                            )
                            Text(
                                text = "Create separate account in Parties for accounting",
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateInk
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { attachmentPicker.launch(arrayOf("image/*", "application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (attachmentPath.isBlank()) "Attach Bill (Photo / PDF)" else "Bill Attached ✓")
                }

                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
    }
}

@Composable
fun AddFarmPlotDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Add Farm / Khet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Farm / Khet Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area (e.g. 5 Acre / 8 Bigha)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name.trim(), area.trim()) }, colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

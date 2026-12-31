package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.components.MiniCalendarDateField
import com.farm.hisab.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmsScreen(
    viewModel: FarmViewModel,
    initialFarmId: Int? = null,
    resetNonce: Int = 0,
    externalAddFarmTrigger: Int = 0,
    onSelectedFarmChanged: (Int?) -> Unit = {},
    embeddedInTab: Boolean = false,
    onBack: () -> Unit
) {
    val farms by viewModel.farms.collectAsState()
    val transactions by viewModel.unfilteredActiveTransactions.collectAsState()
    val activeCrops by viewModel.activeCropSeasons.collectAsState()
    val allCrops by viewModel.cropSeasons.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val todayDate by viewModel.selectedDate.collectAsState()
    val allDailyLogs by viewModel.allDailyLogs.collectAsState()
    val allWorkers by viewModel.allWorkers.collectAsState()
    val groupLabourEntries by viewModel.groupLabourEntries.collectAsState()

    var selectedFarmId by remember(initialFarmId, resetNonce) { mutableStateOf(initialFarmId) }
    LaunchedEffect(selectedFarmId) {
        onSelectedFarmChanged(selectedFarmId)
    }
    LaunchedEffect(resetNonce) {
        if (embeddedInTab) {
            selectedFarmId = null
        }
    }
    var showAddFarmDialog by remember { mutableStateOf(false) }
    var editingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    var deletingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    val farmRows = remember(farms) { farms.withIndex().toList().chunked(2) }

    var showCropDialog by remember { mutableStateOf(false) }
    var editingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var deletingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var showArchivedCrops by remember { mutableStateOf(false) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSaleDialog by remember { mutableStateOf(false) }
    var initialActivityName by remember { mutableStateOf("Sowing") }
    var editingActivityTx by remember { mutableStateOf<FarmTransaction?>(null) }
    var activityFilter by remember { mutableStateOf("ALL") } // ALL, TASKS, EXPENSES
    var selectedActivityTx by remember { mutableStateOf<FarmTransaction?>(null) }
    var selectedLabourLog by remember { mutableStateOf<DailyLog?>(null) }
    var editingDailyLog by remember { mutableStateOf<DailyLog?>(null) }
    var deletingDailyLog by remember { mutableStateOf<DailyLog?>(null) }
    var validationBanner by remember { mutableStateOf<String?>(null) }
    var deletingTx by remember { mutableStateOf<FarmTransaction?>(null) }

    val selectedFarm = remember(farms, selectedFarmId) {
        farms.find { it.id == selectedFarmId }
    }

    BackHandler(enabled = !embeddedInTab || selectedFarm != null) {
        if (selectedFarm != null) {
            selectedFarmId = null
            validationBanner = null
        } else {
            onBack()
        }
    }

    if (selectedFarm != null) {
        val farmTxs = remember(transactions, selectedFarm.id) {
            transactions.filter { it.farmId == selectedFarm.id }
        }
        val workerById = remember(allWorkers) { allWorkers.associateBy { it.id } }
        val farmUnlinkedDailyLogs = remember(allDailyLogs, selectedFarm.id, farmTxs) {
            val linkedIds = farmTxs.map { it.id.toLong() }.toSet()
            allDailyLogs.filter { log ->
                log.farmId == selectedFarm.id && (log.linkedTxId == null || log.linkedTxId !in linkedIds)
            }
        }
        val farmActiveCrops = remember(activeCrops, selectedFarm.id) {
            activeCrops.filter { it.farmId == selectedFarm.id }
        }
        val farmArchivedCrops = remember(allCrops, selectedFarm.id) {
            allCrops.filter { it.farmId == selectedFarm.id && it.isArchived }
        }
        val rawIncome = farmTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
        val rawExpense = farmTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
        val netIncome = viewModel.shareAdjustedAmount(rawIncome, selectedFarm)
        val netExpense = viewModel.shareAdjustedAmount(rawExpense, selectedFarm)
        val netProfit = netIncome - netExpense
        val sortedFarmTxs = remember(farmTxs, activityFilter) {
            val base = when (activityFilter) {
                "ALL" -> farmTxs
                else -> farmTxs.filter { matchesPhaseFilter(it.category, it.type == "INCOME", activityFilter) }
            }
            base.sortedWith(
                compareByDescending<FarmTransaction> { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
                    .thenByDescending { it.id }
            )
        }
        val filteredFarmDailyLogs = remember(farmUnlinkedDailyLogs, activityFilter) {
            val base = when (activityFilter) {
                "ALL" -> farmUnlinkedDailyLogs
                else -> farmUnlinkedDailyLogs.filter { matchesPhaseFilter(it.activityType, false, activityFilter) }
            }
            base.sortedByDescending { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
        }
        val primaryCrop = farmActiveCrops.firstOrNull()

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = if (embeddedInTab) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedFarmId = null
                                validationBanner = null
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Farms",
                            tint = ForestPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Farms",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestPrimary
                        )
                    }
                    Text(
                        text = "Farm Detail",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { editingFarm = selectedFarm }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Farm", tint = ForestPrimary)
                        }
                        IconButton(onClick = { deletingFarm = selectedFarm }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Farm", tint = AbsentRed)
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
                contentPadding = PaddingValues(top = 4.dp, bottom = 48.dp)
            ) {
                // 2. Plot Profile Header Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = com.farm.hisab.ui.components.normalizePlotName(selectedFarm.name),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateInk,
                                    modifier = Modifier.weight(1f)
                                )
                                com.farm.hisab.ui.components.StatusPillTag(
                                    text = "Active",
                                    bgColor = PresentTint,
                                    textColor = PresentGreen
                                )
                            }
                            val areaLoc = listOf(selectedFarm.area, selectedFarm.location)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")
                            Text(
                                text = areaLoc.ifBlank { "Plot Metadata" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedInk
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (primaryCrop != null) {
                                    com.farm.hisab.ui.components.StatusPillTag(
                                        text = "${primaryCrop.cropName} (${primaryCrop.seasonName})",
                                        bgColor = AmberTint,
                                        textColor = TemporaryOrange,
                                        borderColor = HarvestAmber.copy(alpha = 0.45f)
                                    )
                                }
                                if (selectedFarm.tenure == "Shared") {
                                    com.farm.hisab.ui.components.StatusPillTag(
                                        text = "Shared ${selectedFarm.sharePercent}%",
                                        bgColor = ForestTint,
                                        textColor = ForestPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "+ Crop",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            editingCrop = null
                                            showCropDialog = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Net Profit & Activity Summary Card (Top Anchor)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = com.farm.hisab.ui.components.formatInr(netProfit),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.8).sp,
                                    color = if (netProfit >= 0) ForestPrimary else AbsentRed
                                )
                                Text(
                                    text = "Net Profit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MutedInk
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SubtleSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("Expense:", fontSize = 11.sp, color = MutedInk, maxLines = 1)
                                        Text(
                                            text = com.farm.hisab.ui.components.formatInr(netExpense),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SubtleSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("Revenue:", fontSize = 11.sp, color = MutedInk, maxLines = 1)
                                        Text(
                                            text = com.farm.hisab.ui.components.formatInr(netIncome),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PresentGreen,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SubtleSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${farmTxs.size + farmUnlinkedDailyLogs.size}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ForestPrimary,
                                            maxLines = 1
                                        )
                                        Text("Activities", fontSize = 11.sp, color = MutedInk, maxLines = 1)
                                    }
                                }
                            }

                            com.farm.hisab.ui.components.IncomeExpenseRatioBar(
                                income = netIncome,
                                expense = netExpense,
                                heightDp = 6
                            )
                        }
                    }
                }

                // 4. Quick Action & Filter Row (+ Log Activity | All | Tasks | Expenses)
                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Button(
                                onClick = {
                                    validationBanner = null
                                    editingActivityTx = null
                                    initialActivityName = if (farmActiveCrops.isEmpty()) "Land Preparation" else "Sowing"
                                    showExpenseDialog = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("+ Log Activity", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        items(
                            listOf(
                                "ALL" to "All",
                                "LAND_PREP" to "Land Prep",
                                "SOWING" to "Sowing",
                                "IRRIGATION" to "Irrigation",
                                "FERTILIZER" to "Fertilizer",
                                "SPRAYING" to "Spraying",
                                "WEEDING" to "Weeding",
                                "HARVESTING" to "Harvested"
                            )
                        ) { (key, label) ->
                            val active = activityFilter == key
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { activityFilter = key },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) ForestTint else CardSurface,
                                border = BorderStroke(1.dp, if (active) ForestPrimary else CardBorder)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ForestPrimary else SlateInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (validationBanner != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AbsentTint,
                            border = BorderStroke(1.dp, AbsentRed.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = validationBanner!!,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = AbsentRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Crops Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val strings = com.farm.hisab.LocalAppStrings.current
                        Text(
                            text = "${strings.activeCrops} (${farmActiveCrops.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SlateInk
                        )
                        if (farmArchivedCrops.isNotEmpty()) {
                            TextButton(onClick = { showArchivedCrops = !showArchivedCrops }) {
                                Text(
                                    if (showArchivedCrops) "Hide Archived" else "Archived (${farmArchivedCrops.size})",
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                if (farmActiveCrops.isEmpty()) {
                    item {
                        LedgerCard {
                            Text(
                                "No active crop on ${selectedFarm.name} yet. Tap '+ Crop' to add Sugarcane, Wheat, Paddy, Mustard, Potato, or Vegetables.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedInk
                            )
                        }
                    }
                } else {
                    items(farmActiveCrops, key = { it.id }) { crop ->
                        FarmCropDetailCard(
                            crop = crop,
                            onEdit = { editingCrop = crop; showCropDialog = true },
                            onToggleArchive = { viewModel.toggleArchiveCrop(crop) },
                            onDelete = { deletingCrop = crop }
                        )
                    }
                }

                if (showArchivedCrops && farmArchivedCrops.isNotEmpty()) {
                    items(farmArchivedCrops, key = { "arch_${it.id}" }) { crop ->
                        FarmCropDetailCard(
                            crop = crop,
                            onEdit = { editingCrop = crop; showCropDialog = true },
                            onToggleArchive = { viewModel.toggleArchiveCrop(crop) },
                            onDelete = { deletingCrop = crop }
                        )
                    }
                }

                // 5. Chronological Activity Log Nested Under 7 Core Operational Phases
                item {
                    Text(
                        text = "Activity Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                }

                if (sortedFarmTxs.isEmpty() && filteredFarmDailyLogs.isEmpty()) {
                    item {
                        LedgerCard {
                            Text(
                                text = "No activities logged yet. Tap '+ Log Activity' to record Land Preparation, Sowing, Irrigation, Fertilizer, Spraying, Weeding, or Harvesting.",
                                modifier = Modifier.padding(16.dp),
                                color = MutedInk
                            )
                        }
                    }
                } else {
                    val txByPhase = sortedFarmTxs.groupBy { resolveOperationalPhase(it) }
                    val logsByPhase = filteredFarmDailyLogs.groupBy { resolvePhaseForCategory(it.activityType, false) }
                    val allPhaseKeys = (txByPhase.keys + logsByPhase.keys).distinct()
                    val phaseGroups = allPhaseKeys
                        .map { phase ->
                            Triple(phase, txByPhase[phase].orEmpty(), logsByPhase[phase].orEmpty())
                        }
                        .sortedByDescending { (_, txs, logs) ->
                            val maxTx = txs.maxOfOrNull { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }.orEmpty()
                            val maxLog = logs.maxOfOrNull { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }.orEmpty()
                            maxOf(maxTx, maxLog)
                        }

                    itemsIndexed(phaseGroups, key = { _, e -> e.first }) { idx, (phaseName, phaseTxs, phaseLogs) ->
                        val isLast = idx == phaseGroups.lastIndex
                        val maxTxDate = phaseTxs.maxByOrNull { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }?.date.orEmpty()
                        val maxLogDate = phaseLogs.maxByOrNull { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }?.date.orEmpty()
                        val latestDateRaw = if (com.farm.hisab.ui.components.toIsoDateYyyyMmDd(maxLogDate) > com.farm.hisab.ui.components.toIsoDateYyyyMmDd(maxTxDate)) maxLogDate else maxTxDate
                        val itemCount = phaseTxs.size + phaseLogs.size
                        val shortDateLabel = remember(latestDateRaw) {
                            val parsed = com.farm.hisab.ui.components.parseAnyAppDate(latestDateRaw)
                            if (parsed != null) java.text.SimpleDateFormat("MMM dd", Locale.US).format(parsed)
                            else latestDateRaw
                        }
                        val (iconBg, phaseEmoji) = phaseIconAndBg(phaseName)
                        val phaseIncome = phaseTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
                        val phaseExpense = phaseTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                        val phaseNet = if (phaseName == "Harvesting" && phaseIncome > 0.0) phaseIncome else phaseExpense
                        val phaseIsIncome = phaseName == "Harvesting" && phaseIncome > 0.0

                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Left date column + connecting vertical timeline line
                            Column(
                                modifier = Modifier.width(54.dp).fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = shortDateLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MutedInk,
                                    maxLines = 1
                                )
                                if (!isLast) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .width(1.5.dp)
                                            .weight(1f)
                                            .background(CardBorder)
                                    )
                                }
                            }

                            // Nested Phase Card containing itemized inputs
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(iconBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = phaseEmoji, fontSize = 16.sp)
                                            }
                                            Column {
                                                Text(
                                                    text = phaseName,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SlateInk,
                                                    maxLines = 2
                                                )
                                                Text(
                                                    text = "$itemCount ${if (itemCount == 1) "item" else "items"}",
                                                    fontSize = 11.sp,
                                                    color = MutedInk
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (phaseNet > 0.0) {
                                                Text(
                                                    text = if (phaseIsIncome) "+${com.farm.hisab.ui.components.formatInr(phaseNet)}"
                                                    else com.farm.hisab.ui.components.formatInr(phaseNet),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (phaseIsIncome) PresentGreen else SlateInk
                                                )
                                            } else {
                                                com.farm.hisab.ui.components.StatusPillTag(
                                                    text = if (phaseLogs.isNotEmpty()) "Labour Log" else "No cost",
                                                    bgColor = SubtleSurface,
                                                    textColor = MutedInk
                                                )
                                            }
                                            Text(
                                                text = "+",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ForestPrimary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(ForestTint)
                                                    .clickable {
                                                        validationBanner = null
                                                        editingActivityTx = null
                                                        initialActivityName = phaseName
                                                        showExpenseDialog = true
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = CardBorder.copy(alpha = 0.65f), thickness = 0.8.dp)

                                    // Itemized inputs nested inside this phase (tap any item to view/edit/delete)
                                    phaseTxs.forEach { tx ->
                                        val isIncome = tx.type == "INCOME"
                                        val pending = (tx.totalAmount - tx.paidAmount).coerceAtLeast(0.0)
                                        val cropLabel = farmActiveCrops.plus(farmArchivedCrops)
                                            .find { it.id == tx.cropSeasonId }?.cropName
                                        val partyName = parties.find { it.id == tx.partyId }?.name
                                        val itemTitle = tx.category
                                            .removePrefix("$phaseName • ")
                                            .removePrefix("$phaseName - ")
                                            .ifBlank { tx.category }
                                        val metaLine = buildList {
                                            add(com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date))
                                            if (cropLabel != null) add(cropLabel)
                                            val q = tx.quantity ?: 0.0
                                            val r = tx.rate ?: 0.0
                                            if (q > 0.0 && r > 0.0) {
                                                add("${String.format(Locale.US, "%.1f", q)} qtl × ₹${r.toInt()}")
                                            }
                                            if (!partyName.isNullOrBlank()) add(partyName)
                                            if (tx.notes.isNotBlank()) add(tx.notes)
                                        }.joinToString(" • ")

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedActivityTx = tx }
                                                .background(SubtleSurface.copy(alpha = 0.55f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = itemTitle,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SlateInk,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = metaLine,
                                                    fontSize = 11.sp,
                                                    color = MutedInk,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                if (pending > 0.0) {
                                                    Text(
                                                        text = "Pending ${com.farm.hisab.ui.components.formatInr(pending)}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TemporaryOrange
                                                    )
                                                }
                                            }
                                            if (tx.totalAmount > 0.0) {
                                                Text(
                                                    text = if (isIncome) "+${com.farm.hisab.ui.components.formatInr(tx.totalAmount)}"
                                                    else com.farm.hisab.ui.components.formatInr(tx.totalAmount),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isIncome) PresentGreen else SlateInk,
                                                    maxLines = 1
                                                )
                                            } else {
                                                Text(
                                                    text = "No cost",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MutedInk
                                                )
                                            }
                                        }
                                    }

                                    // Daily wage worker logs tagged to this farm (when not already shown via linked transaction)
                                    phaseLogs.forEach { log ->
                                        val worker = workerById[log.workerId]
                                        val workerName = worker?.name ?: "Worker #${log.workerId}"
                                        val dayLabel = when {
                                            log.attendance >= 0.75 -> "Full Day"
                                            log.attendance > 0.0 -> "Half Day"
                                            else -> "Absent"
                                        }
                                        val estWage = if (worker != null && com.farm.hisab.isDailyWageWorker(worker)) {
                                            worker.rate * log.attendance
                                        } else {
                                            0.0
                                        }
                                        val itemTitle = if (log.activityType.isNotBlank()) {
                                            "${log.activityType} • $workerName"
                                        } else {
                                            "Daily Labour • $workerName"
                                        }
                                        val metaLine = buildList {
                                            add(com.farm.hisab.ui.components.formatDateDdMmYyyy(log.date))
                                            add(dayLabel)
                                            add("Daily Labour")
                                            if (log.notes.isNotBlank()) add(log.notes)
                                        }.joinToString(" • ")

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedLabourLog = log }
                                                .background(ForestTint.copy(alpha = 0.45f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = itemTitle,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SlateInk,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = metaLine,
                                                    fontSize = 11.sp,
                                                    color = MutedInk,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                if (estWage > 0.0) {
                                                    Text(
                                                        text = com.farm.hisab.ui.components.formatInr(estWage),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SlateInk,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "Wage",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = ForestPrimary
                                                    )
                                                } else {
                                                    Text(
                                                        text = dayLabel,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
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
                }
            }
        }

        selectedActivityTx?.let { tx ->
            val isIncome = tx.type == "INCOME"
            val pending = (tx.totalAmount - tx.paidAmount).coerceAtLeast(0.0)
            val cropName = farmActiveCrops.plus(farmArchivedCrops).find { it.id == tx.cropSeasonId }?.cropName
            AlertDialog(
                onDismissRequest = { selectedActivityTx = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(22.dp),
                title = {
                    Text(
                        text = if (cropName != null) "${tx.category} • $cropName" else tx.category,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = when {
                                tx.totalAmount <= 0.0 -> "No cost recorded"
                                isIncome -> "+${com.farm.hisab.ui.components.formatInr(tx.totalAmount)}"
                                else -> com.farm.hisab.ui.components.formatInr(tx.totalAmount)
                            },
                            fontSize = if (tx.totalAmount > 0.0) 24.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                tx.totalAmount <= 0.0 -> MutedInk
                                isIncome -> PresentGreen
                                else -> AbsentRed
                            }
                        )
                        Text(
                            text = "Date: ${com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateInk
                        )
                        if (tx.quantity != null && tx.rate != null && tx.quantity > 0.0) {
                            Text(
                                text = "Yield: ${String.format(Locale.US, "%.1f", tx.quantity)} qtl × ₹${tx.rate.toInt()}/qtl",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateInk
                            )
                        }
                        if (tx.notes.isNotBlank()) {
                            Text(
                                text = "Notes: ${tx.notes}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedInk
                            )
                        }
                        if (pending > 0.0) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.settleTransaction(tx)
                                    selectedActivityTx = null
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ForestPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Mark Paid (${com.farm.hisab.ui.components.formatInr(pending)})", color = ForestPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val linkedDailyLog = allDailyLogs.find { it.linkedTxId == tx.id.toLong() }
                                val linkedWorker = linkedDailyLog?.let { workerById[it.workerId] }
                                if (linkedDailyLog != null && linkedWorker != null) {
                                    editingDailyLog = linkedDailyLog
                                    selectedActivityTx = null
                                } else {
                                    editingActivityTx = tx
                                    selectedActivityTx = null
                                    showExpenseDialog = true
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ForestPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Activity", color = ForestPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedActivityTx = null }) {
                        Text("Close", fontWeight = FontWeight.Bold, color = ForestPrimary)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            deletingTx = tx
                            selectedActivityTx = null
                        }
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                }
            )
        }

        if (showCropDialog) {
            FarmCropSeasonDialog(
                initialCrop = editingCrop,
                farmId = selectedFarm.id,
                todayDate = todayDate,
                onDismiss = { showCropDialog = false; editingCrop = null },
                onSave = { crop ->
                    if (crop.id == 0) viewModel.saveCropSeason(crop) else viewModel.updateCropSeason(crop)
                    showCropDialog = false
                    editingCrop = null
                    validationBanner = null
                }
            )
        }

        if (showExpenseDialog) {
            FarmActivityDialog(
                initialActivity = editingActivityTx?.category ?: initialActivityName,
                initialTransaction = editingActivityTx,
                todayDate = todayDate,
                farm = selectedFarm,
                activeCrops = farmActiveCrops,
                categories = categories,
                parties = parties,
                onDismiss = {
                    showExpenseDialog = false
                    editingActivityTx = null
                },
                onSaveBatch = { txs, addedYieldQtl ->
                    txs.forEach { viewModel.saveTransaction(it) }
                    val cropId = txs.firstOrNull()?.cropSeasonId
                    if (addedYieldQtl > 0.0 && cropId != null && editingActivityTx == null) {
                        val crop = farmActiveCrops.find { it.id == cropId }
                        if (crop != null) {
                            viewModel.updateCropSeason(crop.copy(yieldQuintals = crop.yieldQuintals + addedYieldQtl))
                        }
                    }
                    showExpenseDialog = false
                    editingActivityTx = null
                }
            )
        }

        if (showSaleDialog) {
            FarmCropSaleDialog(
                todayDate = todayDate,
                farm = selectedFarm,
                activeCrops = farmActiveCrops,
                parties = parties,
                onDismiss = { showSaleDialog = false },
                onSave = { tx ->
                    viewModel.saveTransaction(tx)
                    showSaleDialog = false
                }
            )
        }

        selectedLabourLog?.let { log ->
            val worker = workerById[log.workerId]
            val workerName = worker?.name ?: "Worker #${log.workerId}"
            val dayLabel = when {
                log.attendance >= 0.75 -> "Full Day"
                log.attendance > 0.0 -> "Half Day"
                else -> "Absent"
            }
            val estWage = if (worker != null && com.farm.hisab.isDailyWageWorker(worker)) {
                worker.rate * log.attendance
            } else {
                0.0
            }
            AlertDialog(
                onDismissRequest = { selectedLabourLog = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(22.dp),
                title = {
                    Text(
                        text = if (log.activityType.isNotBlank()) "${log.activityType} • $workerName" else "Daily Labour • $workerName",
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Date: ${com.farm.hisab.ui.components.formatDateDdMmYyyy(log.date)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk
                        )
                        Text(
                            text = "Attendance: $dayLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateInk
                        )
                        if (estWage > 0.0) {
                            Text(
                                text = "Daily Wage: ${com.farm.hisab.ui.components.formatInr(estWage)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = ForestPrimary
                            )
                        }
                        if (log.advancePaid > 0.0) {
                            Text(
                                text = "Advance Paid: ${com.farm.hisab.ui.components.formatInr(log.advancePaid)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedInk
                            )
                        }
                        if (log.notes.isNotBlank()) {
                            Text(
                                text = "Notes: ${log.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateInk
                            )
                        }
                        if (worker != null) {
                            OutlinedButton(
                                onClick = {
                                    editingDailyLog = log
                                    selectedLabourLog = null
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ForestPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Activity", color = ForestPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedLabourLog = null }) {
                        Text("Close", fontWeight = FontWeight.Bold, color = ForestPrimary)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            deletingDailyLog = log
                            selectedLabourLog = null
                        }
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold, color = AbsentRed)
                    }
                }
            )
        }

        editingDailyLog?.let { log ->
            val worker = workerById[log.workerId]
            if (worker != null) {
                LogDailyWorkDialog(
                    worker = worker,
                    initialLog = log,
                    defaultDate = log.date,
                    farms = farms,
                    onDismiss = { editingDailyLog = null },
                    onSave = { newDate, attendance, advancePaid, farmId, activityType, notes ->
                        viewModel.saveDailyWageLog(
                            oldDate = log.date,
                            date = newDate,
                            worker = worker,
                            attendance = attendance,
                            advancePaid = advancePaid,
                            farmId = farmId,
                            activityType = activityType,
                            notes = notes,
                            existingLinkedTxId = log.linkedTxId
                        )
                        editingDailyLog = null
                    },
                    onDelete = {
                        editingDailyLog = null
                        deletingDailyLog = log
                    }
                )
            }
        }

        deletingDailyLog?.let { log ->
            val workerName = workerById[log.workerId]?.name ?: "Worker #${log.workerId}"
            AlertDialog(
                onDismissRequest = { deletingDailyLog = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(22.dp),
                title = { Text("Delete Labour Activity?", fontWeight = FontWeight.Bold, color = AbsentRed) },
                text = {
                    Text(
                        "Delete ${log.activityType.ifBlank { "Daily Labour" }} for $workerName (${com.farm.hisab.ui.components.formatDateDdMmYyyy(log.date)})?\n\nWarning: This will also delete the activity from the Permanent Labour (Daily) section.",
                        color = SlateInk
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteDailyLog(log)
                            deletingDailyLog = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed, contentColor = Color.White),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { deletingDailyLog = null }) { Text("Cancel") }
                }
            )
        }

        if (deletingCrop != null) {
            AlertDialog(
                onDismissRequest = { deletingCrop = null },
                containerColor = CardSurface,
                title = { Text("Delete Crop?", fontWeight = FontWeight.Bold, color = AbsentRed) },
                text = { Text("Remove ${deletingCrop!!.cropName} (${deletingCrop!!.seasonName}) from ${selectedFarm.name}?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteCropSeason(deletingCrop!!)
                            deletingCrop = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { deletingCrop = null }) { Text("Cancel") } }
            )
        }

        if (deletingTx != null) {
            val targetTx = deletingTx!!
            val linkedDailyLog = allDailyLogs.find { it.linkedTxId == targetTx.id.toLong() }
            val linkedGroupEntry = groupLabourEntries.find { it.linkedTxId == targetTx.id.toLong() }
            val warningSuffix = when {
                linkedDailyLog != null -> "\n\nWarning: This will also delete the activity from the Permanent Labour (Daily) section."
                linkedGroupEntry != null -> "\n\nWarning: This will also delete the activity from the Farm Labour (Group Wages) section."
                else -> ""
            }
            AlertDialog(
                onDismissRequest = { deletingTx = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(22.dp),
                title = { Text("Delete Entry?", fontWeight = FontWeight.Bold, color = AbsentRed) },
                text = { Text("Delete ${targetTx.category} (₹${targetTx.totalAmount.toInt()}) permanently?$warningSuffix", color = SlateInk) },
                confirmButton = {
                    Button(
                        onClick = {
                            when {
                                linkedDailyLog != null -> viewModel.deleteDailyLog(linkedDailyLog)
                                linkedGroupEntry != null -> viewModel.deleteGroupLabourEntry(linkedGroupEntry)
                                else -> viewModel.deleteTransaction(targetTx)
                            }
                            deletingTx = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed, contentColor = Color.White),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { deletingTx = null }) { Text("Cancel") } }
            )
        }

        if (editingFarm != null) {
            AddFarmPlotDialog(
                initialFarm = editingFarm,
                onDismiss = { editingFarm = null },
                onSave = { updated ->
                    viewModel.saveFarm(updated)
                    editingFarm = null
                }
            )
        }

        if (deletingFarm != null) {
            AlertDialog(
                onDismissRequest = { deletingFarm = null },
                containerColor = CardSurface,
                shape = RoundedCornerShape(22.dp),
                title = { Text("Delete Farm?", fontWeight = FontWeight.Bold, color = AbsentRed) },
                text = {
                    Text(
                        "Delete '${deletingFarm!!.name}'? Linked transactions and logs will remain safely in your history.",
                        color = SlateInk
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = deletingFarm!!
                            deletingFarm = null
                            selectedFarmId = null
                            validationBanner = null
                            viewModel.deleteFarm(target)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed, contentColor = Color.White),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { deletingFarm = null }) { Text("Cancel") }
                }
            )
        }
        return
    }

    FarmsListContent(
        farms = farms,
        transactions = transactions,
        activeCrops = activeCrops,
        embeddedInTab = embeddedInTab,
        externalAddFarmTrigger = externalAddFarmTrigger,
        shareAdjustedAmount = { amt, farm -> viewModel.shareAdjustedAmount(amt, farm) },
        onSelectFarm = { selectedFarmId = it },
        onSaveFarm = { viewModel.saveFarm(it) },
        onDeleteFarm = { viewModel.deleteFarm(it) },
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmsListContent(
    farms: List<FarmPlot>,
    transactions: List<FarmTransaction>,
    activeCrops: List<CropSeason>,
    embeddedInTab: Boolean = false,
    externalAddFarmTrigger: Int = 0,
    shareAdjustedAmount: (Double, FarmPlot) -> Double = { amt, _ -> amt },
    onSelectFarm: (Int) -> Unit = {},
    onSaveFarm: (FarmPlot) -> Unit = {},
    onDeleteFarm: (FarmPlot) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var showAddFarmDialog by remember { mutableStateOf(false) }
    LaunchedEffect(externalAddFarmTrigger) {
        if (externalAddFarmTrigger > 0) showAddFarmDialog = true
    }
    var editingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    var deletingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    val farmRows = remember(farms) { farms.withIndex().toList().chunked(2) }

    // Main Farms List (Visual Farm Cards)
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = if (embeddedInTab) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (!embeddedInTab) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SlateInk)
                        }
                    },
                    title = { Text("Farms & Plots", fontWeight = FontWeight.Bold, color = SlateInk) }
                )
            }
        },
        floatingActionButton = {
            if (!embeddedInTab) {
                FloatingActionButton(
                    onClick = { showAddFarmDialog = true },
                    containerColor = ForestPrimary,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Farm")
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
            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
        ) {
            if (farms.isEmpty()) {
                item {
                    LedgerCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Landscape, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(36.dp))
                            Text("No farm plots added yet", fontWeight = FontWeight.Bold, color = SlateInk)
                            Text("Tap '+' to add your first farm or khet.", color = MutedInk, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                items(farmRows) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (index, farm) ->
                            val farmTxs = transactions.filter { it.farmId == farm.id }
                            val rawIncome = farmTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
                            val rawExpense = farmTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                            val profit = shareAdjustedAmount(rawIncome - rawExpense, farm)
                            val linkedCrops = activeCrops.filter { it.farmId == farm.id }
                            val primaryCrop = linkedCrops.firstOrNull()
                            val totalYield = linkedCrops.sumOf { it.yieldQuintals }
                            val stageLabel = when {
                                primaryCrop == null -> "Idle"
                                primaryCrop.yieldQuintals > 0.0 -> "Harvesting"
                                primaryCrop.sowingDate.isNotBlank() -> {
                                    val days = SmartAlertsEngine.calculateCropDays(primaryCrop.sowingDate)
                                    when {
                                        days != null && days >= 90 -> "Harvesting"
                                        days != null && days <= 25 -> "Sowing"
                                        else -> "Growing"
                                    }
                                }
                                else -> "Active"
                            }
                            com.farm.hisab.ui.components.CompactFarmPlotCard(
                                index = index + 1,
                                farm = farm,
                                cropName = primaryCrop?.cropName,
                                netProfit = profit,
                                yieldQuintals = totalYield,
                                stageLabel = stageLabel,
                                onClick = { onSelectFarm(farm.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showAddFarmDialog || editingFarm != null) {
        AddFarmPlotDialog(
            initialFarm = editingFarm,
            onDismiss = { showAddFarmDialog = false; editingFarm = null },
            onSave = { farm ->
                onSaveFarm(farm)
                showAddFarmDialog = false
                editingFarm = null
            }
        )
    }

    if (deletingFarm != null) {
        AlertDialog(
            onDismissRequest = { deletingFarm = null },
            containerColor = CardSurface,
            title = { Text("Delete Farm?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = { Text("Delete '${deletingFarm!!.name}'? Linked transactions will remain in history.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFarm(deletingFarm!!)
                        deletingFarm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingFarm = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FarmCropDetailCard(
    crop: CropSeason,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val (_, tint) = cropVectorAndColor(crop.cropName)
    val dayCount = remember(crop.sowingDate) { SmartAlertsEngine.calculateCropDays(crop.sowingDate) }
    LedgerCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                CropVectorIcon(cropName = crop.cropName, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${crop.cropName} • ${crop.seasonName}",
                        fontWeight = FontWeight.Bold,
                        color = SlateInk,
                        maxLines = 2,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (dayCount != null && !crop.isArchived) {
                        Surface(shape = RoundedCornerShape(6.dp), color = ForestTint) {
                            Text(
                                text = "Day $dayCount",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ForestPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                val strings = com.farm.hisab.LocalAppStrings.current
                val currentLang = LanguagePrefs.getLanguage(androidx.compose.ui.platform.LocalContext.current)
                val meta = buildList {
                    if (crop.sowingDate.isNotBlank()) add("${strings.sownLabel}: ${com.farm.hisab.ui.components.formatDateDdMmYyyy(crop.sowingDate)}")
                    if (crop.harvestDate.isNotBlank()) add("${strings.harvestLabel}: ${com.farm.hisab.ui.components.formatDateDdMmYyyy(crop.harvestDate)}")
                    if (crop.yieldQuintals > 0.0) add("Yield: ${crop.yieldQuintals} qtl")
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                }
                if (dayCount != null && !crop.isArchived) {
                    val nextMilestone = remember(crop.cropName, dayCount) {
                        CropCycleTemplates.templateForCrop(crop.cropName)
                            ?.milestones
                            ?.firstOrNull { it.day >= dayCount }
                    }
                    if (nextMilestone != null) {
                        val daysLeft = (nextMilestone.day - dayCount).coerceAtLeast(0)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (daysLeft <= 1) AmberTint else ForestTint,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "${strings.nextCare}: Day ${nextMilestone.day} — ${nextMilestone.localizedAction(currentLang)}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (daysLeft <= 1) HarvestAmber else ForestPrimary
                            )
                        }
                    }
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Crop", tint = ForestPrimary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onToggleArchive, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (crop.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                        contentDescription = "Archive",
                        tint = MutedInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Crop", tint = AbsentRed, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun AddFarmPlotDialog(
    initialFarm: FarmPlot?,
    onDismiss: () -> Unit,
    onSave: (FarmPlot) -> Unit
) {
    val existingParts = (initialFarm?.area ?: "").trim().split(" ", limit = 2)
    var name by remember { mutableStateOf(initialFarm?.name ?: "") }
    var areaNumber by remember { mutableStateOf(existingParts.firstOrNull().orEmpty()) }
    var areaUnit by remember { mutableStateOf(existingParts.getOrNull(1)?.ifBlank { "Bigha" } ?: "Bigha") }
    var tenure by remember { mutableStateOf(initialFarm?.tenure ?: "Owned") }
    var sharePercentText by remember { mutableStateOf((initialFarm?.sharePercent ?: 50).toString()) }
    var location by remember { mutableStateOf(initialFarm?.location ?: "") }

    com.farm.hisab.ui.components.FarmCardFormDialog(
        title = if (initialFarm == null) "Add Farm / Plot" else "Edit Farm / Plot",
        subtitle = "Enter plot name, land size & ownership details",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = "Save Farm",
        confirmEnabled = name.isNotBlank(),
        confirmColor = ForestPrimary,
        onConfirm = {
            if (name.isNotBlank()) {
                val areaText = if (areaNumber.isNotBlank()) "${areaNumber.trim()} $areaUnit" else ""
                val pct = if (tenure == "Shared") (sharePercentText.toIntOrNull() ?: 50).coerceIn(1, 100) else 100
                onSave(
                    FarmPlot(
                        id = initialFarm?.id ?: 0,
                        name = name.trim(),
                        area = areaText,
                        location = location.trim(),
                        tenure = tenure,
                        sharePercent = pct
                    )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Farm Name (e.g. Railway Line 4)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = areaNumber,
                        onValueChange = { areaNumber = it },
                        label = { Text("Size") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    LazyRow(
                        modifier = Modifier.weight(1.4f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listOf("Bigha", "Acre", "Hectare")) { unit ->
                            FilterChip(selected = areaUnit == unit, onClick = { areaUnit = unit }, label = { Text(unit) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Owned", "Leased", "Shared").forEach { t ->
                        FilterChip(selected = tenure == t, onClick = { tenure = t }, label = { Text(t) })
                    }
                }
                if (tenure == "Shared") {
                    OutlinedTextField(
                        value = sharePercentText,
                        onValueChange = { sharePercentText = it },
                        label = { Text("Your Share % (e.g. 50 or 33)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location / Village (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
    }
}

@Composable
private fun FarmCropSeasonDialog(
    initialCrop: CropSeason?,
    farmId: Int,
    todayDate: String,
    onDismiss: () -> Unit,
    onSave: (CropSeason) -> Unit
) {
    val quickCrops = listOf("Sugarcane", "Wheat", "Paddy / Rice", "Mustard", "Potato", "Vegetables")
    var cropName by remember { mutableStateOf(initialCrop?.cropName ?: "Sugarcane") }
    var seasonName by remember { mutableStateOf(initialCrop?.seasonName ?: "2026") }
    var sowingDate by remember { mutableStateOf(initialCrop?.sowingDate?.ifBlank { todayDate } ?: todayDate) }
    var harvestDate by remember { mutableStateOf(initialCrop?.harvestDate ?: "") }
    var yieldText by remember {
        mutableStateOf(if ((initialCrop?.yieldQuintals ?: 0.0) > 0.0) initialCrop!!.yieldQuintals.toString() else "")
    }

    com.farm.hisab.ui.components.FarmCardFormDialog(
        title = if (initialCrop == null) "Add Crop to Farm" else "Edit Crop",
        subtitle = "Select crop, sowing date & optional yield target",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = "Save Crop",
        confirmEnabled = cropName.isNotBlank(),
        confirmColor = ForestPrimary,
        onConfirm = {
            if (cropName.isNotBlank()) {
                onSave(
                    CropSeason(
                        id = initialCrop?.id ?: 0,
                        cropName = cropName.trim(),
                        seasonName = seasonName.trim().ifBlank { "2026" },
                        farmId = farmId,
                        sowingDate = sowingDate.trim(),
                        harvestDate = harvestDate.trim(),
                        isArchived = initialCrop?.isArchived ?: false,
                        yieldQuintals = yieldText.toDoubleOrNull() ?: 0.0
                    )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickCrops) { c ->
                        FilterChip(selected = cropName == c, onClick = { cropName = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = { Text("Crop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = seasonName,
                    onValueChange = { seasonName = it },
                    label = { Text("Crop Year / Cycle (e.g. 2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MiniCalendarDateField(
                    value = sowingDate,
                    onDateSelected = { sowingDate = it },
                    label = "Sowing Date"
                )
                MiniCalendarDateField(
                    value = harvestDate,
                    onDateSelected = { harvestDate = it },
                    label = "Expected Harvest Date (optional)"
                )
                OutlinedTextField(
                    value = yieldText,
                    onValueChange = { yieldText = it },
                    label = { Text("Harvest Yield in Quintals (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
    }
}

private val CORE_OPERATIONAL_PHASES = listOf(
    "Land Preparation",
    "Sowing",
    "Irrigation",
    "Fertilizer",
    "Spraying",
    "Weeding",
    "Harvesting"
)

private fun resolvePhaseForCategory(category: String, isIncome: Boolean = false): String {
    val c = category.lowercase()
    return when {
        isIncome || c.contains("harvest") || c.contains("mandi") || c.contains("sale") -> "Harvesting"
        c.contains("land") || c.contains("plough") || c.contains("rotav") || c.contains("level") || c.contains("tract") -> "Land Preparation"
        c.contains("sow") || c.contains("seed") -> "Sowing"
        c.contains("irrig") || c.contains("water") || c.contains("tube well") || c.contains("tubewell") -> "Irrigation"
        c.contains("fert") || c.contains("urea") || c.contains("dap") -> "Fertilizer"
        c.contains("spray") || c.contains("pest") || c.contains("fung") || c.contains("insect") -> "Spraying"
        c.contains("weed") -> "Weeding"
        else -> "General Work"
    }
}

private fun matchesPhaseFilter(category: String, isIncome: Boolean, filter: String): Boolean {
    val c = category.lowercase()
    return when (filter) {
        "LAND_PREP" -> c.contains("land") || c.contains("plough") || c.contains("rotav") || c.contains("level") || c.contains("tract")
        "SOWING" -> c.contains("sow") || c.contains("seed")
        "IRRIGATION" -> c.contains("irrig") || c.contains("water") || c.contains("tube well") || c.contains("tubewell")
        "FERTILIZER" -> c.contains("fert") || c.contains("urea") || c.contains("dap")
        "SPRAYING" -> c.contains("spray") || c.contains("pest") || c.contains("fung") || c.contains("insect")
        "WEEDING" -> c.contains("weed")
        "HARVESTING" -> isIncome || c.contains("harvest") || c.contains("mandi") || c.contains("sale")
        else -> true
    }
}

private fun resolveOperationalPhase(tx: FarmTransaction): String =
    resolvePhaseForCategory(tx.category, tx.type == "INCOME")

@Composable
private fun phaseIconAndBg(phaseName: String): Pair<Color, String> = when (phaseName) {
    "Harvesting" -> PresentTint to "🌾"
    "Spraying" -> AbsentTint to "🧴"
    "Fertilizer" -> AmberTint to "🧪"
    "Irrigation" -> ForestTint to "💧"
    "Sowing" -> ForestTint to "🌱"
    "Weeding" -> PresentTint to "🌿"
    "Land Preparation" -> SubtleSurface to "🚜"
    else -> ForestTint to "🛠️"
}

@Composable
private fun FarmActivityDialog(
    initialActivity: String = "Sowing",
    initialTransaction: FarmTransaction? = null,
    todayDate: String,
    farm: FarmPlot,
    activeCrops: List<CropSeason>,
    categories: List<ExpenseCategory>,
    parties: List<Party>,
    onDismiss: () -> Unit,
    onSaveBatch: (List<FarmTransaction>, Double) -> Unit
) {
    val isEditing = initialTransaction != null
    val activityOptions = remember(categories) {
        val core = listOf(
            "Land Preparation",
            "Ploughing",
            "Rotavator",
            "Levelling",
            "Sowing",
            "Seed",
            "Fertilizer",
            "Irrigation",
            "Spraying",
            "Weeding",
            "Tractor",
            "Labour",
            "Transport",
            "Harvesting",
            "+ Custom"
        )
        (core + categories.map { it.name }).distinct()
    }
    var selectedCropId by remember {
        mutableStateOf<Int?>(
            initialTransaction?.cropSeasonId?.takeIf { id -> activeCrops.any { it.id == id } }
                ?: activeCrops.firstOrNull()?.id
        )
    }
    val initialInList = activityOptions.contains(initialActivity)
    var activity by remember { mutableStateOf(if (initialInList) initialActivity else "+ Custom") }
    var customActivityName by remember { mutableStateOf(if (initialInList) "" else initialActivity) }
    val isCustom = activity == "+ Custom"
    val effectiveActivityName = if (isCustom) customActivityName.trim() else activity
    val isHarvest = effectiveActivityName.equals("Harvesting", ignoreCase = true) || initialTransaction?.type == "INCOME"

    // Multi-activity batch queue (e.g. Seed + Fertilizer + Tractor + Labour on same Sowing day)
    var queuedItems by remember { mutableStateOf<List<Triple<String, Double, String>>>(emptyList()) }

    var amountText by remember {
        mutableStateOf(
            initialTransaction?.let {
                if (it.totalAmount % 1.0 == 0.0) it.totalAmount.toInt().toString() else it.totalAmount.toString()
            }.orEmpty()
        )
    }
    var yieldQtyText by remember { mutableStateOf(initialTransaction?.quantity?.let { it.toString() }.orEmpty()) }
    var ratePerQtlText by remember {
        mutableStateOf(
            initialTransaction?.rate?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var isPaid by remember { mutableStateOf(initialTransaction?.paymentStatus?.let { it == "PAID" } ?: true) }
    var selectedPartyId by remember { mutableStateOf<Int?>(initialTransaction?.partyId) }
    var date by remember { mutableStateOf(initialTransaction?.date ?: todayDate) }
    var notes by remember { mutableStateOf(initialTransaction?.notes.orEmpty()) }

    val yieldVal = yieldQtyText.toDoubleOrNull() ?: 0.0
    val rateVal = ratePerQtlText.toDoubleOrNull() ?: 0.0
    val computedHarvestTotal = yieldVal * rateVal
    val effectiveTotal = if (isHarvest) {
        if (computedHarvestTotal > 0.0) computedHarvestTotal else (amountText.toDoubleOrNull() ?: 0.0)
    } else {
        amountText.toDoubleOrNull() ?: 0.0
    }
    val queuedSum = queuedItems.sumOf { it.second }
    val canAddCurrent = !isHarvest && effectiveActivityName.isNotBlank() && effectiveTotal >= 0.0
    val totalBatchAmount = queuedSum + (if (canAddCurrent) effectiveTotal else 0.0)
    val totalBatchCount = queuedItems.size + (if (canAddCurrent || (isHarvest && effectiveActivityName.isNotBlank())) 1 else 0)

    val saveLabel = when {
        isEditing -> "Update Activity"
        isHarvest && queuedItems.isEmpty() -> "Save Harvest"
        totalBatchCount > 1 && totalBatchAmount > 0.0 -> "Save $totalBatchCount (${com.farm.hisab.ui.components.formatInr(totalBatchAmount)})"
        totalBatchCount > 1 -> "Save $totalBatchCount Activities"
        else -> "Save Activity"
    }

    com.farm.hisab.ui.components.FarmCardFormDialog(
        title = when {
            isEditing -> "Edit Activity"
            isHarvest -> "Harvest & Yield Income"
            else -> "Log Farm Activities"
        },
        subtitle = com.farm.hisab.ui.components.normalizePlotName(farm.name),
        titleColor = if (isHarvest) PresentGreen else ForestPrimary,
        onDismiss = onDismiss,
        confirmText = saveLabel,
        confirmEnabled = totalBatchCount > 0,
        confirmColor = if (isHarvest) PresentGreen else ForestPrimary,
        onConfirm = {
            val txList = mutableListOf<FarmTransaction>()
            queuedItems.forEach { (itemName, itemAmt, itemNote) ->
                txList.add(
                    FarmTransaction(
                        type = "EXPENSE",
                        category = itemName,
                        totalAmount = itemAmt,
                        paidAmount = if (isPaid) itemAmt else 0.0,
                        paymentStatus = if (isPaid || itemAmt <= 0.0) "PAID" else "PENDING",
                        farmId = farm.id,
                        cropSeasonId = selectedCropId,
                        partyId = selectedPartyId,
                        date = date,
                        notes = itemNote
                    )
                )
            }
            if (isHarvest) {
                txList.add(
                    FarmTransaction(
                        id = initialTransaction?.id ?: 0,
                        type = "INCOME",
                        category = effectiveActivityName.ifBlank { "Harvesting" },
                        totalAmount = effectiveTotal.coerceAtLeast(0.0),
                        paidAmount = if (isPaid) effectiveTotal.coerceAtLeast(0.0) else 0.0,
                        paymentStatus = if (isPaid || effectiveTotal <= 0.0) "PAID" else "PENDING",
                        farmId = farm.id,
                        cropSeasonId = selectedCropId,
                        partyId = selectedPartyId,
                        quantity = if (yieldVal > 0.0) yieldVal else null,
                        rate = if (rateVal > 0.0) rateVal else null,
                        date = date,
                        notes = notes.trim()
                    )
                )
            } else if (canAddCurrent) {
                txList.add(
                    FarmTransaction(
                        id = initialTransaction?.id ?: 0,
                        type = "EXPENSE",
                        category = effectiveActivityName,
                        totalAmount = effectiveTotal.coerceAtLeast(0.0),
                        paidAmount = if (isPaid) effectiveTotal.coerceAtLeast(0.0) else 0.0,
                        paymentStatus = if (isPaid || effectiveTotal <= 0.0) "PAID" else "PENDING",
                        farmId = farm.id,
                        cropSeasonId = selectedCropId,
                        partyId = selectedPartyId,
                        date = date,
                        notes = notes.trim()
                    )
                )
            }
            if (txList.isNotEmpty()) {
                onSaveBatch(txList, if (isHarvest) yieldVal else 0.0)
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Text("1. Crop (optional for Land Prep)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCropId == null,
                            onClick = { selectedCropId = null },
                            label = { Text("No Crop / Land Prep") }
                        )
                    }
                    items(activeCrops) { crop ->
                        FilterChip(
                            selected = selectedCropId == crop.id,
                            onClick = { selectedCropId = crop.id },
                            label = { Text(crop.cropName) }
                        )
                    }
                }
                if (activeCrops.isEmpty()) {
                    Text(
                        text = "No crop added yet — you can log Land Preparation or other plot work without a crop.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                }

                // Queued same-day activities preview (e.g. Seed + Fertilizer + Tractor + Labour)
                if (queuedItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ForestTint,
                        border = BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Added for this day (${queuedItems.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestPrimary
                                )
                                Text(
                                    text = com.farm.hisab.ui.components.formatInr(queuedSum),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ForestPrimary
                                )
                            }
                            queuedItems.forEachIndexed { idx, (name, amt, note) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (note.isNotBlank()) "$name ($note)" else name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (amt > 0.0) com.farm.hisab.ui.components.formatInr(amt) else "No cost",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (amt > 0.0) AbsentRed else MutedInk
                                        )
                                        Text(
                                            text = "×",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MutedInk,
                                            modifier = Modifier
                                                .clickable {
                                                    queuedItems = queuedItems.toMutableList().also { it.removeAt(idx) }
                                                }
                                                .padding(horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text("2. Select Activity", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activityOptions) { act ->
                        FilterChip(
                            selected = activity == act,
                            onClick = { activity = act },
                            label = {
                                Text(
                                    text = act,
                                    fontWeight = if (act == "Harvesting" || act == "+ Custom") FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                if (isCustom) {
                    OutlinedTextField(
                        value = customActivityName,
                        onValueChange = { customActivityName = it },
                        label = { Text("Type Activity Name (e.g. Fencing, Mulching)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isHarvest) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PresentTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Harvest Income from Yield", style = MaterialTheme.typography.labelSmall, color = PresentGreen, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Total: ${com.farm.hisab.ui.components.formatInr(effectiveTotal)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PresentGreen
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yieldQtyText,
                            onValueChange = { yieldQtyText = it },
                            label = { Text("Yield (qtl)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ratePerQtlText,
                            onValueChange = { ratePerQtlText = it },
                            label = { Text("Rate ₹/qtl") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("${effectiveActivityName.ifBlank { "Activity" }} Expense (₹, optional)") },
                        placeholder = { Text("Leave blank for no cost (₹0)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (e.g. 2 bags Urea, seed variety)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!isEditing) {
                        OutlinedButton(
                            onClick = {
                                if (canAddCurrent) {
                                    queuedItems = queuedItems + Triple(effectiveActivityName, effectiveTotal, notes.trim())
                                    amountText = ""
                                    notes = ""
                                    customActivityName = ""
                                }
                            },
                            enabled = canAddCurrent,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (canAddCurrent) ForestPrimary else CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (canAddCurrent) ForestPrimary else MutedInk)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Add More Activity (Same Day)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (canAddCurrent) ForestPrimary else MutedInk
                            )
                        }
                    }
                }

                if (isHarvest || effectiveTotal > 0.0 || queuedSum > 0.0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isPaid, onClick = { isPaid = true }, label = { Text("Paid") })
                        FilterChip(selected = !isPaid, onClick = { isPaid = false }, label = { Text("Pending / Udhaar") })
                    }
                }

                if (parties.isNotEmpty()) {
                    Text(if (isHarvest) "Buyer / Mandi (optional)" else "Shop / Person (optional)", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = selectedPartyId == null, onClick = { selectedPartyId = null }, label = { Text("None") })
                        }
                        items(parties) { p ->
                            FilterChip(selected = selectedPartyId == p.id, onClick = { selectedPartyId = p.id }, label = { Text(p.name) })
                        }
                    }
                }

                MiniCalendarDateField(
                    value = date,
                    onDateSelected = { date = it },
                    label = "Activity Date"
                )

                if (isHarvest) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (e.g. Mandi slip, quality)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
    }
}

@Composable
private fun FarmExpenseDialog(
    todayDate: String,
    farm: FarmPlot,
    activeCrops: List<CropSeason>,
    categories: List<ExpenseCategory>,
    parties: List<Party>,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction) -> Unit
) {
    val plotCategories = remember(categories) {
        val base = listOf("Seed", "Fertilizer", "Pesticide", "Irrigation", "Harvesting Cost", "Labour")
        (base + categories.map { it.name }).distinct()
    }
    var selectedCropId by remember { mutableStateOf(activeCrops.firstOrNull()?.id) }
    var category by remember { mutableStateOf(plotCategories.first()) }
    var amountText by remember { mutableStateOf("") }
    var isPaid by remember { mutableStateOf(true) }
    var selectedPartyId by remember { mutableStateOf<Int?>(null) }
    var date by remember { mutableStateOf(todayDate) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Plot Expense • ${farm.name}", fontWeight = FontWeight.Bold, color = AbsentRed) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Active Crop", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeCrops) { crop ->
                        FilterChip(
                            selected = selectedCropId == crop.id,
                            onClick = { selectedCropId = crop.id },
                            label = { Text(crop.cropName) }
                        )
                    }
                }
                Text("Expense Category", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(plotCategories) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isPaid, onClick = { isPaid = true }, label = { Text("Paid") })
                    FilterChip(selected = !isPaid, onClick = { isPaid = false }, label = { Text("Pending / Udhaar") })
                }
                if (parties.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = selectedPartyId == null, onClick = { selectedPartyId = null }, label = { Text("No Party") })
                        }
                        items(parties) { p ->
                            FilterChip(selected = selectedPartyId == p.id, onClick = { selectedPartyId = p.id }, label = { Text(p.name) })
                        }
                    }
                }
                MiniCalendarDateField(value = date, onDateSelected = { date = it }, label = "Date")
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0.0) {
                        onSave(
                            FarmTransaction(
                                date = date.trim(),
                                type = "EXPENSE",
                                farmId = farm.id,
                                cropSeasonId = selectedCropId,
                                partyId = selectedPartyId,
                                category = category,
                                totalAmount = amount,
                                paidAmount = if (isPaid) amount else 0.0,
                                paymentStatus = if (isPaid) "PAID" else "PENDING",
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
            ) { Text("Save Expense") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FarmCropSaleDialog(
    todayDate: String,
    farm: FarmPlot,
    activeCrops: List<CropSeason>,
    parties: List<Party>,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction) -> Unit
) {
    var selectedCropId by remember { mutableStateOf(activeCrops.firstOrNull()?.id) }
    var qtyText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var isPaid by remember { mutableStateOf(true) }
    var selectedPartyId by remember { mutableStateOf<Int?>(null) }
    var date by remember { mutableStateOf(todayDate) }
    var notes by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val totalRevenue = qty * rate

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Record Crop Sale • ${farm.name}", fontWeight = FontWeight.Bold, color = PresentGreen) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Crop Sold", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeCrops) { crop ->
                        FilterChip(
                            selected = selectedCropId == crop.id,
                            onClick = { selectedCropId = crop.id },
                            label = { Text(crop.cropName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qty (Quintals)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Rate ₹/qtl") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PresentTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total Revenue: ₹${totalRevenue.toInt()}",
                        modifier = Modifier.padding(10.dp),
                        fontWeight = FontWeight.Bold,
                        color = PresentGreen
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isPaid, onClick = { isPaid = true }, label = { Text("Paid") })
                    FilterChip(selected = !isPaid, onClick = { isPaid = false }, label = { Text("Pending / Udhaar") })
                }
                if (parties.isNotEmpty()) {
                    Text("Mandi Buyer / Party", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = selectedPartyId == null, onClick = { selectedPartyId = null }, label = { Text("Cash / Direct") })
                        }
                        items(parties) { p ->
                            FilterChip(selected = selectedPartyId == p.id, onClick = { selectedPartyId = p.id }, label = { Text(p.name) })
                        }
                    }
                }
                MiniCalendarDateField(value = date, onDateSelected = { date = it }, label = "Sale Date")
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (totalRevenue > 0.0) {
                        onSave(
                            FarmTransaction(
                                date = date.trim(),
                                type = "INCOME",
                                farmId = farm.id,
                                cropSeasonId = selectedCropId,
                                partyId = selectedPartyId,
                                category = "Crop Sale",
                                quantity = qty,
                                rate = rate,
                                totalAmount = totalRevenue,
                                paidAmount = if (isPaid) totalRevenue else 0.0,
                                paymentStatus = if (isPaid) "PAID" else "PENDING",
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PresentGreen)
            ) { Text("Save Sale") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

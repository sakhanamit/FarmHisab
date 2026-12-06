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

    var selectedFarmId by remember(initialFarmId) { mutableStateOf(initialFarmId) }
    var showAddFarmDialog by remember { mutableStateOf(false) }
    var editingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    var deletingFarm by remember { mutableStateOf<FarmPlot?>(null) }

    var showCropDialog by remember { mutableStateOf(false) }
    var editingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var deletingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var showArchivedCrops by remember { mutableStateOf(false) }

    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSaleDialog by remember { mutableStateOf(false) }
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

        Scaffold(
            containerColor = CanvasBg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBg),
                    navigationIcon = {
                        IconButton(onClick = {
                            selectedFarmId = null
                            validationBanner = null
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SlateInk)
                        }
                    },
                    title = {
                        Column {
                            Text(selectedFarm.name, fontWeight = FontWeight.Bold, color = SlateInk)
                            Text(
                                text = if (selectedFarm.tenure == "Shared")
                                    "Shared (${selectedFarm.sharePercent}% share)"
                                else selectedFarm.tenure,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { editingFarm = selectedFarm }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Farm", tint = ForestPrimary)
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
            ) {
                // Hero Plot Summary Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(ForestPrimary, ForestAccent)))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val meta = listOf(selectedFarm.area, selectedFarm.location)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                Text(
                                    text = meta.ifBlank { "Plot Ledger" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberTint
                                )
                                if (selectedFarm.tenure == "Shared") {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "Batai ${selectedFarm.sharePercent}%",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            val strings = com.farm.hisab.LocalAppStrings.current
                            Text(
                                text = "${strings.netProfit}: ₹${netProfit.toInt()}",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 25.sp,
                                color = Color.White
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = PresentTint) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(strings.income, style = MaterialTheme.typography.labelSmall, color = PresentGreen)
                                        Text("₹${netIncome.toInt()}", fontWeight = FontWeight.Bold, color = PresentGreen)
                                    }
                                }
                                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                                        Text("₹${netExpense.toInt()}", fontWeight = FontWeight.Bold, color = AbsentRed)
                                    }
                                }
                            }
                        }
                    }
                }

                // Farm Action Row (Add Crop / Log Expense / Record Sale)
                item {
                    val strings = com.farm.hisab.LocalAppStrings.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                editingCrop = null
                                showCropDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestTint, contentColor = ForestPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.navMyCrops, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (farmActiveCrops.isEmpty()) {
                                    validationBanner = "Add an active crop first before logging plot expenses."
                                } else {
                                    validationBanner = null
                                    showExpenseDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AbsentTint, contentColor = AbsentRed),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.expense, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (farmActiveCrops.isEmpty()) {
                                    validationBanner = "Add an active crop first before recording crop sales."
                                } else {
                                    validationBanner = null
                                    showSaleDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PresentTint, contentColor = PresentGreen),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.cropSale, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

                // Plot Ledger Entries
                item {
                    val strings = com.farm.hisab.LocalAppStrings.current
                    Text(
                        text = "${strings.plotEntries} (${farmTxs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                }

                if (farmTxs.isEmpty()) {
                    item {
                        LedgerCard {
                            Text("No expenses or crop sales logged on this farm yet.", color = MutedInk)
                        }
                    }
                } else {
                    items(farmTxs, key = { it.id }) { tx ->
                        val isIncome = tx.type == "INCOME"
                        val pending = (tx.totalAmount - tx.paidAmount).coerceAtLeast(0.0)
                        val cropLabel = farmActiveCrops.plus(farmArchivedCrops)
                            .find { it.id == tx.cropSeasonId }?.cropName
                        val partyName = parties.find { it.id == tx.partyId }?.name
                        LedgerCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (cropLabel != null) "${tx.category} • $cropLabel" else tx.category,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateInk
                                    )
                                    val meta = buildList {
                                        add(com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date))
                                        val q = tx.quantity ?: 0.0
                                        val r = tx.rate ?: 0.0
                                        if (q > 0.0 && r > 0.0) {
                                            add("${String.format(Locale.US, "%.1f", q)} qtl × ₹${r.toInt()}/qtl")
                                        }
                                        if (!partyName.isNullOrBlank()) add(partyName)
                                        if (tx.notes.isNotBlank()) add(tx.notes)
                                    }.joinToString(" • ")
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    if (pending > 0.0) {
                                        Text(
                                            text = "Pending Udhaar: ₹${pending.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HarvestAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(start = 8.dp, end = 6.dp)
                                ) {
                                    Text(
                                        text = com.farm.hisab.ui.components.formatInrSigned(tx.totalAmount, isIncome),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIncome) PresentGreen else AbsentRed
                                    )
                                    Row {
                                        if (pending > 0.0) {
                                            val strings = com.farm.hisab.LocalAppStrings.current
                                            TextButton(
                                                onClick = { viewModel.settleTransaction(tx) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                            ) {
                                                Text(strings.markPaid, fontSize = 11.sp, color = PresentGreen)
                                            }
                                        }
                                        IconButton(onClick = { deletingTx = tx }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = AbsentRed, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
            FarmExpenseDialog(
                todayDate = todayDate,
                farm = selectedFarm,
                activeCrops = farmActiveCrops,
                categories = categories,
                parties = parties,
                onDismiss = { showExpenseDialog = false },
                onSave = { tx ->
                    viewModel.saveTransaction(tx)
                    showExpenseDialog = false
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
            AlertDialog(
                onDismissRequest = { deletingTx = null },
                containerColor = CardSurface,
                title = { Text("Delete Entry?", fontWeight = FontWeight.Bold, color = AbsentRed) },
                text = { Text("Delete ${deletingTx!!.category} (₹${deletingTx!!.totalAmount.toInt()}) permanently?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteTransaction(deletingTx!!)
                            deletingTx = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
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
        return
    }

    FarmsListContent(
        farms = farms,
        transactions = transactions,
        activeCrops = activeCrops,
        embeddedInTab = embeddedInTab,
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
    shareAdjustedAmount: (Double, FarmPlot) -> Double = { amt, _ -> amt },
    onSelectFarm: (Int) -> Unit = {},
    onSaveFarm: (FarmPlot) -> Unit = {},
    onDeleteFarm: (FarmPlot) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var showAddFarmDialog by remember { mutableStateOf(false) }
    var editingFarm by remember { mutableStateOf<FarmPlot?>(null) }
    var deletingFarm by remember { mutableStateOf<FarmPlot?>(null) }

    // Main Farms List (Visual Farm Cards)
    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            if (!embeddedInTab) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBg),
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
            FloatingActionButton(
                onClick = { showAddFarmDialog = true },
                containerColor = ForestPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Farm")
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
                itemsIndexed(farms, key = { _, f -> f.id }) { index, farm ->
                    val farmTxs = transactions.filter { it.farmId == farm.id }
                    val rawIncome = farmTxs.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
                    val rawExpense = farmTxs.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                    val netIncome = shareAdjustedAmount(rawIncome, farm)
                    val netExpense = shareAdjustedAmount(rawExpense, farm)
                    val profit = netIncome - netExpense
                    val linkedCrops = activeCrops.filter { it.farmId == farm.id }
                    val cropStyle = com.farm.hisab.ui.components.farmCropVisualStyle(linkedCrops.firstOrNull()?.cropName)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectFarm(farm.id) },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, cropStyle.accentColor.copy(alpha = 0.7f))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = cropStyle.bgRes),
                                contentDescription = farm.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                cropStyle.topOverlay,
                                                cropStyle.midOverlay,
                                                cropStyle.bottomOverlay
                                            )
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Never truncate farm name
                                    Text(
                                        text = farm.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (farm.area.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color(0xCC0F172A)
                                            ) {
                                                Text(
                                                    text = farm.area,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        if (linkedCrops.isNotEmpty()) {
                                            Surface(
                                                modifier = Modifier.size(44.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = cropStyle.badgeBg,
                                                border = BorderStroke(1.5.dp, cropStyle.accentColor.copy(alpha = 0.85f))
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    CropVectorIcon(
                                                        cropName = linkedCrops.first().cropName,
                                                        tint = cropStyle.accentColor,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val strings = com.farm.hisab.LocalAppStrings.current
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (farm.tenure == "Shared") Color(0xD9D99B26) else Color(0x991E293B)
                                    ) {
                                        Text(
                                            text = if (farm.tenure == "Shared") "${strings.shared} (${farm.sharePercent}%)" else strings.owned,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = "${linkedCrops.size} ${strings.activeCrops}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFE2E8F0)
                                    )
                                    if (farm.location.isNotBlank()) {
                                        Text("• ${farm.location}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
                                    }
                                }

                                if (linkedCrops.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(linkedCrops, key = { it.id }) { crop ->
                                            val pillStyle = com.farm.hisab.ui.components.farmCropVisualStyle(crop.cropName)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = pillStyle.badgeBg,
                                                border = BorderStroke(1.dp, pillStyle.accentColor.copy(alpha = 0.75f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    CropVectorIcon(cropName = crop.cropName, tint = pillStyle.accentColor, modifier = Modifier.size(18.dp))
                                                    Text(crop.cropName, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xBF0F172A))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val strings = com.farm.hisab.LocalAppStrings.current
                                    Text(
                                        text = "${strings.netProfit}: ${com.farm.hisab.ui.components.formatInr(profit)}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (profit >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(onClick = { editingFarm = farm }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Farm", tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { deletingFarm = farm }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Farm", tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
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
            modifier = Modifier.fillMaxWidth(),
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (initialFarm == null) "Add Farm / Plot" else "Edit Farm / Plot",
                fontWeight = FontWeight.Bold,
                color = ForestPrimary
            )
        },
        text = {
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
        },
        confirmButton = {
            Button(
                onClick = {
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
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Save Farm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(if (initialCrop == null) "Add Crop to Farm" else "Edit Crop", fontWeight = FontWeight.Bold, color = ForestPrimary)
        },
        text = {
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
        },
        confirmButton = {
            Button(
                onClick = {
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
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Save Crop") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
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
    var selectedCropId by remember { mutableStateOf(activeCrops.first().id) }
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
    var selectedCropId by remember { mutableStateOf(activeCrops.first().id) }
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

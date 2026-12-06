package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*

internal val DEFAULT_CROP_CATALOG = listOf(
    "Wheat", "Paddy / Rice", "Cotton", "Sugarcane", "Soybean", "Maize",
    "Mustard", "Groundnut", "Onion", "Potato", "Tomato", "Chana (Chickpea)",
    "Moong", "Urad", "Bajra", "Jowar", "Tur (Arhar)", "Garlic",
    "Ginger", "Turmeric", "Banana", "Mango", "Chilli", "Cumin"
)

private val ACTIVITY_TYPES = listOf(
    "Sowing", "Spraying", "Irrigation", "Fertilizing", "Harvesting", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropsScreen(
    viewModel: FarmViewModel,
    embeddedInTab: Boolean = false,
    onBack: () -> Unit = {}
) {
    if (!embeddedInTab) {
        BackHandler { onBack() }
    }

    val allCrops by viewModel.cropSeasons.collectAsState()
    val profitSummaries by viewModel.cropProfitSummaries.collectAsState()
    val activities by viewModel.activities.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()

    var showArchived by remember { mutableStateOf(false) }
    var showAddCropDialog by remember { mutableStateOf(false) }
    var editingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var deletingCrop by remember { mutableStateOf<CropSeason?>(null) }
    var activityTargetCrop by remember { mutableStateOf<CropSeason?>(null) }
    var expenseTargetCrop by remember { mutableStateOf<CropSeason?>(null) }

    val displayedCrops = remember(allCrops, showArchived) {
        allCrops.filter { it.isArchived == showArchived }
    }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            if (!embeddedInTab) {
                TopAppBar(
                    title = { Text("My Crops & Seasons", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddCropDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Start Crop Season") },
                containerColor = ForestPrimary,
                contentColor = Color.White
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Active Seasons", true to "Archived").forEach { (arch, label) ->
                        val active = showArchived == arch
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).clickable { showArchived = arch },
                            color = if (active) CardSurface else Color.Transparent,
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) ForestPrimary else MutedInk
                            )
                        }
                    }
                }
            }

            if (displayedCrops.isEmpty()) {
                item {
                    LedgerCard {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (showArchived) "No archived crops" else "Tap + Start Crop Season to pick a crop from the catalog",
                                color = MutedInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(displayedCrops, key = { it.id }) { crop ->
                    val stats = profitSummaries.find { it.crop.id == crop.id }
                    val cropActs = activities.filter { it.cropSeasonId == crop.id }
                    val cropTxs = allTransactions.filter { it.cropSeasonId == crop.id }
                    val linkedFarmName = farms.find { it.id == crop.farmId }?.name

                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val (cropIcon, cropTint) = cropVectorAndColor(crop.cropName)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                        Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(cropTint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CropVectorIcon(cropName = crop.cropName, tint = cropTint, modifier = Modifier.size(22.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${crop.cropName} • ${crop.seasonName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                        val dateRange = buildString {
                                            if (crop.sowingDate.isNotBlank()) append(crop.sowingDate)
                                            if (crop.harvestDate.isNotBlank()) append(" → ${crop.harvestDate}")
                                        }
                                        val meta = listOfNotNull(
                                            linkedFarmName?.let { "Farm: $it" } ?: "Unlinked Farm",
                                            dateRange.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingCrop = crop }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Crop", tint = ForestPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.toggleArchiveCrop(crop) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            if (crop.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                            contentDescription = "Archive",
                                            tint = MutedInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { deletingCrop = crop }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Crop", tint = AbsentRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (stats != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SubtleSurface).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("In: ₹${stats.income.toInt()}", style = MaterialTheme.typography.labelMedium, color = PresentGreen, fontWeight = FontWeight.Bold)
                                    Text("Out: ₹${stats.expense.toInt()}", style = MaterialTheme.typography.labelMedium, color = AbsentRed, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "P/L: ₹${stats.profit.toInt()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (stats.profit >= 0) PresentGreen else AbsentRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (cropTxs.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Season Entries (${cropTxs.size})", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    cropTxs.take(3).forEach { tx ->
                                        val sign = if (tx.type == "INCOME") "+" else "-"
                                        Text(
                                            text = "• ${tx.date} — ${tx.category}: ${sign}₹${tx.totalAmount.toInt()}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (tx.type == "INCOME") PresentGreen else SlateInk
                                        )
                                    }
                                }
                            }

                            if (cropActs.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Recent Activities (${cropActs.size})", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    cropActs.take(3).forEach { act ->
                                        Text(
                                            text = "• ${act.date} — ${act.activityType}${if (act.cost > 0) " (₹${act.cost.toInt()})" else ""}${if (act.notes.isNotBlank()) ": ${act.notes}" else ""}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SlateInk
                                        )
                                    }
                                }
                            }

                            if (!crop.isArchived) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { expenseTargetCrop = crop },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("+ Log Expense", fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = { activityTargetCrop = crop },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("+ Activity", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCropDialog) {
        CropSeasonDialog(
            initialCrop = null,
            todayDate = viewModel.todayDateString,
            farms = farms,
            onDismiss = { showAddCropDialog = false },
            onSave = { crop ->
                viewModel.saveCropSeason(crop)
                showAddCropDialog = false
            }
        )
    }

    editingCrop?.let { crop ->
        CropSeasonDialog(
            initialCrop = crop,
            todayDate = viewModel.todayDateString,
            farms = farms,
            onDismiss = { editingCrop = null },
            onSave = { updated ->
                viewModel.updateCropSeason(updated)
                editingCrop = null
            }
        )
    }

    activityTargetCrop?.let { crop ->
        AddActivityDialog(
            todayDate = viewModel.todayDateString,
            crop = crop,
            onDismiss = { activityTargetCrop = null },
            onSave = { act ->
                viewModel.saveActivity(act)
                activityTargetCrop = null
            }
        )
    }

    expenseTargetCrop?.let { crop ->
        LogSeasonTransactionDialog(
            todayDate = viewModel.todayDateString,
            crop = crop,
            categories = categories,
            onDismiss = { expenseTargetCrop = null },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                expenseTargetCrop = null
            }
        )
    }

    deletingCrop?.let { crop ->
        AlertDialog(
            onDismissRequest = { deletingCrop = null },
            containerColor = CardSurface,
            title = { Text("Delete Crop Season?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = { Text("Are you sure you want to delete '${crop.cropName} (${crop.seasonName})'? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCropSeason(crop)
                        deletingCrop = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCrop = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun cropVectorAndColor(cropName: String): Pair<ImageVector, Color> {
    val n = cropName.lowercase()
    return when {
        n.contains("rice") || n.contains("paddy") -> Icons.Default.WaterDrop to PermanentBlue
        n.contains("cotton") -> Icons.Default.Spa to ForestAccent
        n.contains("sugarcane") || n.contains("ganna") -> Icons.Default.Grass to PresentGreen
        n.contains("mustard") || n.contains("sarson") -> Icons.Default.LocalFlorist to HarvestAmber
        n.contains("potato") || n.contains("aloo") -> Icons.Default.Grain to TemporaryOrange
        n.contains("tomato") || n.contains("chilli") || n.contains("onion") || n.contains("garlic") || n.contains("veg") ->
            Icons.Default.Eco to AbsentRed
        n.contains("wheat") || n.contains("maize") || n.contains("bajra") || n.contains("jowar") ->
            Icons.Default.Grain to HarvestAmber
        else -> Icons.Default.Eco to ForestAccent
    }
}

@Composable
internal fun CropVectorIcon(
    cropName: String,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    val n = cropName.lowercase()
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when {
            n.contains("sugarcane") || n.contains("ganna") -> {
                // Two segmented sugarcane stalks with sprouting top leaves
                drawLine(tint, Offset(w * 0.36f, h * 0.90f), Offset(w * 0.36f, h * 0.25f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.64f, h * 0.90f), Offset(w * 0.64f, h * 0.32f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
                // Cane nodes
                listOf(0.45f, 0.68f).forEach { y ->
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.29f, h * y), Offset(w * 0.43f, h * y), strokeWidth = w * 0.04f)
                    drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.57f, h * (y + 0.04f)), Offset(w * 0.71f, h * (y + 0.04f)), strokeWidth = w * 0.04f)
                }
                // Top leaves
                val leaf = Path().apply {
                    moveTo(w * 0.36f, h * 0.26f); quadraticTo(w * 0.16f, h * 0.12f, w * 0.12f, h * 0.22f)
                    moveTo(w * 0.36f, h * 0.25f); quadraticTo(w * 0.48f, h * 0.08f, w * 0.58f, h * 0.16f)
                    moveTo(w * 0.64f, h * 0.32f); quadraticTo(w * 0.84f, h * 0.16f, w * 0.88f, h * 0.28f)
                }
                drawPath(leaf, tint, style = stroke)
            }
            n.contains("wheat") || n.contains("gehu") || n.contains("kanak") || n.contains("barley") -> {
                // Wheat stalk with braided grain kernels & whiskers
                drawLine(tint, Offset(w * 0.50f, h * 0.92f), Offset(w * 0.50f, h * 0.16f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                listOf(0.24f, 0.39f, 0.54f).forEach { y ->
                    drawOval(tint, topLeft = Offset(w * 0.25f, h * y), size = Size(w * 0.20f, h * 0.12f))
                    drawOval(tint, topLeft = Offset(w * 0.55f, h * y), size = Size(w * 0.20f, h * 0.12f))
                }
                drawOval(tint, topLeft = Offset(w * 0.41f, h * 0.08f), size = Size(w * 0.18f, h * 0.14f))
                drawLine(tint, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.38f, h * 0.02f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.62f, h * 0.02f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
            }
            n.contains("paddy") || n.contains("rice") || n.contains("dhan") || n.contains("basmati") -> {
                // Drooping rice panicle with hanging grains
                val stem = Path().apply {
                    moveTo(w * 0.30f, h * 0.90f)
                    quadraticTo(w * 0.34f, h * 0.22f, w * 0.76f, h * 0.30f)
                }
                drawPath(stem, tint, style = stroke)
                listOf(0.45f to 0.28f, 0.58f to 0.36f, 0.70f to 0.46f, 0.78f to 0.58f).forEach { (gx, gy) ->
                    drawOval(tint, topLeft = Offset(w * (gx - 0.06f), h * gy), size = Size(w * 0.12f, h * 0.16f))
                }
            }
            n.contains("mustard") || n.contains("sarson") || n.contains("rai") -> {
                // 4-petal mustard blossom + contrasting center + side leaves
                drawLine(tint, Offset(w * 0.50f, h * 0.92f), Offset(w * 0.50f, h * 0.46f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawOval(tint.copy(alpha = 0.85f), topLeft = Offset(w * 0.22f, h * 0.64f), size = Size(w * 0.24f, h * 0.13f))
                drawOval(tint.copy(alpha = 0.85f), topLeft = Offset(w * 0.54f, h * 0.60f), size = Size(w * 0.24f, h * 0.13f))
                val r = w * 0.14f
                drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.20f))
                drawCircle(tint, radius = r, center = Offset(w * 0.30f, h * 0.36f))
                drawCircle(tint, radius = r, center = Offset(w * 0.70f, h * 0.36f))
                drawCircle(tint, radius = r, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.36f))
            }
            n.contains("cotton") || n.contains("kapas") -> {
                // 3-lobe fluffy cotton boll inside bract cup
                drawLine(tint, Offset(w * 0.50f, h * 0.92f), Offset(w * 0.50f, h * 0.56f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.19f, center = Offset(w * 0.34f, h * 0.42f))
                drawCircle(tint, radius = w * 0.19f, center = Offset(w * 0.66f, h * 0.42f))
                drawCircle(tint, radius = w * 0.19f, center = Offset(w * 0.50f, h * 0.24f))
                val bract = Path().apply {
                    moveTo(w * 0.24f, h * 0.52f); lineTo(w * 0.50f, h * 0.66f); lineTo(w * 0.76f, h * 0.52f)
                }
                drawPath(bract, Color.White.copy(alpha = 0.75f), style = stroke)
            }
            n.contains("potato") || n.contains("aloo") -> {
                // Clustered potato tubers with sprout leaf
                drawOval(tint, topLeft = Offset(w * 0.14f, h * 0.44f), size = Size(w * 0.46f, h * 0.34f))
                drawOval(tint.copy(alpha = 0.85f), topLeft = Offset(w * 0.44f, h * 0.50f), size = Size(w * 0.42f, h * 0.32f))
                drawOval(tint.copy(alpha = 0.75f), topLeft = Offset(w * 0.30f, h * 0.24f), size = Size(w * 0.38f, h * 0.26f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.035f, center = Offset(w * 0.30f, h * 0.58f))
                drawCircle(Color(0xFF1E293B), radius = w * 0.035f, center = Offset(w * 0.62f, h * 0.66f))
            }
            n.contains("tomato") || n.contains("chilli") || n.contains("onion") || n.contains("garlic") || n.contains("veg") -> {
                // Plump vegetable/tomato with calyx leaves
                drawCircle(tint, radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.58f))
                val calyx = Path().apply {
                    moveTo(w * 0.50f, h * 0.28f); lineTo(w * 0.34f, h * 0.18f)
                    moveTo(w * 0.50f, h * 0.28f); lineTo(w * 0.66f, h * 0.18f)
                    moveTo(w * 0.50f, h * 0.28f); lineTo(w * 0.50f, h * 0.12f)
                }
                drawPath(calyx, tint, style = stroke)
            }
            else -> {
                // Clean twin-leaf sprout
                drawLine(tint, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.38f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawOval(tint, topLeft = Offset(w * 0.18f, h * 0.28f), size = Size(w * 0.30f, h * 0.20f))
                drawOval(tint, topLeft = Offset(w * 0.52f, h * 0.22f), size = Size(w * 0.30f, h * 0.20f))
            }
        }
    }
}

@Composable
private fun CropSeasonDialog(
    initialCrop: CropSeason?,
    todayDate: String,
    farms: List<FarmPlot>,
    onDismiss: () -> Unit,
    onSave: (CropSeason) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var cropName by remember { mutableStateOf(initialCrop?.cropName ?: "Wheat") }
    var seasonName by remember { mutableStateOf(initialCrop?.seasonName ?: "2026") }
    var sowingDate by remember { mutableStateOf(initialCrop?.sowingDate?.ifBlank { todayDate } ?: todayDate) }
    var harvestDate by remember { mutableStateOf(initialCrop?.harvestDate ?: "") }
    var selectedFarmId by remember { mutableStateOf<Int?>(if (initialCrop != null) initialCrop.farmId else farms.firstOrNull()?.id) }

    val filteredCatalog = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) DEFAULT_CROP_CATALOG
        else DEFAULT_CROP_CATALOG.filter { it.contains(q, ignoreCase = true) }
    }
    val hasExactMatch = remember(searchQuery) {
        val q = searchQuery.trim()
        q.isBlank() || DEFAULT_CROP_CATALOG.any { it.equals(q, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = if (initialCrop == null) "Start Crop Season" else "Edit Crop Season",
                fontFamily = FontFamily.Serif,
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
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) cropName = it.trim()
                    },
                    label = { Text("Search Crop Catalog or Custom Name") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!hasExactMatch) {
                    AssistChip(
                        onClick = { cropName = searchQuery.trim() },
                        label = { Text("+ Create Custom Crop: \"${searchQuery.trim()}\"") }
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredCatalog) { c ->
                        FilterChip(
                            selected = cropName.equals(c, ignoreCase = true),
                            onClick = {
                                cropName = c
                                searchQuery = ""
                            },
                            label = { Text(c) }
                        )
                    }
                }

                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it },
                    label = { Text("Selected Crop") },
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

                Text("Link Farm / Khet:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFarmId == null,
                            onClick = { selectedFarmId = null },
                            label = { Text("General") }
                        )
                    }
                    items(farms) { farm ->
                        FilterChip(
                            selected = selectedFarmId == farm.id,
                            onClick = { selectedFarmId = farm.id },
                            label = { Text(farm.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sowingDate,
                        onValueChange = { sowingDate = it },
                        label = { Text("Start / Sowing") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = harvestDate,
                        onValueChange = { harvestDate = it },
                        label = { Text("End / Harvest") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cropName.isNotBlank()) {
                        val saved = if (initialCrop == null) {
                            CropSeason(
                                cropName = cropName.trim(),
                                seasonName = seasonName.trim(),
                                farmId = selectedFarmId,
                                sowingDate = sowingDate.trim(),
                                harvestDate = harvestDate.trim()
                            )
                        } else {
                            initialCrop.copy(
                                cropName = cropName.trim(),
                                seasonName = seasonName.trim(),
                                farmId = selectedFarmId,
                                sowingDate = sowingDate.trim(),
                                harvestDate = harvestDate.trim()
                            )
                        }
                        onSave(saved)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text(if (initialCrop == null) "Start Season" else "Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogSeasonTransactionDialog(
    todayDate: String,
    crop: CropSeason,
    categories: List<ExpenseCategory>,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction) -> Unit
) {
    var txType by remember { mutableStateOf("EXPENSE") }
    var category by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Seed") }
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayDate) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = "Log for ${crop.cropName} (${crop.seasonName})",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = ForestPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EXPENSE" to "Season Expense", "INCOME" to "Season Income").forEach { (type, label) ->
                        FilterChip(
                            selected = txType == type,
                            onClick = {
                                txType = type
                                category = if (type == "INCOME") "Crop Sale" else (categories.firstOrNull()?.name ?: "Seed")
                            },
                            label = { Text(label) }
                        )
                    }
                }
                if (txType == "EXPENSE" && categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { c ->
                            FilterChip(selected = category == c.name, onClick = { category = c.name }, label = { Text(c.name) })
                        }
                    }
                } else {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                                type = txType,
                                farmId = crop.farmId,
                                cropSeasonId = crop.id,
                                category = category.trim().ifBlank { if (txType == "INCOME") "Crop Sale" else "Expense" },
                                totalAmount = amount,
                                paidAmount = amount,
                                paymentStatus = "PAID",
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Save to Season") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddActivityDialog(
    todayDate: String,
    crop: CropSeason,
    onDismiss: () -> Unit,
    onSave: (FarmActivity) -> Unit
) {
    var activityType by remember { mutableStateOf(ACTIVITY_TYPES.first()) }
    var date by remember { mutableStateOf(todayDate) }
    var costText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Log Activity • ${crop.cropName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ACTIVITY_TYPES) { t ->
                        FilterChip(selected = activityType == t, onClick = { activityType = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Cost ₹ (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(FarmActivity(date = date.trim(), cropSeasonId = crop.id, activityType = activityType, cost = costText.toDoubleOrNull() ?: 0.0, notes = notes.trim()))
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Save Activity") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

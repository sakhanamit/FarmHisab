package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*

private val COMMON_CROPS = listOf(
    "Cotton", "Groundnut", "Wheat", "Rice", "Onion", "Potato", "Sugarcane",
    "Soybean", "Maize", "Mustard", "Bajra", "Jowar", "Chilli", "Castor",
    "Cumin", "Vegetables", "Fruits", "Spices"
)

private val ACTIVITY_TYPES = listOf(
    "Sowing", "Spraying", "Irrigation", "Fertilizing", "Harvesting", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropsScreen(
    viewModel: FarmViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val allCrops by viewModel.cropSeasons.collectAsState()
    val profitSummaries by viewModel.cropProfitSummaries.collectAsState()
    val activities by viewModel.activities.collectAsState()
    val farms by viewModel.farms.collectAsState()

    var showArchived by remember { mutableStateOf(false) }
    var showAddCropDialog by remember { mutableStateOf(false) }
    var activityTargetCrop by remember { mutableStateOf<CropSeason?>(null) }

    val displayedCrops = remember(allCrops, showArchived) {
        allCrops.filter { it.isArchived == showArchived }
    }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            TopAppBar(
                title = { Text("Crops & Activities", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
            )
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
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
                            Text(if (showArchived) "No archived crops" else "Tap + Start Crop Season to track a fasal", color = MutedInk)
                        }
                    }
                }
            } else {
                items(displayedCrops, key = { it.id }) { crop ->
                    val stats = profitSummaries.find { it.crop.id == crop.id }
                    val cropActs = activities.filter { it.cropSeasonId == crop.id }

                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${crop.cropName} • ${crop.seasonName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                    if (crop.sowingDate.isNotBlank()) {
                                        Text("Sowing: ${crop.sowingDate}", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    }
                                }
                                IconButton(onClick = { viewModel.toggleArchiveCrop(crop) }) {
                                    Icon(
                                        if (crop.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                        contentDescription = "Archive",
                                        tint = MutedInk
                                    )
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
                                        color = if (stats.profit >= 0) ForestPrimary else AbsentRed,
                                        fontWeight = FontWeight.Bold
                                    )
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
                                OutlinedButton(
                                    onClick = { activityTargetCrop = crop },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("+ Log Activity (Sowing / Spraying / Irrigation...)", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCropDialog) {
        AddCropSeasonDialog(
            todayDate = viewModel.todayDateString,
            farms = farms,
            onDismiss = { showAddCropDialog = false },
            onSave = { crop ->
                viewModel.saveCropSeason(crop)
                showAddCropDialog = false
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
}

@Composable
private fun AddCropSeasonDialog(
    todayDate: String,
    farms: List<FarmPlot>,
    onDismiss: () -> Unit,
    onSave: (CropSeason) -> Unit
) {
    var cropName by remember { mutableStateOf("Cotton") }
    var seasonName by remember { mutableStateOf("Kharif 2026") }
    var sowingDate by remember { mutableStateOf(todayDate) }
    var selectedFarmId by remember { mutableStateOf<Int?>(farms.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Start Crop Season", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(COMMON_CROPS) { c ->
                        FilterChip(selected = cropName == c, onClick = { cropName = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(value = cropName, onValueChange = { cropName = it }, label = { Text("Crop Name (or custom)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = seasonName, onValueChange = { seasonName = it }, label = { Text("Season (e.g. Kharif / Rabi 2026)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sowingDate, onValueChange = { sowingDate = it }, label = { Text("Sowing Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cropName.isNotBlank()) {
                        onSave(CropSeason(cropName = cropName.trim(), seasonName = seasonName.trim(), farmId = selectedFarmId, sowingDate = sowingDate.trim()))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Start Season") }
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

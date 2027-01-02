package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.farm.hisab.*
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*
import java.util.Locale

private val GROUP_LABOUR_ACTIVITIES = listOf(
    "Land Preparation",
    "Sowing",
    "Irrigation",
    "Fertilizer",
    "Spraying",
    "Weeding",
    "Harvesting",
    "+ Custom"
)

private fun normalizeIsoDate(raw: String, fallback: String): String {
    val parsed = parseAnyAppDate(raw) ?: return fallback
    return java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
}

@Composable
fun LabourHubScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    var subTab by remember { mutableIntStateOf(0) } // 0=Permanent Labour, 1=Farm Labour
    var permanentSubTab by remember { mutableIntStateOf(0) } // 0=Attendance, 1=Hisab, 2=Crew
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var showGroupEntryDialog by remember { mutableStateOf(false) }
    var editingGroupEntry by remember { mutableStateOf<GroupLabourEntry?>(null) }
    var deletingGroupEntry by remember { mutableStateOf<GroupLabourEntry?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val allGroupEntries by viewModel.groupLabourEntries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val previousLeaders = remember(allGroupEntries) {
        allGroupEntries.map { it.groupLeaderName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }

    BackHandler(enabled = subTab != 0 || permanentSubTab != 0) {
        if (subTab != 0) {
            subTab = 0
        } else if (permanentSubTab != 0) {
            permanentSubTab = 0
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Consistent Global Header: Labour title, Month Selector Pill, Search, Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.navLabour,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ForestPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                GlobalMonthPill(
                    yearMonth = selectedMonth,
                    onClick = { showMonthPicker = true }
                )
                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = SlateInk)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
                }
            }

            if (searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (subTab == 1) "Search leader, farm, or activity..." else "Search workers...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = ForestPrimary,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // 2-Section Top Toggle: Permanent Labour | Farm Labour
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("Permanent Labour", "Farm Labour").forEachIndexed { idx, title ->
                    val active = subTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { subTab = idx },
                        color = if (active) CardSurface else Color.Transparent,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else MutedInk
                        )
                    }
                }
            }

            if (subTab == 0) {
                // Inside Permanent Labour: Attendance | Hisab | Crew
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(strings.attendance, "Hisab", strings.crew).forEachIndexed { idx, title ->
                        val active = permanentSubTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { permanentSubTab = idx },
                            color = if (active) CardSurface else Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = title,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) ForestPrimary else MutedInk
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                if (subTab == 0) {
                    when (permanentSubTab) {
                        0 -> TodayScreen(
                            viewModel = viewModel,
                            externalSearchQuery = searchQuery,
                            onSelectWorker = onSelectWorker
                        )
                        1 -> HisabScreen(
                            viewModel = viewModel,
                            searchQuery = searchQuery,
                            onSelectWorker = onSelectWorker
                        )
                        else -> CrewScreen(
                            viewModel = viewModel,
                            externalSearchQuery = searchQuery,
                            onSelectWorker = onSelectWorker,
                            onAddWorker = { showAddWorkerDialog = true }
                        )
                    }
                } else {
                    DailyGroupLabourSection(
                        selectedMonth = selectedMonth,
                        entries = allGroupEntries,
                        farms = farms,
                        searchQuery = searchQuery,
                        onEditEntry = { entry ->
                            editingGroupEntry = entry
                            showGroupEntryDialog = true
                        }
                    )
                }
            }
        }

        // Single consistent dark forest green circular '+' FAB
        // On Farm Labour tab -> opens Group Labour Entry dialog; on Permanent Labour -> opens Add Worker dialog
        FloatingActionButton(
            onClick = {
                if (subTab == 1) {
                    editingGroupEntry = null
                    showGroupEntryDialog = true
                } else {
                    showAddWorkerDialog = true
                }
            },
            shape = CircleShape,
            containerColor = ForestPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .size(54.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = if (subTab == 1) "Add Farm Labour" else "Add Worker",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showMonthPicker) {
        SingleMonthPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = {
                viewModel.setSelectedMonth(it)
                showMonthPicker = false
            }
        )
    }

    if (showAddWorkerDialog) {
        AddWorkerDialog(
            onDismiss = { showAddWorkerDialog = false },
            onSave = { name, phone, type, rate, joiningDate ->
                viewModel.saveWorker(Worker(name = name, phone = phone, type = type, rate = rate, joiningDate = joiningDate))
                showAddWorkerDialog = false
            }
        )
    }

    if (showGroupEntryDialog) {
        GroupLabourEntryDialog(
            initialEntry = editingGroupEntry,
            defaultDate = viewModel.todayDateString,
            farms = farms,
            suggestedLeaders = previousLeaders,
            onDismiss = {
                showGroupEntryDialog = false
                editingGroupEntry = null
            },
            onSave = { entry ->
                viewModel.saveGroupLabourEntry(entry)
                showGroupEntryDialog = false
                editingGroupEntry = null
            },
            onDelete = editingGroupEntry?.let { target ->
                {
                    showGroupEntryDialog = false
                    editingGroupEntry = null
                    deletingGroupEntry = target
                }
            }
        )
    }

    deletingGroupEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deletingGroupEntry = null },
            containerColor = CardSurface,
            title = { Text("Delete Group Entry?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = {
                Text("Delete ${entry.groupLeaderName} (${entry.headcount} workers, ${formatInr(entry.totalDailyWage)})? Its linked farm activity entry will also be removed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteGroupLabourEntry(entry)
                        deletingGroupEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingGroupEntry = null }) { Text("Cancel", color = MutedInk) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyGroupLabourSection(
    selectedMonth: String,
    entries: List<GroupLabourEntry>,
    farms: List<FarmPlot>,
    searchQuery: String,
    onEditEntry: (GroupLabourEntry) -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Daily Log, 1 = By Leader, 2 = By Activity
    var activityFilter by remember { mutableStateOf("ALL") }
    var showAllMonths by remember { mutableStateOf(false) }

    val monthEntries = remember(entries, selectedMonth, showAllMonths) {
        if (showAllMonths) entries
        else entries.filter { entry ->
            normalizeIsoDate(entry.date, entry.date).startsWith(selectedMonth)
        }
    }
    val otherMonthCount = remember(entries, selectedMonth) {
        entries.count { !normalizeIsoDate(it.date, it.date).startsWith(selectedMonth) }
    }

    val filteredEntries = remember(monthEntries, activityFilter, searchQuery, farms) {
        monthEntries.filter { entry ->
            val farmName = farms.find { it.id == entry.farmId }?.name.orEmpty()
            val matchesSearch = searchQuery.isBlank() ||
                entry.groupLeaderName.contains(searchQuery, ignoreCase = true) ||
                entry.activityType.contains(searchQuery, ignoreCase = true) ||
                farmName.contains(searchQuery, ignoreCase = true) ||
                entry.notes.contains(searchQuery, ignoreCase = true)
            val actLower = entry.activityType.lowercase()
            val matchesFilter = when (activityFilter) {
                "LAND_PREP" -> actLower.contains("land") || actLower.contains("plough") || actLower.contains("rotav") || actLower.contains("tract")
                "SOWING" -> actLower.contains("sow") || actLower.contains("seed")
                "IRRIGATION" -> actLower.contains("irrig") || actLower.contains("water")
                "FERTILIZER" -> actLower.contains("fert")
                "SPRAYING" -> actLower.contains("spray") || actLower.contains("pest")
                "WEEDING" -> actLower.contains("weed")
                "HARVESTING" -> actLower.contains("harvest")
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val totalWages = remember(filteredEntries) { filteredEntries.sumOf { it.totalDailyWage } }
    val totalHeadcount = remember(filteredEntries) { filteredEntries.sumOf { it.headcount } }
    val leaderCount = remember(filteredEntries) {
        filteredEntries.map { it.groupLeaderName.trim().lowercase() }.distinct().size
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp)
    ) {
        // Group Labour Summary Card
        item {
            LedgerCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (showAllMonths) "Daily Group Wages • All Time" else "Daily Group Wages • ${formatYearMonthLabel(selectedMonth)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedInk
                            )
                            Text(
                                text = formatInr(totalWages),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ForestPrimary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (showAllMonths) ForestPrimary else SubtleSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showAllMonths = !showAllMonths }
                            ) {
                                Text(
                                    text = if (showAllMonths) "All" else "Month",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showAllMonths) Color.White else SlateInk
                                )
                            }
                            StatusPillTag(
                                text = "${filteredEntries.size} ${if (filteredEntries.size == 1) "Entry" else "Entries"}",
                                bgColor = ForestTint,
                                textColor = ForestPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SubtleSurface)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Workers", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(
                                text = "$totalHeadcount headcount",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Group Leaders", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(
                                text = "$leaderCount",
                                style = MaterialTheme.typography.titleMedium,
                                color = ForestPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Aggregation Mode Pills: Daily Log | By Leader | By Activity
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Daily Log", "By Leader", "By Activity").forEachIndexed { idx, label ->
                    val active = viewMode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { viewMode = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) ForestTint else CardSurface,
                        border = BorderStroke(1.dp, if (active) ForestPrimary else CardBorder)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            maxLines = 1,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else SlateInk
                        )
                    }
                }
            }
        }

        // 7-Phase Activity Filter Chips
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf(
                        "ALL" to "All",
                        "LAND_PREP" to "Land Prep",
                        "SOWING" to "Sowing",
                        "IRRIGATION" to "Irrigation",
                        "FERTILIZER" to "Fertilizer",
                        "SPRAYING" to "Spraying",
                        "WEEDING" to "Weeding",
                        "HARVESTING" to "Harvesting"
                    )
                ) { (key, label) ->
                    val active = activityFilter == key
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { activityFilter = key },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) ForestPrimary else CardSurface,
                        border = BorderStroke(1.dp, if (active) ForestPrimary else CardBorder)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else SlateInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(34.dp))
                        Text("No daily group entries yet", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(
                            text = if (!showAllMonths && otherMonthCount > 0) {
                                "No entries in ${formatYearMonthLabel(selectedMonth)}. $otherMonthCount ${if (otherMonthCount == 1) "entry" else "entries"} found in other months."
                            } else {
                                "Tap '+' to log a gang leader, headcount, farm plot, activity type, and total daily wage."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk,
                            textAlign = TextAlign.Center
                        )
                        if (!showAllMonths && otherMonthCount > 0) {
                            TextButton(onClick = { showAllMonths = true }) {
                                Text("Show All Months", fontWeight = FontWeight.Bold, color = ForestPrimary)
                            }
                        }
                    }
                }
            }
        } else when (viewMode) {
            0 -> {
                val byDate = filteredEntries
                    .groupBy { normalizeIsoDate(it.date, it.date) }
                    .entries
                    .sortedByDescending { it.key }

                byDate.forEach { (dateIso, dayEntries) ->
                    val dayWorkers = dayEntries.sumOf { it.headcount }
                    val dayWages = dayEntries.sumOf { it.totalDailyWage }
                    item(key = "hdr_$dateIso") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDateDdMmYyyy(dateIso),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SlateInk
                            )
                            Text(
                                text = "$dayWorkers workers • ${formatInr(dayWages)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MutedInk
                            )
                        }
                    }
                    items(dayEntries, key = { it.id }) { entry ->
                        val farmName = farms.find { it.id == entry.farmId }?.name?.let { normalizePlotName(it) } ?: "Farm"
                        LedgerCard(onClick = { onEditEntry(entry) }) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = entry.groupLeaderName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateInk
                                        )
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
                                    if (entry.totalDailyWage > 0.0) {
                                        Text(
                                            text = formatInr(entry.totalDailyWage),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = AbsentRed
                                        )
                                    } else {
                                        StatusPillTag(
                                            text = "No cost",
                                            bgColor = SubtleSurface,
                                            textColor = MutedInk
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPillTag(
                                        text = "${entry.headcount} ${if (entry.headcount == 1) "worker" else "workers"}",
                                        bgColor = AmberTint,
                                        textColor = TemporaryOrange
                                    )
                                    StatusPillTag(
                                        text = entry.activityType,
                                        bgColor = ForestTint,
                                        textColor = ForestPrimary
                                    )
                                    StatusPillTag(
                                        text = farmName,
                                        bgColor = SubtleSurface,
                                        textColor = SlateInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val byLeader = filteredEntries
                    .groupBy { it.groupLeaderName.trim() }
                    .entries
                    .sortedByDescending { (_, list) -> list.sumOf { it.totalDailyWage } }
                items(byLeader, key = { it.key.lowercase() }) { (leader, list) ->
                    val leaderHeadcount = list.sumOf { it.headcount }
                    val leaderWage = list.sumOf { it.totalDailyWage }
                    val leaderDays = list.map { normalizeIsoDate(it.date, it.date) }.distinct().size
                    LedgerCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(leader, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                Text(
                                    text = "$leaderDays ${if (leaderDays == 1) "day" else "days"} • $leaderHeadcount total workers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk
                                )
                            }
                            Text(
                                text = formatInr(leaderWage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ForestPrimary
                            )
                        }
                    }
                }
            }
            else -> {
                val byActivity = filteredEntries
                    .groupBy { it.activityType.trim() }
                    .entries
                    .sortedByDescending { (_, list) -> list.sumOf { it.totalDailyWage } }
                items(byActivity, key = { it.key.lowercase() }) { (activity, list) ->
                    val actHeadcount = list.sumOf { it.headcount }
                    val actWage = list.sumOf { it.totalDailyWage }
                    LedgerCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(activity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                Text(
                                    text = "${list.size} ${if (list.size == 1) "entry" else "entries"} • $actHeadcount total workers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk
                                )
                            }
                            Text(
                                text = formatInr(actWage),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ForestPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabourEntryDialog(
    initialEntry: GroupLabourEntry?,
    defaultDate: String,
    farms: List<FarmPlot>,
    suggestedLeaders: List<String>,
    onDismiss: () -> Unit,
    onSave: (GroupLabourEntry) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEditing = initialEntry != null
    var date by remember { mutableStateOf(initialEntry?.date ?: defaultDate) }
    var selectedFarmId by remember { mutableStateOf(initialEntry?.farmId ?: farms.firstOrNull()?.id ?: -1) }
    var leaderName by remember { mutableStateOf(initialEntry?.groupLeaderName.orEmpty()) }
    var headcountText by remember { mutableStateOf((initialEntry?.headcount ?: 1).toString()) }

    val initialAct = initialEntry?.activityType ?: "Sowing"
    val inCore = GROUP_LABOUR_ACTIVITIES.contains(initialAct)
    var activityChoice by remember { mutableStateOf(if (inCore) initialAct else "+ Custom") }
    var customActivity by remember { mutableStateOf(if (inCore) "" else initialAct) }
    var wageText by remember {
        mutableStateOf(
            initialEntry?.let {
                if (it.totalDailyWage % 1.0 == 0.0) it.totalDailyWage.toInt().toString()
                else it.totalDailyWage.toString()
            }.orEmpty()
        )
    }
    var notes by remember { mutableStateOf(initialEntry?.notes.orEmpty()) }

    val effectiveActivity = if (activityChoice == "+ Custom") customActivity.trim() else activityChoice
    val headcountVal = headcountText.toIntOrNull() ?: 0
    val wageVal = wageText.toDoubleOrNull() ?: 0.0
    val isValid = selectedFarmId > 0 &&
        leaderName.trim().isNotBlank() &&
        headcountVal >= 1 &&
        effectiveActivity.isNotBlank() &&
        wageVal >= 0.0

    FarmCardFormDialog(
        title = if (isEditing) "Edit Daily Group Labour" else "Log Daily Group Labour",
        subtitle = "Record gang leader, headcount, plot & daily wage",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = if (isEditing) "Update Entry" else "Save Entry",
        confirmEnabled = isValid,
        confirmColor = ForestPrimary,
        onConfirm = {
            if (isValid) {
                onSave(
                    GroupLabourEntry(
                        id = initialEntry?.id ?: 0,
                        date = normalizeIsoDate(date, defaultDate),
                        groupLeaderName = leaderName.trim(),
                        headcount = headcountVal.coerceAtLeast(1),
                        activityType = effectiveActivity,
                        totalDailyWage = wageVal.coerceAtLeast(0.0),
                        farmId = selectedFarmId,
                        notes = notes.trim(),
                        linkedTxId = initialEntry?.linkedTxId
                    )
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
                        date = normalizeIsoDate(selected, selected)
                    },
                    label = "Work Date"
                )

                Text("Farm / Plot (Required)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                if (farms.isEmpty()) {
                    Text(
                        text = "Add a farm plot in the Farms tab first to link daily group labour.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AbsentRed
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(farms, key = { it.id }) { farm ->
                            FilterChip(
                                selected = selectedFarmId == farm.id,
                                onClick = { selectedFarmId = farm.id },
                                label = { Text(normalizePlotName(farm.name)) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = leaderName,
                    onValueChange = { leaderName = it },
                    label = { Text("Leader Name *") },
                    placeholder = { Text("Pick below or type new name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestedLeaders.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestedLeaders) { suggested ->
                            FilterChip(
                                selected = leaderName.equals(suggested, ignoreCase = true),
                                onClick = { leaderName = suggested },
                                label = { Text(suggested) }
                            )
                        }
                    }
                }

                // Headcount stepper (min 1)
                Text("Headcount (Total Workers, min 1)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (headcountVal - 1).coerceAtLeast(1)
                            headcountText = next.toString()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SubtleSurface)
                    ) {
                        Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SlateInk)
                    }
                    OutlinedTextField(
                        value = headcountText,
                        onValueChange = { headcountText = it.filter { ch -> ch.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    )
                    IconButton(
                        onClick = {
                            val next = (headcountVal + 1).coerceAtLeast(1)
                            headcountText = next.toString()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ForestTint)
                    ) {
                        Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ForestPrimary)
                    }
                }

                Text("Activity Type (Required)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GROUP_LABOUR_ACTIVITIES) { act ->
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
                        label = { Text("Custom Activity Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = wageText,
                    onValueChange = { wageText = it },
                    label = { Text("Total Daily Wage (₹, ≥ 0)") },
                    placeholder = { Text("0 for family / exchange labour") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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

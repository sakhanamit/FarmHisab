package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.AddWorkerDialog
import com.farm.hisab.ui.components.GlobalMonthPill
import com.farm.hisab.ui.components.SingleMonthPickerDialog
import com.farm.hisab.ui.theme.*

@Composable
fun LabourHubScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val strings = com.farm.hisab.LocalAppStrings.current
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    var subTab by remember { mutableIntStateOf(1) } // Default to Monthly Hisab summary view
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    BackHandler(enabled = subTab != 1) { subTab = 1 }

    Box(modifier = Modifier.fillMaxSize().background(CanvasBg)) {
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
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = ForestPrimary,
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
                    placeholder = { Text("Search workers...") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(strings.attendance, strings.monthlyHisab, strings.crew).forEachIndexed { idx, title ->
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
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else MutedInk
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (subTab) {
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
            }
        }

        // Consistent single dark forest green circular '+' FAB
        FloatingActionButton(
            onClick = { showAddWorkerDialog = true },
            shape = CircleShape,
            containerColor = ForestPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .size(56.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Worker / Labour", modifier = Modifier.size(28.dp))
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
            onSave = { name, phone, type, rate ->
                viewModel.saveWorker(Worker(name = name, phone = phone, type = type, rate = rate))
                showAddWorkerDialog = false
            }
        )
    }
}

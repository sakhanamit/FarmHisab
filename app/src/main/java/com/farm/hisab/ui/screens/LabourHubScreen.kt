package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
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
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.AddWorkerDialog
import com.farm.hisab.ui.theme.*

@Composable
fun LabourHubScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var subTab by remember { mutableIntStateOf(0) }
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = subTab != 0) { subTab = 0 }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val strings = com.farm.hisab.LocalAppStrings.current
                    listOf(strings.attendance, strings.monthlyHisab, strings.crew).forEachIndexed { idx, title ->
                        val active = subTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { subTab = idx },
                            color = if (active) CardSurface else Color.Transparent,
                            shape = RoundedCornerShape(9.dp)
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
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (subTab) {
                    0 -> TodayScreen(viewModel = viewModel, onSelectWorker = onSelectWorker)
                    1 -> HisabScreen(viewModel = viewModel, onSelectWorker = onSelectWorker)
                    else -> CrewScreen(
                        viewModel = viewModel,
                        onSelectWorker = onSelectWorker,
                        onAddWorker = { showAddWorkerDialog = true }
                    )
                }
            }
        }

        if (subTab == 2) {
            ExtendedFloatingActionButton(
                onClick = { showAddWorkerDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Add Worker") },
                containerColor = ForestPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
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

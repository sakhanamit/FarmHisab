package com.farm.hisab.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@Composable
fun CrewScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit,
    onAddWorker: () -> Unit = {}
) {
    val workers by viewModel.workers.collectAsState()
    val strings = com.farm.hisab.LocalAppStrings.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var editingWorker by remember { mutableStateOf<Worker?>(null) }
    var deletingWorker by remember { mutableStateOf<Worker?>(null) }

    val filteredWorkers = remember(workers, searchQuery) {
        workers.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Farm Crew", style = MaterialTheme.typography.titleLarge, color = SlateInk)
                    Surface(shape = RoundedCornerShape(20.dp), color = ForestTint) {
                        Text(
                            text = "${workers.size} Active",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddWorker,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ForestTint,
                        contentColor = ForestPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addWorkerLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchWorkerHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ForestPrimary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedBorderColor = ForestPrimary,
                    unfocusedBorderColor = CardBorder
                )
            )
        }

        if (filteredWorkers.isEmpty()) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("No workers found.", color = MutedInk)
                        Button(
                            onClick = onAddWorker,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add First Worker")
                        }
                    }
                }
            }
        } else {
            items(filteredWorkers, key = { it.id }) { worker ->
                LedgerCard(onClick = { onSelectWorker(worker) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            WorkerAvatar(worker, sizeDp = 44)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                if (worker.phone.isNotBlank()) {
                                    Text(worker.phone, style = MaterialTheme.typography.labelMedium, color = MutedInk)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                WorkerTypeChip(worker)
                            }
                        }

                        Row {
                            if (worker.phone.isNotBlank()) {
                                IconButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${worker.phone}")))
                                }) {
                                    Icon(Icons.Default.Call, contentDescription = "Call", tint = ForestPrimary)
                                }
                            }
                            IconButton(onClick = { editingWorker = worker }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MutedInk)
                            }
                            IconButton(onClick = { deletingWorker = worker }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AbsentRed)
                            }
                        }
                    }
                }
            }
        }
    }

    editingWorker?.let { worker ->
        EditWorkerDialog(
            worker = worker,
            onDismiss = { editingWorker = null },
            onSave = {
                viewModel.updateWorker(it)
                editingWorker = null
            }
        )
    }

    deletingWorker?.let { worker ->
        AlertDialog(
            onDismissRequest = { deletingWorker = null },
            containerColor = CardSurface,
            title = { Text("Remove Worker?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${worker.name} from active farm crew?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorker(worker)
                        deletingWorker = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingWorker = null }) {
                    Text("Cancel", color = MutedInk)
                }
            }
        )
    }
}

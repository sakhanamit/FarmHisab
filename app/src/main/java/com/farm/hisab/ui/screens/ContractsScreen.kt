package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractsScreen(
    viewModel: FarmViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val summaries by viewModel.contractSummaries.collectAsState()
    var showAddContract by remember { mutableStateOf(false) }
    var deliveryTarget by remember { mutableStateOf<Contract?>(null) }

    Scaffold(
        containerColor = CanvasBg,
        topBar = {
            TopAppBar(
                title = { Text("Contract Farming", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary) },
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
                onClick = { showAddContract = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Contract") },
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
                Text(
                    text = "Buyer & company contracts are kept separate from regular farm accounts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedInk
                )
            }

            if (summaries.isEmpty()) {
                item {
                    LedgerCard {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text("No contracts yet. Tap + New Contract to add one.", color = MutedInk)
                        }
                    }
                }
            } else {
                items(summaries, key = { it.contract.id }) { s ->
                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(s.contract.buyerOrCompany, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                    Text("${s.contract.cropName} • ₹${s.contract.agreedRate.toInt()}/${s.contract.unit}", style = MaterialTheme.typography.labelSmall, color = ForestAccent)
                                }
                                Text(
                                    text = "Due: ₹${s.dueAmount.toInt()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (s.dueAmount > 0) HarvestAmber else PresentGreen
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SubtleSurface).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Delivered: ${s.deliveredQty} ${s.contract.unit}", style = MaterialTheme.typography.labelSmall)
                                Text("Total: ₹${s.totalAmount.toInt()}", style = MaterialTheme.typography.labelSmall)
                                Text("Rec: ₹${s.receivedAmount.toInt()}", style = MaterialTheme.typography.labelSmall, color = PresentGreen, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { deliveryTarget = s.contract },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("+ Add Delivery / Payment Received", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddContract) {
        var buyer by remember { mutableStateOf("") }
        var crop by remember { mutableStateOf("") }
        var rate by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("Quintal") }
        AlertDialog(
            onDismissRequest = { showAddContract = false },
            containerColor = CardSurface,
            title = { Text("New Contract", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = buyer, onValueChange = { buyer = it }, label = { Text("Buyer / Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text("Crop") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Agreed Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (buyer.isNotBlank() && crop.isNotBlank()) {
                            viewModel.saveContract(Contract(buyerOrCompany = buyer.trim(), cropName = crop.trim(), agreedRate = rate.toDoubleOrNull() ?: 0.0, unit = unit.trim(), startDate = viewModel.todayDateString))
                            showAddContract = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                ) { Text("Save Contract") }
            },
            dismissButton = { TextButton(onClick = { showAddContract = false }) { Text("Cancel") } }
        )
    }

    deliveryTarget?.let { c ->
        var qty by remember { mutableStateOf("") }
        var received by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deliveryTarget = null },
            containerColor = CardSurface,
            title = { Text("Delivery • ${c.buyerOrCompany}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity (${c.unit})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = received, onValueChange = { received = it }, label = { Text("Money Received ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val q = qty.toDoubleOrNull() ?: 0.0
                        val amt = q * c.agreedRate
                        val rec = received.toDoubleOrNull() ?: 0.0
                        viewModel.saveContractDelivery(ContractDelivery(contractId = c.id, date = viewModel.todayDateString, quantity = q, amount = amt, receivedAmount = rec))
                        deliveryTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                ) { Text("Save Delivery") }
            },
            dismissButton = { TextButton(onClick = { deliveryTarget = null }) { Text("Cancel") } }
        )
    }
}

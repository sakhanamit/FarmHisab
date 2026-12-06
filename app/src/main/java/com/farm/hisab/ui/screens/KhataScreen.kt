package com.farm.hisab.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*

private val PARTY_ROLES = listOf("BUYER", "VYAPARI", "VENDOR", "TRANSPORTER", "SHOPKEEPER", "OTHER")

@Composable
fun KhataScreen(
    viewModel: FarmViewModel,
    contractFarmingEnabled: Boolean = true,
    onOpenContracts: () -> Unit
) {
    val summaries by viewModel.partyLedgerSummaries.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showAddPartyDialog by remember { mutableStateOf(false) }
    var selectedPartySummary by remember { mutableStateOf<PartyLedgerSummary?>(null) }

    val totalReceivable = remember(summaries) { summaries.sumOf { it.pendingReceivable } }
    val totalPayable = remember(summaries) { summaries.sumOf { it.pendingPayable } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
        ) {
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Party Khata & Udhar",
                                modifier = Modifier.weight(1f),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = ForestPrimary,
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (contractFarmingEnabled) {
                                TextButton(onClick = onOpenContracts) {
                                    Text(strings.contracts, fontWeight = FontWeight.Bold, color = HarvestAmber, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AmberTint) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Udhar To Receive", style = MaterialTheme.typography.labelSmall, color = TemporaryOrange)
                                    Text(com.farm.hisab.ui.components.formatInr(totalReceivable), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SlateInk)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Pending To Pay", style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                                    Text(com.farm.hisab.ui.components.formatInr(totalPayable), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AbsentRed)
                                }
                            }
                        }
                    }
                }
            }

            if (summaries.isEmpty()) {
                item {
                    LedgerCard {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            Text("No parties added yet. Tap + Add Party (Vyapari, Buyer, Shopkeeper).", color = MutedInk)
                        }
                    }
                }
            } else {
                items(summaries, key = { it.party.id }) { s ->
                    LedgerCard(onClick = { selectedPartySummary = s }) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.party.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                                    Text("${s.party.role}${if (s.party.phone.isNotBlank()) " • ${s.party.phone}" else ""}", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                if (s.party.phone.isNotBlank()) {
                                    IconButton(onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${s.party.phone}")))
                                    }) {
                                        Icon(Icons.Default.Call, contentDescription = "Call", tint = ForestPrimary)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("To Receive: ${com.farm.hisab.ui.components.formatInr(s.pendingReceivable)}", style = MaterialTheme.typography.labelMedium, color = ForestPrimary, fontWeight = FontWeight.Bold)
                                Text("To Pay: ${com.farm.hisab.ui.components.formatInr(s.pendingPayable)}", style = MaterialTheme.typography.labelMedium, color = AbsentRed, fontWeight = FontWeight.Bold)
                            }
                            if (s.pendingReceivable > 0.0 || s.pendingPayable > 0.0) {
                                OutlinedButton(
                                    onClick = {
                                        val msg = buildString {
                                            append("Namaste ${s.party.name},\n")
                                            if (s.pendingReceivable > 0.0) {
                                                append("Pending Udhar to receive: ${com.farm.hisab.ui.components.formatInr(s.pendingReceivable)}\n")
                                            }
                                            if (s.pendingPayable > 0.0) {
                                                append("Pending balance to pay: ${com.farm.hisab.ui.components.formatInr(s.pendingPayable)}\n")
                                            }
                                            append("- Sent via FarmHisab")
                                        }
                                        com.farm.hisab.ui.components.shareToWhatsAppOrChooser(context, msg, s.party.phone)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = PresentGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("${strings.remindWhatsApp} (${strings.pendingUdhar})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PresentGreen)
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddPartyDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Add Party") },
            containerColor = ForestPrimary,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    if (showAddPartyDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("VYAPARI") }
        AlertDialog(
            onDismissRequest = { showAddPartyDialog = false },
            containerColor = CardSurface,
            title = { Text("Add Party / Vyapari", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PARTY_ROLES) { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.saveParty(Party(name = name.trim(), phone = phone.trim(), role = role))
                            showAddPartyDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddPartyDialog = false }) { Text("Cancel") } }
        )
    }

    selectedPartySummary?.let { partySummary ->
        val partyTxs = remember(allTransactions, partySummary.party.id) {
            allTransactions.filter { it.partyId == partySummary.party.id }
        }
        AlertDialog(
            onDismissRequest = { selectedPartySummary = null },
            containerColor = CardSurface,
            title = { Text("${partySummary.party.name} • Khata", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Udhar To Receive: ₹${partySummary.pendingReceivable.toInt()}  |  To Pay: ₹${partySummary.pendingPayable.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = CardBorder)
                    if (partyTxs.isEmpty()) {
                        Text("No transactions linked to this party yet.", color = MutedInk)
                    } else {
                        partyTxs.take(8).forEach { tx ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${tx.date} • ${tx.category}", style = MaterialTheme.typography.bodyMedium, color = SlateInk)
                                    Text("Status: ${tx.paymentStatus}", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("₹${tx.totalAmount.toInt()}", fontWeight = FontWeight.Bold, color = if (tx.type == "INCOME") PresentGreen else AbsentRed)
                                    if (tx.paymentStatus != "PAID") {
                                        TextButton(onClick = { viewModel.settleTransaction(tx) }, contentPadding = PaddingValues(0.dp)) {
                                            Text("Settle", fontSize = 11.sp, color = ForestPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPartySummary = null }) { Text("Close") }
            }
        )
    }
}

package com.farm.hisab.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*
import java.io.File

@Composable
fun FarmHisabScreen(viewModel: FarmViewModel) {
    val transactions by viewModel.activeTransactions.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val selectedFarmId by viewModel.selectedFarmFilterId.collectAsState()
    val crops by viewModel.activeCropSeasons.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddFarmDialog by remember { mutableStateOf(false) }

    val totalIncome = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount } }
    val totalExpense = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } }
    val pendingCount = remember(transactions) { transactions.count { it.paymentStatus != "PAID" } }

    fun openAttachment(path: String) {
        try {
            val file = File(path)
            if (!file.exists()) {
                Toast.makeText(context, "Attachment file not found", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = if (path.endsWith(".pdf", ignoreCase = true)) "application/pdf" else "image/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Receipt"))
        } catch (_: Exception) {
            Toast.makeText(context, "No app found to open attachment", Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
        ) {
            // Farm / Khet Selector Bar
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFarmId == null,
                            onClick = { viewModel.setFarmFilter(null) },
                            label = { Text("All Farms") }
                        )
                    }
                    items(farms, key = { it.id }) { farm ->
                        FilterChip(
                            selected = selectedFarmId == farm.id,
                            onClick = { viewModel.setFarmFilter(farm.id) },
                            label = { Text(farm.name) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showAddFarmDialog = true },
                            label = { Text("+ Farm/Khet") }
                        )
                    }
                }
            }

            // Summary Card
            item {
                LedgerCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(strings.netProfit, style = MaterialTheme.typography.labelMedium, color = MutedInk)
                                val net = totalIncome - totalExpense
                                Text(
                                    text = "₹${net.toInt()}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = if (net >= 0) ForestPrimary else AbsentRed
                                )
                            }
                            if (pendingCount > 0) {
                                Surface(shape = RoundedCornerShape(12.dp), color = AmberTint) {
                                    Text(
                                        text = "$pendingCount Pending",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TemporaryOrange,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = PresentTint) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.income, style = MaterialTheme.typography.labelSmall, color = PresentGreen)
                                    Text("₹${totalIncome.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestPrimary)
                                }
                            }
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AbsentTint) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                                    Text("₹${totalExpense.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AbsentRed)
                                }
                            }
                        }
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    LedgerCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("No farm entries yet", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Tap + ${strings.addEntry} to record crop income or farm expenses.", color = MutedInk, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val cropName = crops.find { it.id == tx.cropSeasonId }?.cropName
                    val partyName = parties.find { it.id == tx.partyId }?.name
                    val farmName = farms.find { it.id == tx.farmId }?.name
                    val isIncome = tx.type == "INCOME"
                    val (statusLabel, statusBg, statusFg) = when (tx.paymentStatus) {
                        "PAID" -> Triple(strings.paid, PresentTint, PresentGreen)
                        "PART_PAID" -> Triple(strings.partPaid, HalfTint, HalfAmber)
                        else -> Triple(strings.pending, AbsentTint, AbsentRed)
                    }

                    LedgerCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.category, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                    val meta = listOfNotNull(tx.date, cropName, partyName, farmName).joinToString(" • ")
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                Text(
                                    text = "${if (isIncome) "+" else "-"}₹${tx.totalAmount.toInt()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) PresentGreen else AbsentRed
                                )
                            }

                            if (tx.quantity != null && tx.rate != null) {
                                Text(
                                    text = "Qty: ${tx.quantity} × ₹${tx.rate.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedInk
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                                        Text(
                                            text = statusLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (tx.paymentStatus != "PAID" && tx.dueDate.isNotBlank()) {
                                        Text("Due: ${tx.dueDate}", style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                                    }
                                    if (tx.attachmentPath.isNotBlank()) {
                                        Surface(
                                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { openAttachment(tx.attachmentPath) },
                                            color = PermanentTint
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = PermanentBlue, modifier = Modifier.size(12.dp))
                                                Text("Bill", style = MaterialTheme.typography.labelSmall, color = PermanentBlue, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Row {
                                    if (tx.paymentStatus != "PAID") {
                                        TextButton(onClick = { viewModel.settleTransaction(tx) }) {
                                            Text("Mark Paid", color = ForestPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteTransaction(tx) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MutedInk, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddTxDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(strings.addEntry, fontWeight = FontWeight.SemiBold) },
            containerColor = ForestPrimary,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showAddTxDialog) {
        AddFarmTransactionDialog(
            todayDate = viewModel.todayDateString,
            farms = farms,
            crops = crops,
            parties = parties,
            categories = categories,
            onAddCustomCategory = { viewModel.addCustomCategory(it) },
            onDismiss = { showAddTxDialog = false },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showAddTxDialog = false
            }
        )
    }

    if (showAddFarmDialog) {
        AddFarmPlotDialog(
            onDismiss = { showAddFarmDialog = false },
            onSave = { name, area ->
                viewModel.saveFarm(FarmPlot(name = name, area = area))
                showAddFarmDialog = false
            }
        )
    }
}

@Composable
fun AddFarmTransactionDialog(
    todayDate: String,
    farms: List<FarmPlot>,
    crops: List<CropSeason>,
    parties: List<Party>,
    categories: List<ExpenseCategory>,
    onAddCustomCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (FarmTransaction) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("EXPENSE") }
    var category by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Seed") }
    var customCatText by remember { mutableStateOf("") }
    var showCustomCat by remember { mutableStateOf(false) }

    var qtyText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var paymentStatus by remember { mutableStateOf("PAID") }
    var paidText by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedFarmId by remember { mutableStateOf<Int?>(farms.firstOrNull()?.id) }
    var selectedCropId by remember { mutableStateOf<Int?>(crops.firstOrNull()?.id) }
    var selectedPartyId by remember { mutableStateOf<Int?>(null) }
    var attachmentPath by remember { mutableStateOf("") }

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri) ?: ""
                val ext = if (mime.contains("pdf")) "pdf" else "jpg"
                val dir = File(context.filesDir, "attachments").apply { mkdirs() }
                val dest = File(dir, "bill_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                attachmentPath = dest.absolutePath
            } catch (_: Exception) {
                Toast.makeText(context, "Failed to attach file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Add Farm Hisab Entry", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EXPENSE" to "Expense", "INCOME" to "Crop Income").forEach { (k, label) ->
                        val active = type == k
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                type = k
                                category = if (k == "INCOME") "Crop Sale" else (categories.firstOrNull()?.name ?: "Seed")
                            },
                            color = if (active) ForestPrimary else SubtleSurface
                        ) {
                            Text(label, modifier = Modifier.padding(vertical = 8.dp), textAlign = TextAlign.Center, color = if (active) Color.White else SlateInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (type == "EXPENSE") {
                    Text("Category:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = category == cat.name,
                                onClick = { category = cat.name },
                                label = { Text(cat.name) }
                            )
                        }
                        item {
                            AssistChip(onClick = { showCustomCat = !showCustomCat }, label = { Text("+ Custom") })
                        }
                    }
                    if (showCustomCat) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = customCatText, onValueChange = { customCatText = it }, label = { Text("New Category") }, modifier = Modifier.weight(1f), singleLine = true)
                            Button(onClick = {
                                if (customCatText.isNotBlank()) {
                                    onAddCustomCategory(customCatText)
                                    category = customCatText.trim()
                                    customCatText = ""
                                    showCustomCat = false
                                }
                            }) { Text("Add") }
                        }
                    }
                } else {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Income Title (e.g. Cotton Sale)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it
                            val q = it.toDoubleOrNull()
                            val r = rateText.toDoubleOrNull()
                            if (q != null && r != null) totalText = (q * r).toInt().toString()
                        },
                        label = { Text("Qty (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = {
                            rateText = it
                            val q = qtyText.toDoubleOrNull()
                            val r = it.toDoubleOrNull()
                            if (q != null && r != null) totalText = (q * r).toInt().toString()
                        },
                        label = { Text("Rate ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = totalText,
                    onValueChange = { totalText = it },
                    label = { Text("Total Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Payment Status:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PAID" to "Paid", "PART_PAID" to "Part Paid", "PENDING" to "Pending").forEach { (st, lbl) ->
                        FilterChip(selected = paymentStatus == st, onClick = { paymentStatus = st }, label = { Text(lbl) })
                    }
                }

                if (paymentStatus == "PART_PAID") {
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                if (paymentStatus != "PAID") {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                if (crops.isNotEmpty()) {
                    Text("Crop / Season:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(crops) { c ->
                            FilterChip(selected = selectedCropId == c.id, onClick = { selectedCropId = if (selectedCropId == c.id) null else c.id }, label = { Text(c.cropName) })
                        }
                    }
                }

                if (parties.isNotEmpty()) {
                    Text("Party / Vyapari:", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(parties) { p ->
                            FilterChip(selected = selectedPartyId == p.id, onClick = { selectedPartyId = if (selectedPartyId == p.id) null else p.id }, label = { Text(p.name) })
                        }
                    }
                }

                OutlinedButton(
                    onClick = { attachmentPicker.launch(arrayOf("image/*", "application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (attachmentPath.isBlank()) "Attach Bill (Photo / PDF)" else "Bill Attached ✓")
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalText.toDoubleOrNull() ?: 0.0
                    if (total > 0.0) {
                        val paid = when (paymentStatus) {
                            "PAID" -> total
                            "PART_PAID" -> (paidText.toDoubleOrNull() ?: 0.0).coerceAtMost(total)
                            else -> 0.0
                        }
                        onSave(
                            FarmTransaction(
                                date = todayDate,
                                type = type,
                                farmId = selectedFarmId,
                                cropSeasonId = selectedCropId,
                                partyId = selectedPartyId,
                                category = category,
                                quantity = qtyText.toDoubleOrNull(),
                                rate = rateText.toDoubleOrNull(),
                                totalAmount = total,
                                paidAmount = paid,
                                paymentStatus = paymentStatus,
                                dueDate = dueDate.trim(),
                                notes = notes.trim(),
                                attachmentPath = attachmentPath
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddFarmPlotDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Add Farm / Khet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Farm / Khet Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area (e.g. 5 Acre / 8 Bigha)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name.trim(), area.trim()) }, colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

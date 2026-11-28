package com.farm.hisab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.Worker
import com.farm.hisab.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

fun formatYearMonthLabel(yearMonth: String): String {
    return try {
        val parts = yearMonth.split("-")
        val year = parts[0]
        val monthIdx = parts[1].toInt() - 1
        "${MONTH_NAMES.getOrElse(monthIdx) { parts[1] }} $year"
    } catch (_: Exception) {
        yearMonth
    }
}

fun shiftYearMonth(yearMonth: String, offset: Int): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val date = fmt.parse(yearMonth) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = date
            add(Calendar.MONTH, offset)
        }
        fmt.format(cal.time)
    } catch (_: Exception) {
        yearMonth
    }
}

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        shadowElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun WorkerAvatar(worker: Worker, sizeDp: Int = 42) {
    val isPerm = worker.type == "PERMANENT" || worker.type == "REGULAR"
    val bg = if (isPerm) PermanentTint else TemporaryTint
    val fg = if (isPerm) PermanentBlue else TemporaryOrange
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = worker.name.trim().take(1).uppercase(),
            color = fg,
            fontWeight = FontWeight.Bold,
            fontSize = (sizeDp * 0.42).sp
        )
    }
}

@Composable
fun WorkerTypeChip(worker: Worker) {
    val isPerm = worker.type == "PERMANENT" || worker.type == "REGULAR"
    val bg = if (isPerm) PermanentTint else TemporaryTint
    val fg = if (isPerm) PermanentBlue else TemporaryOrange
    val label = if (isPerm) "PERMANENT • ₹${worker.rate.toInt()}/mo" else "DAILY • ₹${worker.rate.toInt()}/day"
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AttendanceSegmentedRow(
    attendance: Double?,
    onSelect: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SubtleSurface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val options = listOf(
            Triple(1.0, "P", PresentGreen to PresentTint),
            Triple(0.5, "½", HalfAmber to HalfTint),
            Triple(0.0, "A", AbsentRed to AbsentTint)
        )
        options.forEach { (value, label, colors) ->
            val isSelected = attendance == value
            val bg = if (isSelected) colors.first else Color.Transparent
            val fg = if (isSelected) Color.White else MutedInk
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable { onSelect(value) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun SingleMonthPickerDialog(
    initialMonth: String,
    onDismiss: () -> Unit,
    onSelectMonth: (String) -> Unit
) {
    val initialYear = initialMonth.take(4).toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    var displayYear by remember { mutableIntStateOf(initialYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { displayYear-- }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Year")
                }
                Text(
                    text = "$displayYear",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ForestPrimary
                )
                IconButton(onClick = { displayYear++ }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Year")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            val ym = String.format(Locale.US, "%04d-%02d", displayYear, idx + 1)
                            val isSelected = ym == initialMonth
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectMonth(ym)
                                        onDismiss()
                                    },
                                color = if (isSelected) ForestPrimary else SubtleSurface,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = MONTH_NAMES[idx],
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else SlateInk
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = ForestPrimary)
            }
        }
    )
}

@Composable
fun MultiMonthSelectorCard(
    selectedMonths: List<String>,
    currentMonthString: String,
    onToggleMonth: (String) -> Unit,
    onSetMonths: (List<String>) -> Unit
) {
    val currentYear = currentMonthString.take(4).toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    var displayYear by remember { mutableIntStateOf(currentYear) }

    LedgerCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Choose Months",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk
                    )
                    Text(
                        text = if (selectedMonths.isEmpty()) "Tap months to include in report"
                        else "${selectedMonths.size} month${if (selectedMonths.size > 1) "s" else ""} selected",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedInk
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SubtleSurface)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = { displayYear-- }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Year", tint = ForestPrimary)
                    }
                    Text(
                        text = "$displayYear",
                        fontWeight = FontWeight.Bold,
                        color = ForestPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = { displayYear++ }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Year", tint = ForestPrimary)
                    }
                }
            }

            // Quick Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    "This Month" to listOf(currentMonthString),
                    "Last 3M" to (0..2).map { shiftYearMonth(currentMonthString, -it) },
                    "Last 6M" to (0..5).map { shiftYearMonth(currentMonthString, -it) },
                    "Full $displayYear" to (1..12).map { String.format(Locale.US, "%04d-%02d", displayYear, it) }
                )
                presets.forEach { (label, months) ->
                    val active = selectedMonths.sorted() == months.distinct().sorted()
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSetMonths(months) },
                        color = if (active) ForestTint else SubtleSurface,
                        border = if (active) BorderStroke(1.dp, ForestPrimary) else null,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ForestPrimary else MutedInk,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4x3 Month Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 4) {
                            val idx = row * 4 + col
                            val ym = String.format(Locale.US, "%04d-%02d", displayYear, idx + 1)
                            val isSelected = selectedMonths.contains(ym)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleMonth(ym) },
                                color = if (isSelected) ForestPrimary else SubtleSurface,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = MONTH_NAMES[idx],
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isSelected) Color.White else SlateInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedMonths.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedMonths.joinToString(", ") { formatYearMonthLabel(it) },
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestAccent,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onSetMonths(emptyList()) }) {
                        Text("Clear", color = AbsentRed, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AdvanceEntryDialog(
    workerName: String,
    dateLabel: String,
    initialAdvance: Double,
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf(if (initialAdvance > 0) initialAdvance.toInt().toString() else "") }
    var notes by remember { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text("Cash Advance", fontWeight = FontWeight.Bold, color = SlateInk)
                Text("$workerName • $dateLabel", style = MaterialTheme.typography.labelMedium, color = MutedInk)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100, 200, 500, 1000).forEach { quick ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val curr = amountText.toIntOrNull() ?: 0
                                    amountText = (curr + quick).toString()
                                },
                            color = AmberTint,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "+₹$quick",
                                modifier = Modifier.padding(vertical = 6.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = TemporaryOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onSave(amt, notes.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedInk)
            }
        }
    )
}

@Composable
fun AddWorkerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var workerType by remember { mutableStateOf("PERMANENT") }
    var rateText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("New Farm Worker", fontWeight = FontWeight.Bold, color = ForestPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PERMANENT" to "Permanent", "TEMPORARY" to "Daily Wage").forEach { (type, label) ->
                        val selected = workerType == type
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { workerType = type }
                                .border(1.dp, if (selected) ForestPrimary else CardBorder, RoundedCornerShape(10.dp)),
                            color = if (selected) ForestTint else SubtleSurface,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) ForestPrimary else MutedInk
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text(if (workerType == "PERMANENT") "Monthly Salary (₹)" else "Daily Wage (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), phone.trim(), workerType, rateText.toDoubleOrNull() ?: 0.0)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Add Worker")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedInk)
            }
        }
    )
}

@Composable
fun EditWorkerDialog(
    worker: Worker,
    onDismiss: () -> Unit,
    onSave: (Worker) -> Unit
) {
    var name by remember { mutableStateOf(worker.name) }
    var phone by remember { mutableStateOf(worker.phone) }
    var workerType by remember { mutableStateOf(if (worker.type == "REGULAR") "PERMANENT" else worker.type) }
    var rateText by remember { mutableStateOf(worker.rate.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Edit Worker", fontWeight = FontWeight.Bold, color = ForestPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PERMANENT" to "Permanent", "TEMPORARY" to "Daily Wage").forEach { (type, label) ->
                        val selected = workerType == type
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { workerType = type }
                                .border(1.dp, if (selected) ForestPrimary else CardBorder, RoundedCornerShape(10.dp)),
                            color = if (selected) ForestTint else SubtleSurface,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) ForestPrimary else MutedInk
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text(if (workerType == "PERMANENT") "Monthly Salary (₹)" else "Daily Wage (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rate = rateText.toDoubleOrNull() ?: worker.rate
                    onSave(worker.copy(name = name.trim(), phone = phone.trim(), type = workerType, rate = rate))
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedInk)
            }
        }
    )
}

package com.farm.hisab.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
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
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = CanvasBg
    val greenGlow = AmbientGreenGlow
    val amberGlow = AmbientAmberGlow
    val tealGlow = AmbientTealGlow
    val highlightGlow = AmbientHighlightGlow

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        val orbModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = RenderEffect.createBlurEffect(
                        115f,
                        115f,
                        Shader.TileMode.CLAMP
                    ).asComposeRenderEffect()
                }
        } else {
            Modifier.fillMaxSize()
        }

        Canvas(modifier = orbModifier) {
            val w = size.width
            val h = size.height

            // Top-right soft forest-green ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(greenGlow, Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.08f)
            )
            // Upper-left luminous highlight behind hero card for frosted glass refraction
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightGlow, Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.14f),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.22f, h * 0.14f)
            )
            // Mid-left warm sunlit amber glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(amberGlow, Color.Transparent),
                    center = Offset(w * 0.06f, h * 0.46f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.06f, h * 0.46f)
            )
            // Bottom-center muted sage/teal glow behind floating nav bar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tealGlow, Color.Transparent),
                    center = Offset(w * 0.56f, h * 0.90f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.56f, h * 0.90f)
            )
        }

        content()
    }
}

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val defaultCard = CardSurface
    val isGlass = containerColor == defaultCard
    val resolvedColor = if (isGlass) GlassCardSurface else containerColor
    val shape = RoundedCornerShape(GridSpacing.cardRadius)
    val glassBorderBrush = Brush.linearGradient(
        colors = listOf(GlassBorder, CardBorder.copy(alpha = 0.40f))
    )
    val specularBrush = if (isGlass) {
        Brush.linearGradient(
            colors = listOf(GlassHighlightTop, Color.Transparent, Color.Transparent)
        )
    } else null
    val baseModifier = modifier
        .fillMaxWidth()
        .shadow(
            elevation = 12.dp,
            shape = shape,
            ambientColor = ForestPrimary.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.07f)
        )
    val cardModifier = if (onClick != null) {
        baseModifier.clip(shape).clickable(onClick = onClick)
    } else {
        baseModifier
    }
    Surface(
        modifier = cardModifier,
        shape = shape,
        color = resolvedColor,
        border = BorderStroke(1.dp, glassBorderBrush),
        shadowElevation = 0.dp
    ) {
        val innerModifier = if (specularBrush != null) {
            Modifier.fillMaxWidth().background(specularBrush)
        } else {
            Modifier.fillMaxWidth()
        }
        Column(modifier = innerModifier, content = content)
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
                    fontSize = 12.sp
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
                                        fontSize = 12.sp,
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
    onSave: (String, String, String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var workerType by remember { mutableStateOf("PERMANENT") }
    var rateText by remember { mutableStateOf("") }
    var joiningDate by remember { mutableStateOf("") }

    FarmCardFormDialog(
        title = "New Farm Worker",
        subtitle = "Add permanent or daily wage crew member",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = "Add Worker",
        confirmEnabled = name.isNotBlank(),
        confirmColor = ForestPrimary,
        onConfirm = {
            if (name.isNotBlank()) {
                val cleanJoining = if (workerType == "PERMANENT") joiningDate.trim() else ""
                onSave(name.trim(), phone.trim(), workerType, rateText.toDoubleOrNull() ?: 0.0, cleanJoining)
            }
        }
    ) {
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
                if (workerType == "PERMANENT") {
                    MiniCalendarDateField(
                        value = joiningDate,
                        onDateSelected = { joiningDate = it },
                        label = "Date of Joining (optional)"
                    )
                }
            }
    }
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
    var joiningDate by remember { mutableStateOf(worker.joiningDate) }

    FarmCardFormDialog(
        title = "Edit Worker",
        subtitle = "Update worker details & wage rate",
        titleColor = ForestPrimary,
        onDismiss = onDismiss,
        confirmText = "Save Changes",
        confirmEnabled = name.isNotBlank(),
        confirmColor = ForestPrimary,
        onConfirm = {
            val rate = rateText.toDoubleOrNull() ?: worker.rate
            val cleanJoining = if (workerType == "PERMANENT") joiningDate.trim() else ""
            onSave(worker.copy(name = name.trim(), phone = phone.trim(), type = workerType, rate = rate, joiningDate = cleanJoining))
        }
    ) {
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
                if (workerType == "PERMANENT") {
                    MiniCalendarDateField(
                        value = joiningDate,
                        onDateSelected = { joiningDate = it },
                        label = "Date of Joining (optional)"
                    )
                }
            }
    }
}

fun parseAnyAppDate(raw: String): Date? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    for (pattern in listOf("dd-MM-yyyy", "yyyy-MM-dd")) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US)
            sdf.isLenient = false
            val parsed = sdf.parse(trimmed)
            if (parsed != null) return parsed
        } catch (_: Exception) {
            // try next pattern
        }
    }
    return null
}

fun formatDateDdMmYyyy(raw: String): String {
    val parsed = parseAnyAppDate(raw) ?: return raw
    return SimpleDateFormat("dd-MM-yyyy", Locale.US).format(parsed)
}

fun toIsoDateYyyyMmDd(raw: String): String {
    val parsed = parseAnyAppDate(raw) ?: return raw
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
}

@Composable
fun MiniCalendarDateField(
    value: String,
    onDateSelected: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val displayValue = remember(value) { formatDateDdMmYyyy(value) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("DD-MM-YYYY") },
            trailingIcon = {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = "Pick Date",
                    tint = ForestPrimary
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true }
        )
    }

    if (showPicker) {
        MiniCalendarDialog(
            initialDate = displayValue,
            onDismiss = { showPicker = false },
            onDateSelected = { picked ->
                onDateSelected(picked)
                showPicker = false
            }
        )
    }
}

@Composable
fun MiniCalendarDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val ddmmyyyy = remember { SimpleDateFormat("dd-MM-yyyy", Locale.US) }
    val normalizedInitial = remember(initialDate) { formatDateDdMmYyyy(initialDate) }
    val todayStr = remember { ddmmyyyy.format(Date()) }
    val yesterdayStr = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        ddmmyyyy.format(cal.time)
    }

    val initialCal = remember(normalizedInitial) {
        Calendar.getInstance().apply {
            val parsed = parseAnyAppDate(normalizedInitial)
            if (parsed != null) time = parsed
        }
    }

    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

    val daysInMonth = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val firstDayOffset = remember(displayYear, displayMonth) {
        val dow = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }.get(Calendar.DAY_OF_WEEK)
        dow - Calendar.SUNDAY
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Date (DD-MM-YYYY)", fontWeight = FontWeight.Bold, color = SlateInk, fontSize = 20.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onDateSelected(todayStr) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (normalizedInitial == todayStr) ForestPrimary else ForestTint,
                        border = BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Today",
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (normalizedInitial == todayStr) Color.White else ForestPrimary
                        )
                    }
                    Surface(
                        onClick = { onDateSelected(yesterdayStr) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (normalizedInitial == yesterdayStr) ForestPrimary else SubtleSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Yesterday",
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (normalizedInitial == yesterdayStr) Color.White else SlateInk
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month", tint = SlateInk)
                    }
                    Text(
                        text = "${MONTH_NAMES.getOrElse(displayMonth) { "" }} $displayYear",
                        fontWeight = FontWeight.Bold,
                        color = SlateInk,
                        fontSize = 15.sp
                    )
                    IconButton(
                        onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month", tint = SlateInk)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MutedInk
                        )
                    }
                }

                val totalCells = firstDayOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = String.format(
                                        Locale.US,
                                        "%02d-%02d-%04d",
                                        dayNum,
                                        displayMonth + 1,
                                        displayYear
                                    )
                                    val isSelected = cellDate == normalizedInitial
                                    val isToday = cellDate == todayStr
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> ForestPrimary
                                                    isToday -> ForestTint
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { onDateSelected(cellDate) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> ForestPrimary
                                                else -> SlateInk
                                            }
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MutedInk)
            }
        }
    )
}

fun formatInr(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    val absVal = kotlin.math.abs(rounded)
    val nf = java.text.NumberFormat.getIntegerInstance(Locale("en", "IN"))
    val formatted = nf.format(absVal)
    return if (rounded < 0) "-₹$formatted" else "₹$formatted"
}

fun formatInrSigned(amount: Double, isIncome: Boolean): String {
    val absVal = kotlin.math.abs(kotlin.math.round(amount).toLong())
    val nf = java.text.NumberFormat.getIntegerInstance(Locale("en", "IN"))
    val formatted = nf.format(absVal)
    return if (isIncome) "+₹$formatted" else "-₹$formatted"
}

fun shareToWhatsAppOrChooser(context: Context, message: String, phone: String = "") {
    val digits = phone.filter { it.isDigit() }
    if (digits.length >= 10) {
        val withCountry = if (digits.length == 10) "91$digits" else digits
        val waUri = Uri.parse("https://wa.me/$withCountry?text=${Uri.encode(message)}")
        val waIntent = Intent(Intent.ACTION_VIEW, waUri)
        if (waIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(waIntent)
            return
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    val whatsappDirect = Intent(sendIntent).apply { setPackage("com.whatsapp") }
    if (whatsappDirect.resolveActivity(context.packageManager) != null) {
        context.startActivity(whatsappDirect)
    } else {
        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
    }
}

data class FarmCropVisualStyle(
    val bgRes: Int,
    val topOverlay: Color,
    val midOverlay: Color,
    val bottomOverlay: Color,
    val accentColor: Color,
    val badgeBg: Color
)

fun farmCropVisualStyle(cropName: String?): FarmCropVisualStyle {
    val lower = cropName?.trim()?.lowercase() ?: ""
    return when {
        lower.contains("wheat") || lower.contains("gehun") || lower.contains("kanak") -> FarmCropVisualStyle(
            bgRes = com.farm.hisab.R.drawable.farm_bg_1,
            topOverlay = Color(0xBD452704),
            midOverlay = Color(0x4D78350F),
            bottomOverlay = Color(0xD92D1703),
            accentColor = Color(0xFFFBBF24),
            badgeBg = Color(0xE678350F)
        )
        lower.contains("sugarcane") || lower.contains("cane") || lower.contains("ganna") -> FarmCropVisualStyle(
            bgRes = com.farm.hisab.R.drawable.farm_bg_2,
            topOverlay = Color(0xBD052E16),
            midOverlay = Color(0x4D065F46),
            bottomOverlay = Color(0xD9022C22),
            accentColor = Color(0xFF34D399),
            badgeBg = Color(0xE6064E3B)
        )
        lower.contains("mustard") || lower.contains("sarson") || lower.contains("rai") -> FarmCropVisualStyle(
            bgRes = com.farm.hisab.R.drawable.farm_bg_3,
            topOverlay = Color(0xBD422006),
            midOverlay = Color(0x4D854D0E),
            bottomOverlay = Color(0xD9271803),
            accentColor = Color(0xFFFDE047),
            badgeBg = Color(0xE6713F12)
        )
        lower.contains("paddy") || lower.contains("rice") || lower.contains("dhan") || lower.contains("basmati") -> FarmCropVisualStyle(
            bgRes = com.farm.hisab.R.drawable.farm_bg_4,
            topOverlay = Color(0xBD083344),
            midOverlay = Color(0x4D155E75),
            bottomOverlay = Color(0xD9042F2E),
            accentColor = Color(0xFF22D3EE),
            badgeBg = Color(0xE6164E63)
        )
        else -> FarmCropVisualStyle(
            bgRes = com.farm.hisab.R.drawable.farm_bg_4,
            topOverlay = Color(0xB80F172A),
            midOverlay = Color(0x6B0F172A),
            bottomOverlay = Color(0xCC0F172A),
            accentColor = Color(0xFF93C5FD),
            badgeBg = Color(0xCC0F172A)
        )
    }
}

/**
 * Normalizes plot names across Home, Khata, and Farms so spacing/casing mismatches never appear.
 */
fun normalizePlotName(raw: String): String {
    return raw.trim()
        .replace(Regex("\\s+"), " ")
        .split(" ")
        .joinToString(" ") { word ->
            if (word.isNotEmpty() && word[0].isLowerCase()) {
                word.replaceFirstChar { it.uppercaseChar() }
            } else {
                word
            }
        }
}

/**
 * Extracts a numeric acreage value from free-form strings like "5.5 Acres", "10 acre", "7".
 */
fun parseAcresValue(area: String): Double {
    val match = Regex("[0-9]+(?:\\.[0-9]+)?").find(area.replace(",", "")) ?: return 0.0
    return match.value.toDoubleOrNull() ?: 0.0
}

/**
 * Dual-color horizontal progress bar showing Income (forest green) vs Expense (terracotta) share.
 */
@Composable
fun IncomeExpenseRatioBar(
    income: Double,
    expense: Double,
    modifier: Modifier = Modifier,
    heightDp: Int = 8,
    incomeColor: Color = PresentGreen,
    expenseColor: Color = AbsentRed,
    trackColor: Color = SubtleSurface
) {
    val safeIncome = income.coerceAtLeast(0.0)
    val safeExpense = expense.coerceAtLeast(0.0)
    val total = safeIncome + safeExpense
    val incomeFraction = if (total > 0.0) (safeIncome / total).toFloat().coerceIn(0f, 1f) else 0.5f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor),
        horizontalArrangement = Arrangement.spacedBy(if (total > 0.0 && safeIncome > 0.0 && safeExpense > 0.0) 2.dp else 0.dp)
    ) {
        if (total <= 0.0) {
            Box(modifier = Modifier.fillMaxSize().background(trackColor))
        } else {
            if (safeIncome > 0.0) {
                Box(
                    modifier = Modifier
                        .weight(incomeFraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(incomeColor)
                )
            }
            if (safeExpense > 0.0) {
                Box(
                    modifier = Modifier
                        .weight((1f - incomeFraction).coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(expenseColor)
                )
            }
        }
    }
}

/**
 * Standardized capsule / status pill with generous padding so labels never clip at card edges.
 */
@Composable
fun StatusPillTag(
    text: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    maxLines: Int = 1,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val clickableMod = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier
    Surface(
        modifier = clickableMod,
        shape = shape,
        color = bgColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

/**
 * Standardized month/date selector pill used in global tab headers (e.g. "Dec 2026 ⌄").
 */
@Composable
fun GlobalMonthPill(
    yearMonth: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = formatYearMonthLabel(yearMonth),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SlateInk,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "⌄",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MutedInk
            )
        }
    }
}

fun formatIncomeArrow(amount: Double): String = "↑ ${formatInrSigned(amount, isIncome = true)}"

fun formatExpenseArrow(amount: Double): String = "↓ ${formatInrSigned(amount, isIncome = false)}"

/**
 * Compact 2-column farmland card shared between Home and Farms overview grids.
 */
@Composable
fun CompactFarmPlotCard(
    index: Int,
    farm: com.farm.hisab.FarmPlot,
    cropName: String?,
    netProfit: Double,
    yieldQuintals: Double,
    stageLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cropStyle = farmCropVisualStyle(cropName)
    val isProfit = netProfit >= 0.0
    val (stageBg, stageFg) = when (stageLabel) {
        "Harvesting" -> Color(0xE6B45309) to Color.White
        "Sowing" -> Color(0xE6235D3A) to Color.White
        "Growing" -> Color(0xE61E7B47) to Color.White
        "Idle" -> Color(0xCC334155) to Color.White
        else -> Color(0xE6235D3A) to Color.White
    }
    val metaLine = listOfNotNull(
        farm.area.takeIf { it.isNotBlank() },
        cropName?.takeIf { it.isNotBlank() }
    ).joinToString(" • ").ifBlank { "No active crop" }

    val cardShape = RoundedCornerShape(GridSpacing.cardRadius)
    Surface(
        modifier = modifier
            .height(152.dp)
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = ForestPrimary.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = Color(0xFFDDE6E1),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.35f))
            )
        ),
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = cropStyle.bgRes),
                contentDescription = farm.name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                alpha = 0.58f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0x38E2ECE7),
                                0.55f to Color(0x66D2E0D9),
                                1.0f to Color(0x94BCCBC4)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC243038)
                    ) {
                        Text(
                            text = "#$index",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    StatusPillTag(
                        text = stageLabel,
                        bgColor = stageBg,
                        textColor = stageFg
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = normalizePlotName(farm.name),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF18201B),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaLine,
                        fontSize = 12.sp,
                        color = Color(0xFF334039),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC243038)
                    ) {
                        Text(
                            text = if (isProfit) "Net Profit" else "Net Loss",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatInrSigned(netProfit, isIncome = isProfit),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isProfit) Color(0xFF1B5E39) else Color(0xFF9F2D19),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Reusable elevated card-style modal form container for all FarmHisab popup forms.
 * Gives every form generous width, rounded 24dp card styling, a clean header with close button,
 * scrollable form body, and crisp bottom action bar.
 */
@Composable
fun FarmCardFormDialog(
    title: String,
    subtitle: String? = null,
    titleColor: Color = ForestPrimary,
    onDismiss: () -> Unit,
    confirmText: String,
    confirmEnabled: Boolean = true,
    confirmColor: Color = ForestPrimary,
    onConfirm: () -> Unit,
    secondaryActionText: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder),
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Card Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SubtleSurface.copy(alpha = 0.65f))
                        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = CardSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✕", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SlateInk)
                        }
                    }
                }

                HorizontalDivider(color = CardBorder, thickness = 0.8.dp)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )

                HorizontalDivider(color = CardBorder, thickness = 0.8.dp)

                // Card Footer Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("Cancel", color = MutedInk, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            colors = ButtonDefaults.buttonColors(containerColor = confirmColor),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1.6f).height(46.dp)
                        ) {
                            Text(confirmText, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    if (!secondaryActionText.isNullOrBlank() && onSecondaryAction != null) {
                        TextButton(
                            onClick = onSecondaryAction,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(secondaryActionText, color = AbsentRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}



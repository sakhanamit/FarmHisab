package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.components.WorkerAvatar
import com.farm.hisab.ui.components.WorkerTypeChip
import com.farm.hisab.ui.components.formatYearMonthLabel
import com.farm.hisab.ui.theme.*

@Composable
fun LandingScreen(
    viewModel: FarmViewModel,
    onNavigateTab: (Int) -> Unit,
    onAddWorker: () -> Unit,
    onSelectWorker: (Worker) -> Unit
) {
    val todayStats by viewModel.todayStats.collectAsState()
    val overallStats by viewModel.overallMonthStats.collectAsState()
    val currentMonth by viewModel.selectedMonth.collectAsState()
    val workers by viewModel.workers.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
    ) {
        // Editorial Gradient Hero Card (no tractor icon)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ForestPrimary, ForestAccent)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "FIELD LEDGER • ${formatYearMonthLabel(currentMonth)}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberTint
                        )
                    }

                    Column {
                        Text(
                            text = "Farm Payroll, Simplified.",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                            lineHeight = 30.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Daily attendance, cash advances, and multi-month hisab — all in one offline ledger.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForestTint.copy(alpha = 0.9f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Present Today", style = MaterialTheme.typography.labelSmall, color = ForestTint)
                                Text(
                                    text = "${todayStats.presentCount} / ${todayStats.totalWorkers}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Month Net Due", style = MaterialTheme.typography.labelSmall, color = AmberTint)
                                Text(
                                    text = "₹${overallStats.totalNetPayable.toInt()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AmberTint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onNavigateTab(1) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = ForestPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mark Today's Attendance", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Quick Access Grid
        item {
            Text(
                text = "Quick Access",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = SlateInk
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Today",
                        subtitle = "Attendance & Adv",
                        icon = Icons.Default.Today,
                        tint = PresentTint,
                        iconColor = PresentGreen,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1) }
                    )
                    QuickActionTile(
                        title = "Hisab",
                        subtitle = "Monthly Payroll",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        tint = ForestTint,
                        iconColor = ForestPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = "Reports",
                        subtitle = "Sort & Date Logs",
                        icon = Icons.Default.Assessment,
                        tint = AmberTint,
                        iconColor = TemporaryOrange,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4) }
                    )
                    QuickActionTile(
                        title = "Add Worker",
                        subtitle = "${workers.size} Active Crew",
                        icon = Icons.Default.PersonAdd,
                        tint = PermanentTint,
                        iconColor = PermanentBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onAddWorker
                    )
                }
            }
        }

        if (workers.isEmpty()) {
            item {
                LedgerCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No workers added yet",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SlateInk
                        )
                        Text(
                            text = "Start by adding your Permanent or Daily Wage farm workers to mark attendance and track hisab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInk
                        )
                        Button(
                            onClick = onAddWorker,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Worker", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Crew (${workers.size})",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = SlateInk
                    )
                    TextButton(onClick = { onNavigateTab(3) }) {
                        Text("See all", color = ForestPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            items(workers.take(4), key = { it.id }) { worker ->
                LedgerCard(onClick = { onSelectWorker(worker) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WorkerAvatar(worker, sizeDp = 40)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(worker.name, style = MaterialTheme.typography.titleMedium, color = SlateInk)
                                Spacer(modifier = Modifier.height(2.dp))
                                WorkerTypeChip(worker)
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Register",
                            tint = MutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    LedgerCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = SlateInk, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedInk, fontSize = 11.sp)
            }
        }
    }
}

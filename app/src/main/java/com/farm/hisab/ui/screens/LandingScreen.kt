package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*

@Composable
fun LandingScreen(
    viewModel: FarmViewModel,
    activeBook: String,
    books: List<String>,
    onSelectBook: (String) -> Unit,
    ownerName: String = "",
    contractFarmingEnabled: Boolean,
    onNavigateTab: (Int) -> Unit,
    onOpenFarms: () -> Unit,
    onOpenFarmLedger: (Int) -> Unit,
    onOpenLabour: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenContracts: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val transactions by viewModel.unfilteredActiveTransactions.collectAsState()
    val cropSummaries by viewModel.cropProfitSummaries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val context = LocalContext.current

    var showBookMenu by remember { mutableStateOf(false) }
    var showNewBookDialog by remember { mutableStateOf(false) }
    var newBookName by remember { mutableStateOf("") }

    val seasonIncome = remember(transactions) {
        transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
    }
    val seasonExpense = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
    }
    val seasonProfit = seasonIncome - seasonExpense
    val activeCrops = remember(cropSummaries) {
        cropSummaries.filter { !it.crop.isArchived }
    }
    val lastBackupTime = remember { BackupManager.getLastBackupTime(context) }
    val currentLang = LanguagePrefs.getLanguage(context)
    var dismissedAlertIds by remember { mutableStateOf(FarmBookPrefs.getDismissedAlertIds(context)) }
    val smartAlerts = remember(activeCrops, farms, transactions, lastBackupTime, dismissedAlertIds, strings, currentLang) {
        SmartAlertsEngine.generateAlerts(
            crops = activeCrops.map { it.crop },
            farms = farms,
            transactions = transactions,
            lastBackupTime = lastBackupTime,
            locationEnabled = FarmBookPrefs.isLocationAdvisoriesEnabled(context),
            language = currentLang
        ).filterNot { it.id in dismissedAlertIds }
    }
    val dailyBookOverheads = remember(transactions) {
        transactions.filter { it.farmId == null && it.cropSeasonId == null && it.type == "EXPENSE" }
            .sumOf { it.totalAmount }
    }

    LandingScreenContent(
        transactions = transactions,
        cropSummaries = cropSummaries,
        farms = farms,
        activeBook = activeBook,
        books = books,
        strings = strings,
        onSelectBook = onSelectBook,
        ownerName = ownerName,
        smartAlerts = smartAlerts,
        onDismissAlert = { id -> dismissedAlertIds = FarmBookPrefs.dismissAlert(context, id) },
        shareAdjustedAmount = { amt, farm -> viewModel.shareAdjustedAmount(amt, farm) },
        onNavigateTab = onNavigateTab,
        onOpenFarmLedger = onOpenFarmLedger,
        onOpenSettings = onOpenSettings
    )
}

@Composable
fun LandingScreenContent(
    transactions: List<FarmTransaction>,
    cropSummaries: List<CropProfitSummary>,
    farms: List<FarmPlot>,
    activeBook: String,
    books: List<String>,
    strings: AppStrings,
    onSelectBook: (String) -> Unit,
    ownerName: String = "",
    smartAlerts: List<SmartAlert> = emptyList(),
    onDismissAlert: (String) -> Unit = {},
    shareAdjustedAmount: (Double, FarmPlot) -> Double = { amt, _ -> amt },
    onNavigateTab: (Int) -> Unit = {},
    onOpenFarmLedger: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    var showBookMenu by remember { mutableStateOf(false) }
    var showNewBookDialog by remember { mutableStateOf(false) }
    var newBookName by remember { mutableStateOf("") }

    val seasonIncome = remember(transactions) {
        transactions.filter { it.type == "INCOME" }.sumOf { it.totalAmount }
    }
    val seasonExpense = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
    }
    val seasonProfit = seasonIncome - seasonExpense
    val activeCrops = remember(cropSummaries) {
        cropSummaries.filter { !it.crop.isArchived }
    }
    val dailyBookOverheads = remember(transactions) {
        transactions.filter { it.farmId == null && it.cropSeasonId == null && it.type == "EXPENSE" }
            .sumOf { it.totalAmount }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val heroScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
    ) {
        // 1. Clean Warm Editorial Top Bar: Sprout + FarmHisab + Settings Gear (matching Option 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showBookMenu = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = com.farm.hisab.R.drawable.ic_launcher),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = strings.appName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.5).sp,
                            color = SlateInk
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Switch Book", tint = MutedInk, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showBookMenu, onDismissRequest = { showBookMenu = false }) {
                        books.forEach { book ->
                            DropdownMenuItem(
                                text = { Text(book, fontWeight = if (book == activeBook) FontWeight.Bold else FontWeight.Normal) },
                                leadingIcon = { if (book == activeBook) Icon(Icons.Default.Check, contentDescription = null, tint = ForestPrimary) },
                                onClick = {
                                    showBookMenu = false
                                    onSelectBook(book)
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(strings.newFarmBook, color = ForestPrimary, fontWeight = FontWeight.Bold) },
                            onClick = {
                                showBookMenu = false
                                newBookName = ""
                                showNewBookDialog = true
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.padding(end = 6.dp).size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = SlateInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. Deep Olive-Forest Net Balance Hero Card with Leaf Watermark (matching Option 1)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                        shadowElevation = 16.dp.toPx()
                        shape = RoundedCornerShape(22.dp)
                        clip = true
                    }
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF284B77), Color(0xFF193252))
                        )
                    )
            ) {
                // Subtle botanical leaf watermark on right
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val w = size.width
                    val h = size.height
                    val stem = Path().apply {
                        moveTo(w * 0.96f, h * 0.08f)
                        quadraticTo(w * 0.80f, h * 0.45f, w * 0.72f, h * 0.85f)
                    }
                    drawPath(stem, color = Color.White.copy(alpha = 0.08f), style = Stroke(width = 3f))
                    for (i in 0..4) {
                        val t = i * 0.16f + 0.14f
                        val cx = w * (0.92f - t * 0.22f)
                        val cy = h * t
                        drawOval(
                            color = Color.White.copy(alpha = 0.06f),
                            topLeft = Offset(cx - 28f, cy - 12f),
                            size = Size(52f, 22f),
                            style = Stroke(width = 2f)
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = HarvestAmber
                    ) {
                        Text(
                            text = activeBook,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E2922)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "₹${seasonProfit.toInt()}",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp,
                            color = Color.White
                        )
                        Text(
                            text = if (ownerName.isNotBlank()) "${strings.netFarmBalance} • $ownerName" else strings.netFarmBalance,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.income, fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f))
                            Text("₹${seasonIncome.toInt()}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD666))
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(Color.White.copy(alpha = 0.2f))
                        )
                        Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                            Text(strings.expense, fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f))
                            Text("₹${seasonExpense.toInt()}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFC4B0))
                        }
                    }
                }
            }
        }

        // 3. Daily Book Quick Summary (clean non-plot overheads card)
        item {
            LedgerCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = ForestPrimary.copy(alpha = 0.5f))
                    .clickable { onNavigateTab(1) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(strings.dailyBookOverheads, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateInk)
                        Text(
                            strings.dailyBookOverheadsSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedInk
                        )
                    }
                    Text(
                        text = "-₹${dailyBookOverheads.toInt()}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = AbsentRed
                    )
                }
            }
        }

        // 4. Active Farm Plots (Illustrated Cards matching Option 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.activeFarmPlots,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = strings.viewAll,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = ForestPrimary,
                    modifier = Modifier.clickable { onNavigateTab(2) }.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        item {
            if (farms.isEmpty()) {
                LedgerCard(modifier = Modifier.fillMaxWidth().clickable { onNavigateTab(2) }) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(ForestTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = ForestPrimary)
                        }
                        Column {
                            Text(strings.addFirstFarmPlot, fontWeight = FontWeight.Bold, color = SlateInk)
                            Text(strings.addFirstFarmPlotSubtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().clipToBounds(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(farms, key = { _, f -> f.id }) { index, farm ->
                        val farmTx = transactions.filter { it.farmId == farm.id }
                        val rawProfit = farmTx.filter { it.type == "INCOME" }.sumOf { it.totalAmount } -
                            farmTx.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount }
                        val profit = shareAdjustedAmount(rawProfit, farm)
                        val farmCrop = activeCrops.firstOrNull { it.crop.farmId == farm.id }?.crop
                        val bgRes = when (farmCrop?.cropName?.lowercase()) {
                            "wheat" -> com.farm.hisab.R.drawable.farm_bg_1
                            "sugarcane" -> com.farm.hisab.R.drawable.farm_bg_2
                            "mustard" -> com.farm.hisab.R.drawable.farm_bg_3
                            else -> com.farm.hisab.R.drawable.farm_bg_4 // Empty field fallback
                        }
                        Surface(
                            modifier = Modifier
                                .width(184.dp)
                                .height(176.dp)
                                .shadow(8.dp, RoundedCornerShape(18.dp))
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenFarmLedger(farm.id) },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                Image(
                                    painter = painterResource(id = bgRes),
                                    contentDescription = farm.name,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize().clipToBounds()
                                )
                                // Top and bottom scrims for crisp legibility
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp)
                                        .align(Alignment.TopCenter)
                                        .clipToBounds()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xF20F172A), Color(0x990F172A), Color.Transparent)
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0xE60F172A))
                                            )
                                        )
                                )

                                // Top Row: Farm Name + Corner Land Size Pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter)
                                        .padding(11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = farm.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        lineHeight = 17.sp,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    if (farm.area.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xCC0F172A)
                                        ) {
                                            Text(
                                                text = farm.area,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Bottom Row: Profit + Crop Vector Icon Badge
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .padding(11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = "₹${profit.toInt()}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = Color.White
                                    )
                                    Surface(
                                        modifier = Modifier.size(36.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xD91E3A5F)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (farmCrop != null) {
                                                CropVectorIcon(
                                                    cropName = farmCrop.cropName,
                                                    tint = Color(0xFF6EE7B7),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Default.Landscape,
                                                    contentDescription = null,
                                                    tint = Color(0xFF93C5FD),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Activity Card (matching Option 1)
        item {
            LedgerCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = ForestPrimary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.recentActivity, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateInk)
                        Text(
                            text = strings.ledgerArrow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestPrimary,
                            modifier = Modifier.clickable { onNavigateTab(1) }
                        )
                    }
                    if (transactions.isEmpty()) {
                        Text(strings.noEntriesYet, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    } else {
                        transactions.take(4).forEachIndexed { idx, tx ->
                            val isIncome = tx.type == "INCOME"
                            if (idx > 0) HorizontalDivider(color = CardBorder, thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.category, fontWeight = FontWeight.Medium, color = SlateInk, fontSize = 15.sp)
                                    Text(tx.date, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                Text(
                                    text = "${if (isIncome) "+" else "-"}₹${tx.totalAmount.toInt()}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (isIncome) ForestPrimary else AbsentRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Contextual Smart Alerts
        if (smartAlerts.isNotEmpty()) {
            item {
                LedgerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = ForestPrimary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = HarvestAmber, modifier = Modifier.size(17.dp))
                            Text(strings.smartFarmAdvisories, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateInk)
                        }
                        smartAlerts.forEach { alert ->
                            val isWarn = alert.severity == AlertSeverity.WARNING
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isWarn) AmberTint else SubtleSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(alert.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SlateInk)
                                        Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                    }
                                    IconButton(
                                        onClick = {
                                            onDismissAlert(alert.id)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Dismiss notification",
                                            tint = MutedInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewBookDialog) {
        AlertDialog(
            onDismissRequest = { showNewBookDialog = false },
            containerColor = CardSurface,
            title = { Text(strings.createNewFarmBook, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newBookName,
                    onValueChange = { newBookName = it },
                    label = { Text(strings.bookNameExample) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newBookName.isNotBlank()) {
                            onSelectBook(newBookName.trim())
                            showNewBookDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                ) { Text(strings.createAndSwitch) }
            },
            dismissButton = { TextButton(onClick = { showNewBookDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun EditorialQuickTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier.padding(top = 12.dp, bottom = 10.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun EditorialFieldArt(
    isGoldenHarvest: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isGoldenHarvest) {
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFFF6E3B4), Color(0xFFE7B85B))))
            val hill1 = Path().apply {
                moveTo(0f, h * 0.42f)
                quadraticTo(w * 0.45f, h * 0.25f, w, h * 0.45f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill1, color = Color(0xFFD69A32))
            val hill2 = Path().apply {
                moveTo(0f, h * 0.65f)
                quadraticTo(w * 0.55f, h * 0.48f, w, h * 0.68f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill2, color = Color(0xFF9E681B))
        } else {
            drawRect(brush = Brush.verticalGradient(listOf(Color(0xFFE2EBD5), Color(0xFFACC68B))))
            val hill1 = Path().apply {
                moveTo(0f, h * 0.36f)
                quadraticTo(w * 0.5f, h * 0.22f, w, h * 0.42f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill1, color = Color(0xFF6B9447))
            val soil = Path().apply {
                moveTo(0f, h * 0.55f)
                quadraticTo(w * 0.4f, h * 0.40f, w, h * 0.58f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(soil, color = Color(0xFF8C4627))
        }
        // Dark bottom scrim so white ₹profit text is always crisp
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                startY = h * 0.45f,
                endY = h
            )
        )
    }
}

@Composable
internal fun FarmIllustrationBanner(modifier: Modifier = Modifier) {
    EditorialFieldArt(isGoldenHarvest = false, modifier = modifier)
}

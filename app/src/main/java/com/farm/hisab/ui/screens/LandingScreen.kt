package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import com.farm.hisab.ui.components.CompactFarmPlotCard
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
    onOpenMyCrops: () -> Unit = {},
    onOpenFarmLedger: (Int) -> Unit,
    onOpenLabour: () -> Unit,
    onOpenParties: () -> Unit = {},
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
    val activities by viewModel.activities.collectAsState()
    val context = LocalContext.current

    var showBookMenu by remember { mutableStateOf(false) }
    var showNewBookDialog by remember { mutableStateOf(false) }
    var newBookName by remember { mutableStateOf("") }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val pendingTransactions = remember(transactions) {
        transactions.filter { it.paymentStatus != "PAID" }
    }
    val topPendingCategory = remember(pendingTransactions) {
        pendingTransactions.groupBy { it.category }.maxByOrNull { it.value.size }?.key ?: "Pending Udhaar"
    }
    val visibleTransactions = remember(transactions, searchQuery) {
        if (searchQuery.isBlank()) transactions
        else transactions.filter {
            it.category.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
        }
    }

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
    var localWeather by remember { mutableStateOf(WeatherForecastService.getCachedForecast(context)) }
    var isRefreshingWeather by remember { mutableStateOf(false) }
    val weatherScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        isRefreshingWeather = true
        val fetched = withContext(Dispatchers.IO) {
            runCatching { WeatherForecastService.fetchLocalForecast(context, forceRefresh = false) }.getOrNull()
        }
        if (fetched != null) localWeather = fetched
        isRefreshingWeather = false
    }
    var dismissedAlertIds by remember { mutableStateOf(FarmBookPrefs.getDismissedAlertIds(context)) }
    val allSmartAlerts = remember(activeCrops, farms, transactions, lastBackupTime, strings, currentLang, localWeather) {
        SmartAlertsEngine.generateAlerts(
            crops = activeCrops.map { it.crop },
            farms = farms,
            transactions = transactions,
            lastBackupTime = lastBackupTime,
            locationEnabled = FarmBookPrefs.isLocationAdvisoriesEnabled(context),
            language = currentLang,
            weather = localWeather
        )
    }
    val smartAlerts = remember(allSmartAlerts, dismissedAlertIds) {
        allSmartAlerts.filterNot { it.id in dismissedAlertIds }
    }
    val dailyBookOverheads = remember(transactions) {
        transactions.filter { it.farmId == null && it.cropSeasonId == null && it.type == "EXPENSE" }
            .sumOf { it.totalAmount }
    }

    var quickAddType by remember { mutableStateOf<String?>(null) }
    val parties by viewModel.parties.collectAsState()
    val workers by viewModel.workers.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val monthlySummaries by viewModel.monthlySummaries.collectAsState()
    val labourDueCount = remember(monthlySummaries) { monthlySummaries.count { it.netPayable > 0.0 } }
    val labourDueAmount = remember(monthlySummaries) { monthlySummaries.filter { it.netPayable > 0.0 }.sumOf { it.netPayable } }

    LandingScreenContent(
        transactions = transactions,
        cropSummaries = cropSummaries,
        farms = farms,
        activities = activities,
        activeBook = activeBook,
        books = books,
        strings = strings,
        onSelectBook = onSelectBook,
        ownerName = ownerName,
        selectedMonth = selectedMonth,
        onSelectMonth = { viewModel.setSelectedMonth(it) },
        labourDueCount = labourDueCount,
        labourDueAmount = labourDueAmount,
        smartAlerts = smartAlerts,
        allSmartAlerts = allSmartAlerts,
        weather = localWeather,
        isRefreshingWeather = isRefreshingWeather,
        onRefreshWeather = {
            weatherScope.launch {
                isRefreshingWeather = true
                val fetched = withContext(Dispatchers.IO) {
                    runCatching { WeatherForecastService.fetchLocalForecast(context, forceRefresh = true) }.getOrNull()
                }
                if (fetched != null) localWeather = fetched
                isRefreshingWeather = false
            }
        },
        onDismissAlert = { id -> dismissedAlertIds = FarmBookPrefs.dismissAlert(context, id) },
        onDismissAllAlerts = { ids -> dismissedAlertIds = FarmBookPrefs.dismissAlerts(context, ids) },
        onRestoreAllAlerts = { dismissedAlertIds = FarmBookPrefs.clearDismissedAlerts(context) },
        onMarkAlertDone = { alert ->
            if (alert.id.contains("_scouting_")) {
                val cropId = alert.id.removePrefix("crop_").substringBefore("_scouting_").toIntOrNull()
                if (cropId != null) viewModel.setCropFieldScouted(cropId, true)
            }
            dismissedAlertIds = FarmBookPrefs.markAlertCompleted(context, alert.id)
            android.widget.Toast.makeText(context, "${alert.title} ✓", android.widget.Toast.LENGTH_SHORT).show()
        },
        onQuickAdd = { quickAddType = it },
        shareAdjustedAmount = { amt, farm -> viewModel.shareAdjustedAmount(amt, farm) },
        onNavigateTab = onNavigateTab,
        onOpenFarmLedger = onOpenFarmLedger,
        onOpenMyCrops = onOpenMyCrops,
        contractFarmingEnabled = contractFarmingEnabled,
        onOpenParties = onOpenParties,
        onOpenReports = onOpenReports,
        onOpenContracts = onOpenContracts,
        onOpenSettings = onOpenSettings
    )

    if (quickAddType != null) {
        AddFarmTransactionDialog(
            initialType = quickAddType!!,
            todayDate = viewModel.todayDateString,
            farms = farms,
            crops = activeCrops.map { it.crop },
            parties = parties,
            workers = workers,
            categories = categories,
            onAddCustomCategory = { viewModel.addCustomCategory(it) },
            onDismiss = { quickAddType = null },
            onSave = { tx, newAccountName ->
                viewModel.saveTransactionWithAutoAccount(tx, newAccountName)
                quickAddType = null
            },
            onSaveExpenseWithCrew = { tx, worker, newAccountName ->
                viewModel.saveExpenseWithCrewSync(tx, worker, newAccountName)
                quickAddType = null
            }
        )
    }
}

@Composable
fun LandingScreenContent(
    transactions: List<FarmTransaction>,
    cropSummaries: List<CropProfitSummary>,
    farms: List<FarmPlot>,
    activities: List<FarmActivity> = emptyList(),
    activeBook: String,
    books: List<String>,
    strings: AppStrings,
    onSelectBook: (String) -> Unit,
    ownerName: String = "",
    selectedMonth: String = "2026-12",
    onSelectMonth: (String) -> Unit = {},
    labourDueCount: Int = 0,
    labourDueAmount: Double = 0.0,
    smartAlerts: List<SmartAlert> = emptyList(),
    allSmartAlerts: List<SmartAlert> = emptyList(),
    weather: LocalWeatherForecast? = null,
    isRefreshingWeather: Boolean = false,
    onRefreshWeather: () -> Unit = {},
    onDismissAlert: (String) -> Unit = {},
    onDismissAllAlerts: (List<String>) -> Unit = {},
    onRestoreAllAlerts: () -> Unit = {},
    onMarkAlertDone: (SmartAlert) -> Unit = {},
    onQuickAdd: (String) -> Unit = {},
    shareAdjustedAmount: (Double, FarmPlot) -> Double = { amt, _ -> amt },
    onNavigateTab: (Int) -> Unit = {},
    onOpenFarmLedger: (Int) -> Unit = {},
    onOpenMyCrops: () -> Unit = {},
    contractFarmingEnabled: Boolean = false,
    onOpenParties: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenContracts: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    var showBookMenu by remember { mutableStateOf(false) }
    var showNewBookDialog by remember { mutableStateOf(false) }
    var newBookName by remember { mutableStateOf("") }
    var showNotificationCenter by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val pendingTransactions = remember(transactions) {
        transactions.filter { it.paymentStatus != "PAID" }
    }
    val topPendingCategory = remember(pendingTransactions) {
        pendingTransactions.groupBy { it.category }.maxByOrNull { it.value.size }?.key ?: "Pending Udhaar"
    }
    val visibleTransactions = remember(transactions, searchQuery) {
        if (searchQuery.isBlank()) transactions
        else transactions.filter {
            it.category.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
        }
    }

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
            .background(Color.Transparent)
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = com.farm.hisab.R.drawable.ic_launcher),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Text(
                            text = strings.appName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.4).sp,
                            color = SlateInk
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Switch Book", tint = MutedInk, modifier = Modifier.size(16.dp))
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
                com.farm.hisab.ui.components.GlobalMonthPill(
                    yearMonth = selectedMonth,
                    onClick = { showMonthPicker = true }
                )
                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = { showNotificationCenter = true },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = SlateInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    val alertCount = smartAlerts.size
                    if (alertCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 1.dp, y = (-1).dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(AbsentRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (alertCount > 9) "9+" else alertCount.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = SlateInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (searchVisible) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search farms, crops, or entries...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = ForestPrimary,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Swipeable Hero Pager: Page 0 = Net Farm Balance | Page 1 = Current Location Weather
        item {
            val heroPagerState = rememberPagerState(pageCount = { 2 })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalPager(
                    state = heroPagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    if (page == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 18.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    ambientColor = Color(0xFF2D6A4F),
                                    spotColor = Color(0xFF1E7B47)
                                )
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF2D6A4F), Color(0xFF18422F))
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                        ) {
                            // Subtle botanical leaf watermark on right
                            Canvas(
                                modifier = Modifier.matchParentSize()
                            ) {
                                val w = size.width
                                val h = size.height
                                val stem = Path().apply {
                                    moveTo(w * 0.96f, h * 0.08f)
                                    quadraticTo(w * 0.80f, h * 0.45f, w * 0.72f, h * 0.85f)
                                }
                                drawPath(stem, color = Color.White.copy(alpha = 0.07f), style = Stroke(width = 3f))
                                for (i in 0..4) {
                                    val t = i * 0.16f + 0.14f
                                    val cx = w * (0.92f - t * 0.22f)
                                    val cy = h * t
                                    drawOval(
                                        color = Color.White.copy(alpha = 0.05f),
                                        topLeft = Offset(cx - 28f, cy - 12f),
                                        size = Size(52f, 22f),
                                        style = Stroke(width = 2f)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (ownerName.isNotBlank()) "${strings.netFarmBalance} • $ownerName" else strings.netFarmBalance,
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.82f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.farm.hisab.ui.components.formatInr(seasonProfit),
                                            fontSize = 32.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.6).sp,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFC49A3A), Color(0xFFA07822))
                                                )
                                            )
                                            .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 11.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = activeBook,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                val ratioTotal = (seasonIncome + seasonExpense).coerceAtLeast(1.0)
                                val incomeRatio = (seasonIncome / ratioTotal).toFloat().coerceIn(0.08f, 1f)
                                val expenseRatio = (seasonExpense / ratioTotal).toFloat().coerceIn(0.08f, 1f)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(strings.income, fontSize = 12.sp, color = Color.White.copy(alpha = 0.80f), maxLines = 1)
                                        Text(
                                            text = com.farm.hisab.ui.components.formatIncomeArrow(seasonIncome),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF95E6B8),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(incomeRatio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(Color(0xFF74DC9F))
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(42.dp)
                                            .background(Color.White.copy(alpha = 0.20f))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(strings.expense, fontSize = 12.sp, color = Color.White.copy(alpha = 0.80f), maxLines = 1)
                                        Text(
                                            text = com.farm.hisab.ui.components.formatExpenseArrow(seasonExpense),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFA894),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(expenseRatio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(Color(0xFFE9806B))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Page 1: Local Current Weather Card
                        val isLive = weather?.source == "OPEN_METEO"
                        val minT = weather?.minTempC?.toInt()
                        val maxT = weather?.maxTempC?.toInt()
                        val rainMm = weather?.rainMm?.toInt() ?: 0
                        val weatherEmoji = when {
                            weather?.rainExpected == true -> "🌧"
                            weather?.frostRisk == true -> "❄️"
                            (weather?.maxTempC ?: 0.0) >= 40.0 -> "🌡"
                            else -> "🌤"
                        }
                        val conditionLabel = when {
                            weather == null -> "Tap refresh to fetch weather"
                            weather.rainExpected -> "Rain Expected • Pause Irrigation"
                            weather.frostRisk -> "Frost Risk • Evening Watering"
                            weather.maxTempC >= 40.0 -> "Heatwave • Check Soil Moisture"
                            isLive -> "Clear / Mild • Good for Field Work"
                            else -> "Seasonal Estimate • Enable Location"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    shadowElevation = 16.dp.toPx()
                                    shape = RoundedCornerShape(GridSpacing.cardRadius)
                                    clip = true
                                }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF1F4E5F), Color(0xFF173742))
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = GridSpacing.sm, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isLive) "Local Weather • Live" else "Local Weather • Forecast",
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.80f),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (minT != null && maxT != null) "$weatherEmoji $minT°–$maxT°C" else "$weatherEmoji --°C",
                                            fontSize = 32.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(enabled = !isRefreshingWeather) { onRefreshWeather() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Refresh Weather",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isRefreshingWeather) "..." else "Refresh",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "💧 Rain: $rainMm mm",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (weather?.rainExpected == true || weather?.frostRisk == true || (weather?.maxTempC ?: 0.0) >= 40.0) {
                                            HarvestAmber
                                        } else {
                                            Color(0xFF52B788).copy(alpha = 0.35f)
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                weather?.frostRisk == true -> "Frost Watch"
                                                weather?.rainExpected == true -> "Rain Alert"
                                                (weather?.maxTempC ?: 0.0) >= 40.0 -> "Heat Alert"
                                                else -> "Field Ready"
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (weather?.rainExpected == true || weather?.frostRisk == true || (weather?.maxTempC ?: 0.0) >= 40.0) {
                                                Color(0xFF1E2922)
                                            } else {
                                                Color.White
                                            }
                                        )
                                    }
                                }

                                Text(
                                    text = conditionLabel,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Subtle swipe indicator dots (Balance | Weather)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(2) { idx ->
                        val active = heroPagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (active) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) ForestPrimary else ForestPrimary.copy(alpha = 0.28f))
                        )
                    }
                }
            }
        }

        // 2b. Glassmorphic Capsule Quick Actions (My Crops & Log Labour)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = ForestPrimary.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.08f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFE8F5ED), Color(0xFFD4EBDC))))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                        .clickable { onOpenMyCrops() }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFBFE3CC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Landscape, contentDescription = null, tint = Color(0xFF1B4332), modifier = Modifier.size(17.dp))
                        }
                        Text(strings.navMyCrops, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF18201B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = HarvestAmber.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.08f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFFBF1DE), Color(0xFFF4E0BC))))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                        .clickable { onNavigateTab(3) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEED2A2)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF8C5811), modifier = Modifier.size(17.dp))
                        }
                        Text("Log Labour", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF18201B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 2c. Golden-Amber Glass Pending Alerts Card
        if (pendingTransactions.isNotEmpty() || labourDueCount > 0) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = Color(0xFFD9A648).copy(alpha = 0.35f),
                            spotColor = Color(0xFFB88424).copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFEDCB85), Color(0xFFE0B25E))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFF18201B), modifier = Modifier.size(18.dp))
                                Text("Pending Alerts", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF18201B))
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF9C7B38)
                            ) {
                                Text(
                                    text = "${pendingTransactions.size + labourDueCount} Due",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        if (pendingTransactions.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNavigateTab(1) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "${pendingTransactions.size} Pending • $topPendingCategory",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF18201B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to review in Khata",
                                            fontSize = 12.sp,
                                            color = Color(0xFF4B473E)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(listOf(Color(0xFFC89333), Color(0xFFA6751E))))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Review >", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (labourDueCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNavigateTab(3) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "$labourDueCount Labour ${if (labourDueCount == 1) "Due" else "Dues"} • ${com.farm.hisab.ui.components.formatInr(labourDueAmount)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF18201B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to settle wages in Labour",
                                            fontSize = 12.sp,
                                            color = Color(0xFF4B473E)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(listOf(Color(0xFF2E7D4F), Color(0xFF1B4E33))))
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text("Pay >", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Glass Capsule Shortcuts for Parties & Reports
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color.Black.copy(alpha = 0.06f), spotColor = Color.Black.copy(alpha = 0.06f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xEEFFFFFF), Color(0xDCEEF2F0))))
                        .border(1.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(999.dp))
                        .clickable { onOpenParties() }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFE3E8E6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF18201B), modifier = Modifier.size(16.dp))
                        }
                        Text(strings.navParties, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF18201B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color.Black.copy(alpha = 0.06f), spotColor = Color.Black.copy(alpha = 0.06f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xEEFFFFFF), Color(0xDCEEF2F0))))
                        .border(1.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(999.dp))
                        .clickable { onOpenReports() }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFE3E8E6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, tint = Color(0xFF18201B), modifier = Modifier.size(16.dp))
                        }
                        Text(strings.navReports, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF18201B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
                    fontSize = 20.sp,
                    color = SlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = strings.viewAll,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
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
                val farmRows = remember(farms) { farms.withIndex().toList().chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    farmRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (index, farm) ->
                                val farmTx = transactions.filter { it.farmId == farm.id }
                                val farmCrops = activeCrops.filter { it.crop.farmId == farm.id }.map { it.crop }
                                val farmCropIds = farmCrops.map { it.id }.toSet()
                                val activityCost = activities.filter { it.cropSeasonId in farmCropIds }.sumOf { it.cost }
                                val rawProfit = farmTx.filter { it.type == "INCOME" }.sumOf { it.totalAmount } -
                                    farmTx.filter { it.type == "EXPENSE" }.sumOf { it.totalAmount } -
                                    activityCost
                                val profit = shareAdjustedAmount(rawProfit, farm)
                                val primaryCrop = farmCrops.firstOrNull()
                                val totalYield = farmCrops.sumOf { it.yieldQuintals }
                                val stageLabel = computeCropStageLabel(primaryCrop)
                                CompactFarmPlotCard(
                                    index = index + 1,
                                    farm = farm,
                                    cropName = primaryCrop?.cropName,
                                    netProfit = profit,
                                    yieldQuintals = totalYield,
                                    stageLabel = stageLabel,
                                    onClick = { onOpenFarmLedger(farm.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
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
                        Text(strings.recentActivity, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                        Text(
                            text = strings.ledgerArrow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ForestPrimary,
                            modifier = Modifier.clickable { onNavigateTab(1) }
                        )
                    }
                    if (visibleTransactions.isEmpty()) {
                        Text(if (searchQuery.isBlank()) strings.noEntriesYet else "No matching entries", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    } else {
                        val recentTx = remember(visibleTransactions) {
                            visibleTransactions.sortedWith(
                                compareByDescending<FarmTransaction> { com.farm.hisab.ui.components.toIsoDateYyyyMmDd(it.date) }
                                    .thenByDescending { it.id }
                            )
                        }
                        recentTx.take(4).forEachIndexed { idx, tx ->
                            val isIncome = tx.type == "INCOME"
                            if (idx > 0) HorizontalDivider(color = CardBorder, thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.category, fontWeight = FontWeight.Medium, color = SlateInk, fontSize = 15.sp)
                                    Text(com.farm.hisab.ui.components.formatDateDdMmYyyy(tx.date), style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                }
                                Text(
                                    text = com.farm.hisab.ui.components.formatInrSigned(tx.totalAmount, isIncome),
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
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(alert.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SlateInk)
                                        Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                        if (alert.id.startsWith("crop_")) {
                                            Surface(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onMarkAlertDone(alert) },
                                                color = PresentTint,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "✓ ${strings.markDone}",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PresentGreen
                                                )
                                            }
                                        }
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

    if (showNotificationCenter) {
        val dismissedCount = (allSmartAlerts.size - smartAlerts.size).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showNotificationCenter = false },
            containerColor = CardSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = ForestPrimary)
                        Text("Notifications (${smartAlerts.size})", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SlateInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (smartAlerts.isNotEmpty()) {
                            TextButton(
                                onClick = { onDismissAllAlerts(smartAlerts.map { it.id }) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Clear All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AbsentRed)
                            }
                        } else if (dismissedCount > 0) {
                            TextButton(
                                onClick = { onRestoreAllAlerts() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Show All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForestPrimary)
                            }
                        }
                    }
                }
            },
            text = {
                if (smartAlerts.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (dismissedCount > 0) {
                                "All caught up! $dismissedCount notification${if (dismissedCount == 1) "" else "s"} cleared."
                            } else {
                                "No daily smart notifications right now."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInk
                        )
                        if (dismissedCount > 0) {
                            TextButton(
                                onClick = { onRestoreAllAlerts() },
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                            ) {
                                Text("Restore cleared notifications", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ForestPrimary)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        smartAlerts.forEach { alert ->
                            val isWarn = alert.severity == AlertSeverity.WARNING
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isWarn) AmberTint else SubtleSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = alert.title,
                                            modifier = Modifier.weight(1f),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = SlateInk
                                        )
                                        IconButton(
                                            onClick = { onDismissAlert(alert.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = MutedInk, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                    if (alert.id.startsWith("crop_")) {
                                        TextButton(
                                            onClick = { onMarkAlertDone(alert) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("✓ ${strings.markDone}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PresentGreen)
                                        }
                                    }
                                }
                            }
                        }
                        if (dismissedCount > 0) {
                            TextButton(
                                onClick = { onRestoreAllAlerts() },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Show $dismissedCount cleared notification${if (dismissedCount == 1) "" else "s"}", fontSize = 12.sp, color = MutedInk)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationCenter = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = ForestPrimary)
                }
            }
        )
    }

    if (showMonthPicker) {
        com.farm.hisab.ui.components.SingleMonthPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = {
                onSelectMonth(it)
                showMonthPicker = false
            }
        )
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
                    fontSize = 12.sp,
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

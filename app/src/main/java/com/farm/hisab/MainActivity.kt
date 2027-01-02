package com.farm.hisab

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.farm.hisab.ui.components.AddWorkerDialog
import com.farm.hisab.ui.screens.*
import com.farm.hisab.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppHealthMonitor.installCrashRecorder(this)
        enableEdgeToEdge()
        ReminderScheduler.scheduleDaily(this)
        CropCycleScheduler.scheduleDaily(this)
        runCatching { startService(Intent(this, CropCycleNotificationService::class.java)) }
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(FarmBookPrefs.getThemeMode(this)) }
            val useDark = when (themeMode) {
                "DARK" -> true
                "SYSTEM" -> isSystemInDarkTheme()
                else -> false
            }
            SideEffect {
                val barStyle = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            FarmHisabTheme(themeMode = themeMode) {
                FarmHisabApp(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        FarmBookPrefs.setThemeMode(this, mode)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmHisabApp(
    viewModel: FarmViewModel = viewModel(),
    themeMode: String = "LIGHT",
    onThemeModeChange: (String) -> Unit = {}
) {
    val selectedTab by viewModel.currentTab.collectAsState()
    val selectedWorker by viewModel.selectedWorker.collectAsState()
    val context = LocalContext.current

    var currentLanguage by remember { mutableStateOf(LanguagePrefs.getLanguage(context)) }
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }
    var contractFarmingEnabled by remember { mutableStateOf(FarmBookPrefs.isContractFarmingEnabled(context)) }
    var books by remember { mutableStateOf(FarmBookPrefs.getBooks(context)) }
    var activeBook by remember { mutableStateOf(FarmBookPrefs.getActiveBook(context)) }
    var ownerName by remember { mutableStateOf(FarmBookPrefs.getOwnerName(context)) }
    val detectedBackups = remember { BackupManager.detectAvailableBackups(context) }
    val appScope = rememberCoroutineScope()

    var currentScreen by rememberSaveable { mutableStateOf("SPLASH") }
    var showSettingsCard by rememberSaveable { mutableStateOf(false) }
    var selectedFarmLedgerId by rememberSaveable { mutableStateOf<Int?>(null) }
    var farmsResetNonce by rememberSaveable { mutableIntStateOf(0) }
    var reportInitialBookMode by rememberSaveable { mutableStateOf("FARM") }
    var showAddWorkerDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(ReminderScheduler.isEnabled(context)) }
    var promptedWeatherPerms by rememberSaveable { mutableStateOf(FarmBookPrefs.hasPromptedWeatherPerms(context)) }

    var appLockEnabled by remember { mutableStateOf(AppLockManager.isLockEnabled(context)) }
    val biometricAvailable = remember { AppLockManager.canUseBiometric(context) }
    var biometricEnabled by remember { mutableStateOf(AppLockManager.isBiometricEnabled(context)) }
    var isAppLocked by remember { mutableStateOf(AppLockManager.isLockEnabled(context)) }
    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var pendingWelcomeDecrypt by remember { mutableStateOf<Pair<java.io.File, String?>?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (appLockEnabled) {
                        AppLockManager.recordBackgroundTimestamp(context)
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (appLockEnabled && AppLockManager.shouldRelockOnForeground(context)) {
                        isAppLocked = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val weatherPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            results[Manifest.permission.POST_NOTIFICATIONS]
                ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        } else true
        val locGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
        if (locGranted) {
            FarmBookPrefs.setLocationAdvisoriesEnabled(context, true)
        }
        if (notifGranted || locGranted) {
            ReminderScheduler.scheduleDaily(context)
            CropCycleScheduler.scheduleDaily(context)
            runCatching {
                val intent = Intent(context, CropCycleNotificationService::class.java).apply {
                    putExtra(CropCycleNotificationService.EXTRA_FORCE_WEATHER_REFRESH, locGranted)
                }
                context.startService(intent)
            }
        }
    }

    LaunchedEffect(currentScreen) {
        if (currentScreen == "MAIN" && !promptedWeatherPerms) {
            promptedWeatherPerms = true
            FarmBookPrefs.markWeatherPermsPrompted(context)
            val missing = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                missing.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (missing.isNotEmpty()) {
                weatherPermissionsLauncher.launch(missing.toTypedArray())
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.scheduleDaily(context)
            CropCycleScheduler.scheduleDaily(context)
            runCatching { context.startService(Intent(context, CropCycleNotificationService::class.java)) }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        FarmBookPrefs.setLocationAdvisoriesEnabled(context, granted)
        if (granted) {
            CropCycleScheduler.scheduleDaily(context)
            runCatching {
                val intent = Intent(context, CropCycleNotificationService::class.java).apply {
                    putExtra(CropCycleNotificationService.EXTRA_FORCE_WEATHER_REFRESH, true)
                }
                context.startService(intent)
            }
        }
        Toast.makeText(
            context,
            if (granted) "Location enabled for local weather advisories" else "Location permission denied",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (status != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun requestLocationPermissionIfNeeded() {
        val status = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (status != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        } else {
            FarmBookPrefs.setLocationAdvisoriesEnabled(context, true)
            Toast.makeText(context, "Location advisories active", Toast.LENGTH_SHORT).show()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (initialState == "SPLASH" || targetState == "SPLASH") {
                        fadeIn(tween(320)) togetherWith fadeOut(tween(240))
                    } else if (targetState == "MAIN") {
                        (slideInHorizontally(tween(260)) { -it / 4 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(200)))
                    }
                },
                label = "screenTransition"
            ) { screen ->
                when (screen) {
            "SPLASH" -> {
                AnimatedSplashScreen(
                    onFinished = {
                        currentScreen = if (FarmBookPrefs.hasCompletedOnboarding(context)) "MAIN" else "WELCOME"
                    }
                )
            }
            "WELCOME" -> {
                WelcomeScreen(
                    currentLanguage = currentLanguage,
                    onLanguageSelected = { lang ->
                        currentLanguage = lang
                        LanguagePrefs.setLanguage(context, lang)
                    },
                    initialOwnerName = ownerName,
                    initialFarmGroupName = FarmBookPrefs.getFarmGroupName(context),
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    contractFarmingEnabled = contractFarmingEnabled,
                    onContractFarmingToggle = { enabled ->
                        contractFarmingEnabled = enabled
                        FarmBookPrefs.setContractFarmingEnabled(context, enabled)
                    },
                    initialBookName = activeBook,
                    detectedBackups = detectedBackups,
                    onRestoreDetectedBackup = { detected ->
                        appScope.launch(Dispatchers.IO) {
                            val outcome = BackupManager.restoreFromFileWithOutcome(context, detected.file)
                            withContext(Dispatchers.Main) {
                                when (outcome) {
                                    is BackupRestoreOutcome.Success -> {
                                        Toast.makeText(context, "Restored ${detected.name}!", Toast.LENGTH_LONG).show()
                                        FarmBookPrefs.setOnboardingCompleted(context, true)
                                        currentScreen = "MAIN"
                                    }
                                    is BackupRestoreOutcome.PasswordRequired -> {
                                        pendingWelcomeDecrypt = detected.file to null
                                    }
                                    is BackupRestoreOutcome.InvalidPassword -> {
                                        pendingWelcomeDecrypt = detected.file to "Incorrect backup password"
                                    }
                                    is BackupRestoreOutcome.InvalidFormat -> {
                                        Toast.makeText(context, "Could not restore backup file", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        }
                    },
                    onRequestNotificationPermission = { requestNotificationPermissionIfNeeded() },
                    onRequestLocationPermission = { requestLocationPermissionIfNeeded() },
                    onCreateInitialFarm = { farm -> viewModel.saveFarm(farm) },
                    onStartNewBook = { bookName, enteredOwner ->
                        FarmBookPrefs.setActiveBook(context, bookName)
                        FarmBookPrefs.setFarmGroupName(context, bookName)
                        FarmBookPrefs.setOwnerName(context, enteredOwner)
                        FarmBookPrefs.setOnboardingCompleted(context, true)
                        ownerName = FarmBookPrefs.getOwnerName(context)
                        books = FarmBookPrefs.getBooks(context)
                        activeBook = FarmBookPrefs.getActiveBook(context)
                        requestNotificationPermissionIfNeeded()
                        currentScreen = "MAIN"
                    },
                    onRestoreCloudSync = {
                        FarmBookPrefs.setOnboardingCompleted(context, true)
                        currentScreen = "MAIN"
                        showBackupDialog = true
                    }
                )
            }
            "FARMS" -> {
                FarmsScreen(
                    viewModel = viewModel,
                    initialFarmId = selectedFarmLedgerId,
                    onBack = {
                        selectedFarmLedgerId = null
                        currentScreen = "MAIN"
                    }
                )
            }
            "MY_CROPS" -> {
                MyCropsScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = "MAIN" },
                    onOpenFarm = { farmId ->
                        selectedFarmLedgerId = farmId
                        currentScreen = "FARMS"
                    }
                )
            }
            "LABOUR" -> {
                BackHandler { currentScreen = "MAIN" }
                com.farm.hisab.ui.components.AmbientGlassBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            TopAppBar(
                                title = { Text(strings.navLabour, fontWeight = FontWeight.Bold, color = ForestPrimary) },
                                navigationIcon = {
                                    IconButton(onClick = { currentScreen = "MAIN" }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = GlassCardElevated)
                            )
                        }
                    ) { pad ->
                        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                            LabourHubScreen(
                                viewModel = viewModel,
                                onSelectWorker = { worker ->
                                    viewModel.selectWorker(worker.id)
                                    currentScreen = "WORKER_REGISTER"
                                }
                            )
                        }
                    }
                }
            }
            "PARTIES" -> {
                BackHandler { currentScreen = "MAIN" }
                com.farm.hisab.ui.components.AmbientGlassBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            TopAppBar(
                                title = { Text(strings.navParties, fontWeight = FontWeight.Bold, color = ForestPrimary) },
                                navigationIcon = {
                                    IconButton(onClick = { currentScreen = "MAIN" }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = GlassCardElevated)
                            )
                        }
                    ) { pad ->
                        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                            KhataScreen(
                                viewModel = viewModel,
                                contractFarmingEnabled = contractFarmingEnabled,
                                onOpenContracts = { currentScreen = "CONTRACTS" }
                            )
                        }
                    }
                }
            }
            "REPORTS" -> {
                BackHandler { currentScreen = "MAIN" }
                com.farm.hisab.ui.components.AmbientGlassBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            TopAppBar(
                                title = { Text(strings.navReports, fontWeight = FontWeight.Bold, color = ForestPrimary) },
                                navigationIcon = {
                                    IconButton(onClick = { currentScreen = "MAIN" }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = GlassCardElevated)
                            )
                        }
                    ) { pad ->
                        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                            ReportsScreen(viewModel = viewModel, initialBookMode = reportInitialBookMode)
                        }
                    }
                }
            }
            "CROPS" -> {
                CropsScreen(viewModel = viewModel, onBack = { currentScreen = "MAIN" })
            }
            "CONTRACTS" -> {
                ContractsScreen(viewModel = viewModel, onBack = { currentScreen = "MAIN" })
            }
            "WORKER_REGISTER" -> {
                val worker = selectedWorker
                if (worker != null) {
                    WorkerRegisterScreen(
                        worker = worker,
                        viewModel = viewModel,
                        onBack = { currentScreen = "MAIN" },
                        onOpenReport = { currentScreen = "WORKER_REPORT" }
                    )
                } else {
                    currentScreen = "MAIN"
                }
            }
            "WORKER_REPORT" -> {
                val worker = selectedWorker
                if (worker != null) {
                    WorkerReportScreen(
                        worker = worker,
                        viewModel = viewModel,
                        onBack = { currentScreen = "WORKER_REGISTER" }
                    )
                } else {
                    currentScreen = "MAIN"
                }
            }
            else -> {
                var lastBackPressMs by remember { mutableLongStateOf(0L) }
                BackHandler(enabled = !showSettingsCard) {
                    if (selectedTab != 0) {
                        viewModel.setCurrentTab(0)
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastBackPressMs < 2000L) {
                            (context as? android.app.Activity)?.finish()
                        } else {
                            lastBackPressMs = now
                            Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                com.farm.hisab.ui.components.AmbientGlassBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {},
                        bottomBar = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = GridSpacing.sm, vertical = GridSpacing.xs),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(GridSpacing.pillRadius),
                                    color = GlassCardElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            colors = listOf(GlassBorder, CardBorder.copy(alpha = 0.40f))
                                        )
                                    ),
                                    shadowElevation = 16.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .padding(horizontal = GridSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val tabs = listOf(
                                            Triple(0, Icons.Rounded.Home, strings.navHome),
                                            Triple(1, Icons.AutoMirrored.Rounded.ReceiptLong, strings.navKhata),
                                            Triple(2, Icons.Rounded.Landscape, strings.navMyFarms),
                                            Triple(3, Icons.Rounded.Groups, strings.navLabour)
                                        )
                                        tabs.forEach { (index, icon, label) ->
                                            val isSelected = selectedTab == index
                                            val pillBg = if (isSelected) ForestPrimary else Color.Transparent
                                            val tint = if (isSelected) Color.White else SlateInk.copy(alpha = 0.72f)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(pillBg)
                                                    .clickable {
                                                        if (index == 2) {
                                                            selectedFarmLedgerId = null
                                                            farmsResetNonce++
                                                        }
                                                        viewModel.setCurrentTab(index)
                                                    },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = tint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = label,
                                                    color = tint,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Transparent)
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val forward = targetState > initialState
                                (slideInHorizontally(tween(240)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(180)))
                            },
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                0 -> LandingScreen(
                                    viewModel = viewModel,
                                    activeBook = activeBook,
                                    books = books,
                                    onSelectBook = { bookName ->
                                        FarmBookPrefs.setActiveBook(context, bookName)
                                        books = FarmBookPrefs.getBooks(context)
                                        activeBook = FarmBookPrefs.getActiveBook(context)
                                    },
                                    ownerName = ownerName,
                                    contractFarmingEnabled = contractFarmingEnabled,
                                    onNavigateTab = { viewModel.setCurrentTab(it) },
                                    onOpenFarms = {
                                        selectedFarmLedgerId = null
                                        farmsResetNonce++
                                        viewModel.setCurrentTab(2)
                                    },
                                    onOpenMyCrops = {
                                        currentScreen = "MY_CROPS"
                                    },
                                    onOpenFarmLedger = { farmId ->
                                        selectedFarmLedgerId = farmId
                                        currentScreen = "FARMS"
                                    },
                                    onOpenLabour = { viewModel.setCurrentTab(3) },
                                    onOpenParties = { currentScreen = "PARTIES" },
                                    onOpenReports = {
                                        reportInitialBookMode = "FARM"
                                        currentScreen = "REPORTS"
                                    },
                                    onOpenContracts = { currentScreen = "CONTRACTS" },
                                    onOpenBackup = { showBackupDialog = true },
                                    onOpenHelp = { currentScreen = "WELCOME" },
                                    onOpenSettings = { showSettingsCard = true }
                                )
                                1 -> LedgerHubScreen(
                                    viewModel = viewModel,
                                    contractFarmingEnabled = contractFarmingEnabled,
                                    onOpenContracts = { currentScreen = "CONTRACTS" },
                                    onOpenReportsFull = { mode ->
                                        reportInitialBookMode = mode
                                        currentScreen = "REPORTS"
                                    },
                                    onOpenFarmDetail = { farmId ->
                                        selectedFarmLedgerId = farmId
                                        currentScreen = "FARMS"
                                    },
                                    onOpenSettings = { showSettingsCard = true }
                                )
                                2 -> FarmsAndCropsHubScreen(
                                    viewModel = viewModel,
                                    initialFarmId = selectedFarmLedgerId,
                                    resetNonce = farmsResetNonce,
                                    onOpenSettings = { showSettingsCard = true }
                                )
                                else -> Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                    LabourHubScreen(
                                        viewModel = viewModel,
                                        onSelectWorker = { worker ->
                                            viewModel.selectWorker(worker.id)
                                            currentScreen = "WORKER_REGISTER"
                                        },
                                        onOpenSettings = { showSettingsCard = true }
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

            // Card-style Settings modal overlay (slides up like a card)
            AnimatedVisibility(
                visible = showSettingsCard,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable { showSettingsCard = false }
                )
            }
            AnimatedVisibility(
                visible = showSettingsCard,
                enter = slideInVertically(tween(300)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                BackHandler { showSettingsCard = false }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.90f)
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = CanvasBg,
                    shadowElevation = 16.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(CardBorder)
                            )
                        }
                        MoreScreen(
                            currentLanguage = currentLanguage,
                            themeMode = themeMode,
                            reminderEnabled = reminderEnabled,
                            appLockEnabled = appLockEnabled,
                            biometricEnabled = biometricEnabled,
                            biometricAvailable = biometricAvailable,
                            onBack = { showSettingsCard = false },
                            onCycleTheme = {
                                val next = when (themeMode) {
                                    "LIGHT" -> "DARK"
                                    "DARK" -> "SYSTEM"
                                    else -> "LIGHT"
                                }
                                onThemeModeChange(next)
                            },
                            onOpenBackup = { showBackupDialog = true },
                            onOpenLanguage = { showLanguageDialog = true },
                            onToggleReminder = {
                                val next = !reminderEnabled
                                reminderEnabled = next
                                ReminderScheduler.setEnabled(context, next)
                                if (next) requestNotificationPermissionIfNeeded()
                            },
                            onToggleAppLock = { wantEnabled ->
                                pinDialogMode = if (wantEnabled) PinDialogMode.SET else PinDialogMode.DISABLE
                            },
                            onToggleBiometric = { wantEnabled ->
                                if (wantEnabled && !biometricAvailable) {
                                    Toast.makeText(context, "Biometric unlock unavailable on this device", Toast.LENGTH_SHORT).show()
                                } else {
                                    biometricEnabled = wantEnabled
                                    AppLockManager.setBiometricEnabled(context, wantEnabled)
                                }
                            },
                            onChangePin = { pinDialogMode = PinDialogMode.CHANGE },
                            onCheckUpdate = { showUpdateDialog = true }
                        )
                    }
                }
            }
        }

        pinDialogMode?.let { mode ->
            PinSetupDialog(
                mode = mode,
                onDismiss = { pinDialogMode = null },
                onCompleted = { enabled ->
                    appLockEnabled = enabled
                    if (!enabled) {
                        biometricEnabled = false
                    }
                    pinDialogMode = null
                    Toast.makeText(
                        context,
                        when (mode) {
                            PinDialogMode.SET -> "App Lock enabled"
                            PinDialogMode.CHANGE -> "App Lock PIN updated"
                            PinDialogMode.DISABLE -> "App Lock disabled"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }

        pendingWelcomeDecrypt?.let { (file, errText) ->
            BackupPasswordDialog(
                title = "Decrypt Backup",
                subtitle = "Enter the password used when this backup was created.",
                requireConfirm = false,
                errorText = errText,
                onDismiss = { pendingWelcomeDecrypt = null },
                onSubmit = { password ->
                    appScope.launch(Dispatchers.IO) {
                        val outcome = BackupManager.restoreFromFileWithOutcome(context, file, password)
                        withContext(Dispatchers.Main) {
                            when (outcome) {
                                is BackupRestoreOutcome.Success -> {
                                    pendingWelcomeDecrypt = null
                                    Toast.makeText(context, "Restored ${file.name}!", Toast.LENGTH_LONG).show()
                                    FarmBookPrefs.setOnboardingCompleted(context, true)
                                    currentScreen = "MAIN"
                                }
                                is BackupRestoreOutcome.InvalidPassword -> {
                                    pendingWelcomeDecrypt = file to "Incorrect backup password"
                                }
                                else -> {
                                    pendingWelcomeDecrypt = null
                                    Toast.makeText(context, "Could not restore backup file", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }
            )
        }

        if (showAddWorkerDialog) {
            AddWorkerDialog(
                onDismiss = { showAddWorkerDialog = false },
                onSave = { name, phone, type, rate, joiningDate ->
                    viewModel.saveWorker(Worker(name = name, phone = phone, type = type, rate = rate, joiningDate = joiningDate))
                    showAddWorkerDialog = false
                }
            )
        }

        if (showUpdateDialog) {
            AppUpdateDialog(onDismiss = { showUpdateDialog = false })
        }

        if (showBackupDialog) {
            GoogleDriveBackupDialog(onDismiss = { showBackupDialog = false })
        }

        if (showLanguageDialog) {
            AlertDialog(
                onDismissRequest = { showLanguageDialog = false },
                containerColor = CardSurface,
                title = { Text(strings.language, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = currentLanguage == lang
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        currentLanguage = lang
                                        LanguagePrefs.setLanguage(context, lang)
                                        showLanguageDialog = false
                                    },
                                color = if (selected) ForestPrimary else SubtleSurface
                            ) {
                                Text(
                                    text = lang.nativeName,
                                    modifier = Modifier.padding(12.dp),
                                    color = if (selected) Color.White else SlateInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
fun GoogleDriveBackupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var schedule by remember { mutableStateOf(BackupManager.getSchedule(context)) }
    var encryptionEnabled by remember { mutableStateOf(BackupManager.isEncryptionEnabled(context)) }
    var lastBackup by remember { mutableStateOf(BackupManager.getLastBackupTime(context)) }
    var lastBackupSize by remember { mutableStateOf(BackupManager.getLastBackupSize(context)) }
    var isSyncing by remember { mutableStateOf(false) }
    var isDriveConnected by remember { mutableStateOf(GoogleDriveOAuthHelper.isConnected(context)) }
    var pendingDriveAction by remember { mutableStateOf<String?>(null) }

    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Pending password action for exporting (never persisted to disk)
    var pendingEncryptCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    // Pending password action for decrypting an encrypted backup
    var pendingDecryptPayload by remember { mutableStateOf<Triple<String, String?, () -> Unit>?>(null) }

    fun withOptionalExportPassword(block: (String?) -> Unit) {
        if (encryptionEnabled) {
            pendingEncryptCallback = { password -> block(password) }
        } else {
            block(null)
        }
    }

    fun handleRestoreOutcome(outcome: BackupRestoreOutcome, successMsg: String, onRestored: () -> Unit = onDismiss) {
        when (outcome) {
            is BackupRestoreOutcome.Success -> {
                statusBanner = false to successMsg
                Toast.makeText(context, successMsg, Toast.LENGTH_LONG).show()
                onRestored()
            }
            is BackupRestoreOutcome.PasswordRequired -> {
                pendingDecryptPayload = Triple(outcome.rawPayload, null, onRestored)
            }
            is BackupRestoreOutcome.InvalidPassword -> {
                pendingDecryptPayload = Triple(outcome.rawPayload, "Incorrect backup password", onRestored)
            }
            is BackupRestoreOutcome.InvalidFormat -> {
                statusBanner = true to outcome.message
                Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun handleDriveResult(action: String, result: DriveBackupResult) {
        when (result) {
            is DriveBackupResult.Success -> {
                isDriveConnected = GoogleDriveOAuthHelper.isConnected(context)
                lastBackup = BackupManager.getLastBackupTime(context)
                lastBackupSize = BackupManager.getLastBackupSize(context)
                val msg = if (action == "UPLOAD") "Cloud backup saved to Google Drive!" else "Restored from Google Drive!"
                statusBanner = false to msg
                if (action == "RESTORE") onDismiss()
            }
            is DriveBackupResult.Unauthorized -> {
                isDriveConnected = false
                statusBanner = true to result.message
            }
            is DriveBackupResult.RateLimited -> {
                statusBanner = true to result.message
            }
            is DriveBackupResult.Error -> {
                statusBanner = true to result.message
            }
        }
    }

    fun executeDriveAction(action: String, token: String, passphrase: String? = null) {
        scope.launch {
            isSyncing = true
            if (action == "UPLOAD") {
                val result = withContext(Dispatchers.IO) {
                    BackupManager.backupToGoogleDrive(context, token, passphrase = passphrase)
                }
                isSyncing = false
                handleDriveResult(action, result)
            } else {
                val dl = withContext(Dispatchers.IO) {
                    BackupManager.downloadBackupFromGoogleDrive(context, token)
                }
                if (dl is DriveBackupResult.Success) {
                    val outcome = withContext(Dispatchers.IO) {
                        BackupManager.restoreFromJsonWithOutcome(context, dl.payload.orEmpty())
                    }
                    isSyncing = false
                    if (outcome is BackupRestoreOutcome.Success) {
                        AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "OK", "Cloud restore succeeded")
                    }
                    handleRestoreOutcome(outcome, "Restored from Google Drive!")
                } else {
                    isSyncing = false
                    handleDriveResult(action, dl)
                }
            }
        }
    }

    val driveAuthConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingDriveAction ?: "UPLOAD"
        pendingDriveAction = null
        when (val outcome = GoogleDriveOAuthHelper.extractTokenFromIntent(context, activityResult.data)) {
            is DriveAuthOutcome.Authorized -> {
                isDriveConnected = true
                if (action == "UPLOAD") {
                    withOptionalExportPassword { pw -> executeDriveAction(action, outcome.accessToken, pw) }
                } else {
                    executeDriveAction(action, outcome.accessToken)
                }
            }
            is DriveAuthOutcome.Failed -> {
                statusBanner = true to outcome.message
            }
            is DriveAuthOutcome.NeedsConsent -> Unit
        }
    }

    fun startDriveOAuthAction(action: String) {
        if (isSyncing) return
        statusBanner = null
        scope.launch {
            isSyncing = true
            val outcome = GoogleDriveOAuthHelper.requestAuthorization(context)
            isSyncing = false
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    isDriveConnected = true
                    if (action == "UPLOAD") {
                        withOptionalExportPassword { pw -> executeDriveAction(action, outcome.accessToken, pw) }
                    } else {
                        executeDriveAction(action, outcome.accessToken)
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    pendingDriveAction = action
                    driveAuthConsentLauncher.launch(
                        IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                    )
                }
                is DriveAuthOutcome.Failed -> {
                    statusBanner = true to outcome.message
                }
            }
        }
    }

    var pendingDocPassphrase by remember { mutableStateOf<String?>(null) }
    val saveToDriveOrStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val pw = pendingDocPassphrase
        pendingDocPassphrase = null
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                BackupManager.setLinkedBackupUri(context, uri)
                BackupManager.writeBackupToUri(context, uri, pw)
                withContext(Dispatchers.Main) {
                    lastBackup = BackupManager.getLastBackupTime(context)
                    lastBackupSize = BackupManager.getLastBackupSize(context)
                    statusBanner = false to if (!pw.isNullOrBlank()) {
                        "Encrypted backup saved! Remember your password to restore."
                    } else {
                        "Backup saved! Next time you restore, we'll open this same location."
                    }
                    Toast.makeText(context, "Backup saved! Location remembered for restore.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val restoreFromLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri: Uri? = result.data?.data
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val outcome = BackupManager.restoreFromUriWithOutcome(context, uri)
                if (outcome is BackupRestoreOutcome.Success && !BackupManager.hasLinkedUri(context)) {
                    BackupManager.setLinkedBackupUri(context, uri)
                }
                withContext(Dispatchers.Main) {
                    handleRestoreOutcome(outcome, "Backup restored successfully!") {
                        if (!BackupManager.hasLinkedUri(context)) {
                            BackupManager.setLinkedBackupUri(context, uri)
                        }
                        onDismiss()
                    }
                }
            }
        }
    }

    fun launchSaveToDriveDirectly(passphrase: String?) {
        scope.launch(Dispatchers.IO) {
            val file = BackupManager.createLocalBackupFile(context, passphrase)
            withContext(Dispatchers.Main) {
                lastBackup = BackupManager.getLastBackupTime(context)
                lastBackupSize = BackupManager.getLastBackupSize(context)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val driveIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    setPackage("com.google.android.apps.docs")
                }
                if (driveIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(driveIntent)
                    statusBanner = false to "Opened Google Drive. Pick your folder & tap Save — keep it safe for any new phone."
                } else {
                    val chooser = Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        },
                        "Save Backup Copy to Google Drive"
                    )
                    context.startActivity(chooser)
                }
            }
        }
    }

    fun launchRestoreSameLocation() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf("application/json", "text/plain", "application/octet-stream")
            )
            val savedUri = BackupManager.getLinkedBackupUri(context)
            if (savedUri != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, savedUri)
            }
        }
        restoreFromLocationLauncher.launch(intent)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Backup & Restore", fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, color = SlateInk) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                statusBanner?.let { (isErr, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isErr) AbsentTint else PresentTint
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isErr) AbsentRed else PresentGreen
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberTint,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HarvestAmber.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Tip: Enable password encryption below before saving backups to Google Drive. Remember the password — it cannot be recovered.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateInk
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (encryptionEnabled) ForestTint else SubtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Encrypt Backups (AES-256)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlateInk
                            )
                            Text(
                                text = if (encryptionEnabled) "Password asked on save. Auto-backup paused." else "Save backups locked with a password",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedInk
                            )
                        }
                        Switch(
                            checked = encryptionEnabled,
                            onCheckedChange = { enabled ->
                                encryptionEnabled = enabled
                                BackupManager.setEncryptionEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PresentGreen,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = CardBorder
                            )
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = SubtleSurface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Last Backup", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(lastBackup, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text("File Size", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(lastBackupSize, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ForestPrimary)
                        }
                    }
                }
                val detectedLocal = remember { BackupManager.detectAvailableBackups(context).firstOrNull() }
                if (detectedLocal != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ForestTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Detected Local Backup", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ForestPrimary)
                                Text("${detectedLocal.name} (${detectedLocal.sizeFormatted})", style = MaterialTheme.typography.labelSmall, color = SlateInk)
                            }
                            TextButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        val outcome = BackupManager.restoreFromFileWithOutcome(context, detectedLocal.file)
                                        withContext(Dispatchers.Main) {
                                            handleRestoreOutcome(outcome, "Restored ${detectedLocal.name}!") {}
                                        }
                                    }
                                }
                            ) {
                                Text("Restore", fontWeight = FontWeight.Bold, color = ForestPrimary)
                            }
                        }
                    }
                }
                Text("Auto-Backup Schedule", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MutedInk)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SubtleSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    BackupSchedule.entries.forEach { s ->
                        val active = schedule == s
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    schedule = s
                                    BackupManager.setSchedule(context, s)
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) CardSurface else Color.Transparent
                        ) {
                            Text(
                                text = s.name.lowercase().replaceFirstChar { it.uppercase() },
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) ForestPrimary else MutedInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (isSyncing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ForestPrimary)
                }
                // Primary Backup Actions (Save Local + Save Copy to Google Drive)
                Button(
                    onClick = {
                        withOptionalExportPassword { pw ->
                            scope.launch {
                                isSyncing = true
                                withContext(Dispatchers.IO) {
                                    BackupManager.createLocalBackupFile(context, pw)
                                    BackupManager.syncToLinkedUri(context, pw)
                                }
                                lastBackup = BackupManager.getLastBackupTime(context)
                                lastBackupSize = BackupManager.getLastBackupSize(context)
                                isSyncing = false
                                statusBanner = false to if (!pw.isNullOrBlank()) {
                                    "Encrypted local backup saved ($lastBackupSize). Remember your password to restore."
                                } else {
                                    "Local backup saved ($lastBackupSize). Now tap 'Save Copy to Google Drive' below to keep a safe cloud copy."
                                }
                                Toast.makeText(context, "Saved! Advice: keep a copy in Google Drive.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Local Backup", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        withOptionalExportPassword { pw -> launchSaveToDriveDirectly(pw) }
                    },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = PresentGreen),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Copy in Google Drive", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        withOptionalExportPassword { pw ->
                            pendingDocPassphrase = pw
                            saveToDriveOrStorageLauncher.launch("farmhisab_backup.json")
                        }
                    },
                    enabled = !isSyncing,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ForestPrimary),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Choose Drive Folder (Remembered)", fontWeight = FontWeight.Bold, color = ForestPrimary, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { launchRestoreSameLocation() },
                    border = androidx.compose.foundation.BorderStroke(1.dp, HarvestAmber),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (BackupManager.hasLinkedUri(context)) "Restore from Saved Location" else "Restore from Google Drive / File",
                        color = TemporaryOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                HorizontalDivider(color = CardBorder)

                // Isolated Google Drive Sync Section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SubtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Google Drive Sync (Optional)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SlateInk
                        )
                        OutlinedButton(
                            onClick = { startDriveOAuthAction("UPLOAD") },
                            enabled = !isSyncing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isDriveConnected) "Backup to Google Drive (Connected)" else "Connect & Backup to Google Drive")
                        }
                        OutlinedButton(
                            onClick = { startDriveOAuthAction("RESTORE") },
                            enabled = !isSyncing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Restore from Google Drive")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    pendingEncryptCallback?.let { onPasswordReady ->
        BackupPasswordDialog(
            title = "Encrypt Backup",
            subtitle = "Choose a password (6+ characters). It is never saved, so keep it safe to restore later.",
            requireConfirm = true,
            onDismiss = { pendingEncryptCallback = null },
            onSubmit = { password ->
                pendingEncryptCallback = null
                onPasswordReady(password)
            }
        )
    }

    pendingDecryptPayload?.let { (rawPayload, errText, onRestored) ->
        BackupPasswordDialog(
            title = "Decrypt Backup",
            subtitle = "This backup is encrypted. Enter the password to restore your farm records.",
            requireConfirm = false,
            errorText = errText,
            onDismiss = { pendingDecryptPayload = null },
            onSubmit = { password ->
                scope.launch(Dispatchers.IO) {
                    val outcome = BackupManager.restoreFromJsonWithOutcome(context, rawPayload, password)
                    withContext(Dispatchers.Main) {
                        if (outcome is BackupRestoreOutcome.Success) {
                            pendingDecryptPayload = null
                            AppHealthMonitor.recordEvent(context, "RESTORE", "OK", "Encrypted backup restored")
                            statusBanner = false to "Encrypted backup restored!"
                            Toast.makeText(context, "Backup restored successfully!", Toast.LENGTH_LONG).show()
                            onRestored()
                        } else if (outcome is BackupRestoreOutcome.InvalidPassword) {
                            pendingDecryptPayload = Triple(rawPayload, "Incorrect backup password", onRestored)
                        } else {
                            pendingDecryptPayload = null
                            val msg = (outcome as? BackupRestoreOutcome.InvalidFormat)?.message ?: "Could not restore backup"
                            statusBanner = true to msg
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun AppUpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var statusText by remember { mutableStateOf("Checking for updates...") }
    var releaseUrl by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            fun extractVersion(raw: String): String {
                val match = Regex("(\\d+(?:\\.\\d+)+)").find(raw)
                return match?.value ?: ""
            }

            fun parseVersionParts(v: String): List<Int> =
                extractVersion(v).split(".").map { it.toIntOrNull() ?: 0 }

            fun isNewer(remote: String, local: String): Boolean {
                val r = parseVersionParts(remote)
                val l = parseVersionParts(local)
                if (r.isEmpty()) return false
                val maxLen = maxOf(r.size, l.size)
                for (i in 0 until maxLen) {
                    val rv = r.getOrElse(i) { 0 }
                    val lv = l.getOrElse(i) { 0 }
                    if (rv != lv) return rv > lv
                }
                return false
            }

            fun sanitizeReleaseUrl(candidate: String?): String {
                val fallback = "https://github.com/sakhanamit/FarmHisab/releases"
                val cleaned = candidate?.trim().orEmpty()
                return if (cleaned.startsWith("https://github.com/sakhanamit/FarmHisab", ignoreCase = true)) {
                    cleaned
                } else {
                    fallback
                }
            }

            fun fetchLatestVersion(): Pair<String, String>? {
                // 1. Try GitHub latest release
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL("https://api.github.com/repos/sakhanamit/FarmHisab/releases/latest").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "FarmHisab-Android")
                    }
                    if (conn.responseCode == 200) {
                        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                        val ver = extractVersion(json.optString("tag_name", ""))
                        val htmlUrl = sanitizeReleaseUrl(json.optString("html_url", ""))
                        if (ver.isNotBlank()) return ver to htmlUrl
                    }
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }

                // 2. Try all GitHub tags and pick the highest semantic version
                conn = null
                try {
                    conn = (URL("https://api.github.com/repos/sakhanamit/FarmHisab/tags").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "FarmHisab-Android")
                    }
                    if (conn.responseCode == 200) {
                        val arr = org.json.JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                        var bestVer = ""
                        for (i in 0 until arr.length()) {
                            val ver = extractVersion(arr.getJSONObject(i).optString("name", ""))
                            if (ver.isNotBlank() && (bestVer.isBlank() || isNewer(ver, bestVer))) {
                                bestVer = ver
                            }
                        }
                        if (bestVer.isNotBlank()) {
                            return bestVer to "https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk"
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }

                // 3. Fallback to raw build.gradle.kts on main (no API rate limit)
                conn = null
                try {
                    conn = (URL("https://raw.githubusercontent.com/sakhanamit/FarmHisab/main/app/build.gradle.kts").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
                        setRequestProperty("User-Agent", "FarmHisab-Android")
                    }
                    if (conn.responseCode == 200) {
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        val verMatch = Regex("versionName\\s*=\\s*\"([^\"]+)\"").find(text)
                        val ver = verMatch?.groupValues?.getOrNull(1)?.let { extractVersion(it) } ?: ""
                        if (ver.isNotBlank()) {
                            return ver to "https://github.com/sakhanamit/FarmHisab/raw/main/FarmHisab-release.apk"
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }

                return null
            }

            val found = fetchLatestVersion()
            if (found != null) {
                val (remoteVer, targetUrl) = found
                if (isNewer(remoteVer, BuildConfig.VERSION_NAME)) {
                    "New version v$remoteVer is available!" to sanitizeReleaseUrl(targetUrl)
                } else {
                    "You are on the latest version (v${BuildConfig.VERSION_NAME})." to "https://github.com/sakhanamit/FarmHisab/releases"
                }
            } else {
                "Unable to reach GitHub. Check your internet connection." to "https://github.com/sakhanamit/FarmHisab/releases"
            }
        }
        statusText = result.first
        releaseUrl = result.second
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("App Update", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ForestPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ForestPrimary)
                Text(statusText, style = MaterialTheme.typography.bodyMedium, color = SlateInk)
            }
        },
        confirmButton = {
            if (releaseUrl != null) {
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)))
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
                ) { Text("Open Releases") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = MutedInk) } }
    )
}

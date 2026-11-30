package com.farm.hisab

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
        enableEdgeToEdge()
        ReminderScheduler.scheduleDaily(this)
        setContent {
            FarmHisabTheme {
                FarmHisabApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmHisabApp(viewModel: FarmViewModel = viewModel()) {
    val selectedTab by viewModel.currentTab.collectAsState()
    val selectedWorker by viewModel.selectedWorker.collectAsState()
    val context = LocalContext.current

    var currentLanguage by remember { mutableStateOf(LanguagePrefs.getLanguage(context)) }
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }

    var currentScreen by remember { mutableStateOf("WELCOME") }
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(ReminderScheduler.isEnabled(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) ReminderScheduler.scheduleDaily(context)
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (status != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        when (currentScreen) {
            "WELCOME" -> {
                WelcomeScreen(
                    onContinue = {
                        requestNotificationPermissionIfNeeded()
                        currentScreen = "MAIN"
                    }
                )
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
                Scaffold(
                    containerColor = CanvasBg,
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = strings.appName,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 23.sp,
                                        letterSpacing = (-0.5).sp,
                                        color = ForestPrimary
                                    )
                                },
                                actions = {
                                    FilledTonalButton(
                                        onClick = { showAddWorkerDialog = true },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = ForestTint,
                                            contentColor = ForestPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Worker", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }

                                    Box {
                                        IconButton(onClick = { showOverflowMenu = true }) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = SlateInk)
                                        }
                                        DropdownMenu(
                                            expanded = showOverflowMenu,
                                            onDismissRequest = { showOverflowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("${strings.language}: ${currentLanguage.nativeName}") },
                                                leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, tint = ForestPrimary) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showLanguageDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.backupDrive) },
                                                leadingIcon = { Icon(Icons.Default.CloudUpload, contentDescription = null, tint = ForestPrimary) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showBackupDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Check for App Update") },
                                                leadingIcon = { Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = ForestPrimary) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showUpdateDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(if (reminderEnabled) "Daily Reminder: ON (7 PM)" else "Daily Reminder: OFF") },
                                                leadingIcon = {
                                                    Icon(
                                                        if (reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                                        contentDescription = null,
                                                        tint = if (reminderEnabled) HarvestAmber else MutedInk
                                                    )
                                                },
                                                onClick = {
                                                    val next = !reminderEnabled
                                                    reminderEnabled = next
                                                    ReminderScheduler.setEnabled(context, next)
                                                    if (next) requestNotificationPermissionIfNeeded()
                                                    Toast.makeText(
                                                        context,
                                                        if (next) "Daily 7:00 PM reminder enabled" else "Daily reminder disabled",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    showOverflowMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Welcome & Guide") },
                                                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = HarvestAmber) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    currentScreen = "WELCOME"
                                                }
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
                            )
                            HorizontalDivider(color = CardBorder, thickness = 1.dp)
                        }
                    },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = CardBorder, thickness = 1.dp)
                            NavigationBar(containerColor = CardSurface, tonalElevation = 0.dp) {
                                val itemColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestPrimary,
                                    selectedTextColor = ForestPrimary,
                                    indicatorColor = ForestTint,
                                    unselectedIconColor = MutedInk,
                                    unselectedTextColor = MutedInk
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { viewModel.setCurrentTab(0) },
                                    icon = { Icon(Icons.Default.Home, contentDescription = strings.navHome) },
                                    label = { Text(strings.navHome, maxLines = 1) },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { viewModel.setCurrentTab(1) },
                                    icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = strings.navFarmHisab) },
                                    label = { Text(strings.navFarmHisab, maxLines = 1) },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { viewModel.setCurrentTab(2) },
                                    icon = { Icon(Icons.Default.Groups, contentDescription = strings.navLabour) },
                                    label = { Text(strings.navLabour, maxLines = 1) },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 3,
                                    onClick = { viewModel.setCurrentTab(3) },
                                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.navKhata) },
                                    label = { Text(strings.navKhata, maxLines = 1) },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 4,
                                    onClick = { viewModel.setCurrentTab(4) },
                                    icon = { Icon(Icons.Default.Assessment, contentDescription = strings.navReports) },
                                    label = { Text(strings.navReports, maxLines = 1) },
                                    colors = itemColors
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CanvasBg)
                            .padding(innerPadding)
                    ) {
                        val openWorker: (Worker) -> Unit = { worker ->
                            viewModel.selectWorker(worker.id)
                            currentScreen = "WORKER_REGISTER"
                        }
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(durationMillis = 180),
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                0 -> LandingScreen(
                                    viewModel = viewModel,
                                    onNavigateTab = { viewModel.setCurrentTab(it) },
                                    onOpenCrops = { currentScreen = "CROPS" },
                                    onOpenContracts = { currentScreen = "CONTRACTS" },
                                    onOpenBackup = { showBackupDialog = true },
                                    onAddWorker = { showAddWorkerDialog = true },
                                    onSelectWorker = openWorker
                                )
                                1 -> FarmHisabScreen(viewModel = viewModel)
                                2 -> LabourHubScreen(viewModel = viewModel, onSelectWorker = openWorker)
                                3 -> KhataScreen(viewModel = viewModel, onOpenContracts = { currentScreen = "CONTRACTS" })
                                4 -> ReportsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }

        if (showAddWorkerDialog) {
            AddWorkerDialog(
                onDismiss = { showAddWorkerDialog = false },
                onSave = { name, phone, type, rate ->
                    viewModel.saveWorker(Worker(name = name, phone = phone, type = type, rate = rate))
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
                title = { Text(strings.language, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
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
    var lastBackup by remember { mutableStateOf(BackupManager.getLastBackupTime(context)) }

    val saveToDriveOrStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                BackupManager.setLinkedBackupUri(context, uri)
                BackupManager.writeBackupToUri(context, uri)
                withContext(Dispatchers.Main) {
                    lastBackup = BackupManager.getLastBackupTime(context)
                    Toast.makeText(context, "Auto-sync backup linked & saved!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val ok = BackupManager.restoreFromUri(context, uri)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, if (ok) "Backup restored successfully!" else "Invalid backup file", Toast.LENGTH_LONG).show()
                    if (ok) onDismiss()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Backup & Restore", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = PresentTint) {
                    Text(
                        text = "Google Drive Auto-Backup & New-Device Auto-Restore is enabled via Android Backup.",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = PresentGreen
                    )
                }
                Text("Last manual/scheduled backup: $lastBackup", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                Text("Auto-Backup Schedule:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BackupSchedule.entries.forEach { s ->
                        FilterChip(
                            selected = schedule == s,
                            onClick = {
                                schedule = s
                                BackupManager.setSchedule(context, s)
                            },
                            label = { Text(s.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }
                Button(
                    onClick = { saveToDriveOrStorageLauncher.launch("FarmHisab_Backup.json") },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save to Google Drive / Files")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val file = BackupManager.createLocalBackupFile(context)
                            withContext(Dispatchers.Main) {
                                lastBackup = BackupManager.getLastBackupTime(context)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Upload Backup to Drive"))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share Backup to Drive")
                }
                TextButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restore from Backup File", color = HarvestAmber, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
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

            fun fetchLatestVersion(): Pair<String, String>? {
                // 1. Try GitHub latest release
                try {
                    val conn = (URL("https://api.github.com/repos/sakhanamit/FarmHisab/releases/latest").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "FarmHisab-Android")
                    }
                    if (conn.responseCode == 200) {
                        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                        val ver = extractVersion(json.optString("tag_name", ""))
                        val htmlUrl = json.optString("html_url", "https://github.com/sakhanamit/FarmHisab/releases")
                        if (ver.isNotBlank()) return ver to htmlUrl
                    }
                } catch (_: Exception) {}

                // 2. Try all GitHub tags and pick the highest semantic version
                try {
                    val conn = (URL("https://api.github.com/repos/sakhanamit/FarmHisab/tags").openConnection() as HttpURLConnection).apply {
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
                } catch (_: Exception) {}

                // 3. Fallback to raw build.gradle.kts on main (no API rate limit)
                try {
                    val conn = (URL("https://raw.githubusercontent.com/sakhanamit/FarmHisab/main/app/build.gradle.kts").openConnection() as HttpURLConnection).apply {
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
                } catch (_: Exception) {}

                return null
            }

            val found = fetchLatestVersion()
            if (found != null) {
                val (remoteVer, targetUrl) = found
                if (isNewer(remoteVer, BuildConfig.VERSION_NAME)) {
                    "New version v$remoteVer is available!" to targetUrl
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
        title = { Text("App Update", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary) },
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

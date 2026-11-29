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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.farm.hisab.ui.components.AddWorkerDialog
import com.farm.hisab.ui.screens.*
import com.farm.hisab.ui.theme.*
import kotlinx.coroutines.Dispatchers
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

    var currentScreen by remember { mutableStateOf("WELCOME") }
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(ReminderScheduler.isEnabled(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.scheduleDaily(context)
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (status != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    when (currentScreen) {
        "WELCOME" -> {
            WelcomeScreen(
                onContinue = {
                    requestNotificationPermissionIfNeeded()
                    currentScreen = "MAIN"
                }
            )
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
                                    text = "FarmHisab",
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
                                            text = { Text("Check for App Update") },
                                            leadingIcon = { Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = ForestPrimary) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showUpdateDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (reminderEnabled) "Daily Reminder: ON (7 PM)"
                                                    else "Daily Reminder: OFF"
                                                )
                                            },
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
                                            text = { Text("Welcome & Thank You") },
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
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { viewModel.setCurrentTab(1) },
                                icon = { Icon(Icons.Default.Today, contentDescription = "Today") },
                                label = { Text("Today") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { viewModel.setCurrentTab(2) },
                                icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Hisab") },
                                label = { Text("Hisab") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { viewModel.setCurrentTab(3) },
                                icon = { Icon(Icons.Default.Groups, contentDescription = "Crew") },
                                label = { Text("Crew") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = selectedTab == 4,
                                onClick = { viewModel.setCurrentTab(4) },
                                icon = { Icon(Icons.Default.Assessment, contentDescription = "Reports") },
                                label = { Text("Reports") },
                                colors = itemColors
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (selectedTab == 3) {
                        ExtendedFloatingActionButton(
                            onClick = { showAddWorkerDialog = true },
                            icon = { Icon(Icons.Default.PersonAdd, contentDescription = "Add Worker") },
                            text = { Text("Add Worker", fontWeight = FontWeight.SemiBold) },
                            containerColor = ForestPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp)
                        )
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
                                onAddWorker = { showAddWorkerDialog = true },
                                onSelectWorker = openWorker
                            )
                            1 -> TodayScreen(viewModel = viewModel, onSelectWorker = openWorker)
                            2 -> HisabScreen(viewModel = viewModel, onSelectWorker = openWorker)
                            3 -> CrewScreen(viewModel = viewModel, onSelectWorker = openWorker)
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
}

@Composable
fun AppUpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var statusText by remember { mutableStateOf("Checking for updates...") }
    var releaseUrl by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            try {
                val url = URL("https://api.github.com/repos/sakhanamit/FarmHisab/releases/latest")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
                val code = conn.responseCode
                if (code == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", "").removePrefix("v")
                    val htmlUrl = json.optString("html_url", "https://github.com/sakhanamit/FarmHisab/releases")
                    if (tag.isNotBlank() && tag != BuildConfig.VERSION_NAME) {
                        "New version v$tag is available!" to htmlUrl
                    } else {
                        "You are on the latest version (v${BuildConfig.VERSION_NAME})." to htmlUrl
                    }
                } else {
                    "Installed version: v${BuildConfig.VERSION_NAME}. No newer release published yet." to "https://github.com/sakhanamit/FarmHisab/releases"
                }
            } catch (_: Exception) {
                "Installed version: v${BuildConfig.VERSION_NAME}. Connect to internet to check GitHub releases." to "https://github.com/sakhanamit/FarmHisab/releases"
            }
        }
        statusText = result.first
        releaseUrl = result.second
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text("App Update", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = ForestPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ForestPrimary)
                }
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
                ) {
                    Text("Open Releases")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MutedInk)
            }
        }
    )
}

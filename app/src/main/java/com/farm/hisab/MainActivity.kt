package com.farm.hisab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.farm.hisab.ui.components.AddWorkerDialog
import com.farm.hisab.ui.screens.*
import com.farm.hisab.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

    var currentScreen by remember { mutableStateOf("MAIN") }
    var showAddWorkerDialog by remember { mutableStateOf(false) }

    when (currentScreen) {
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
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Agriculture, contentDescription = null, tint = ForestPrimary)
                                Text(
                                    text = "FarmHisab",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = ForestPrimary
                                )
                            }
                        },
                        actions = {
                            FilledTonalIconButton(
                                onClick = { showAddWorkerDialog = true },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = ForestTint,
                                    contentColor = ForestPrimary
                                )
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add Worker")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = CardSurface)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = CardSurface, tonalElevation = 0.dp) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { viewModel.setCurrentTab(0) },
                            icon = { Icon(Icons.Default.Today, contentDescription = "Today") },
                            label = { Text("Today") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ForestPrimary,
                                selectedTextColor = ForestPrimary,
                                indicatorColor = ForestTint
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { viewModel.setCurrentTab(1) },
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Hisab") },
                            label = { Text("Hisab") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ForestPrimary,
                                selectedTextColor = ForestPrimary,
                                indicatorColor = ForestTint
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { viewModel.setCurrentTab(2) },
                            icon = { Icon(Icons.Default.Groups, contentDescription = "Crew") },
                            label = { Text("Crew") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ForestPrimary,
                                selectedTextColor = ForestPrimary,
                                indicatorColor = ForestTint
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { viewModel.setCurrentTab(3) },
                            icon = { Icon(Icons.Default.Assessment, contentDescription = "Reports") },
                            label = { Text("Reports") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ForestPrimary,
                                selectedTextColor = ForestPrimary,
                                indicatorColor = ForestTint
                            )
                        )
                    }
                },
                floatingActionButton = {
                    if (selectedTab == 2) {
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
                    when (selectedTab) {
                        0 -> TodayScreen(viewModel = viewModel, onSelectWorker = openWorker)
                        1 -> HisabScreen(viewModel = viewModel, onSelectWorker = openWorker)
                        2 -> CrewScreen(viewModel = viewModel, onSelectWorker = openWorker)
                        3 -> ReportsScreen(viewModel = viewModel)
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
}

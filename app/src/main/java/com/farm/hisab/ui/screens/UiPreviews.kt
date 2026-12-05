package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.theme.*

private val sampleFarms = listOf(
    FarmPlot(id = 1, name = "East Canal Plot", area = "6 Acres", location = "Rampur", tenure = "Owned", sharePercent = 100),
    FarmPlot(id = 2, name = "Tubewell Khet", area = "4.5 Bigha", location = "Kishanpur", tenure = "Shared", sharePercent = 50)
)

private val sampleCrops = listOf(
    CropSeason(id = 1, cropName = "Wheat", seasonName = "2026", farmId = 1, sowingDate = "15-11-2025"),
    CropSeason(id = 2, cropName = "Sugarcane", seasonName = "2026", farmId = 2, sowingDate = "10-02-2026"),
    CropSeason(id = 3, cropName = "Mustard", seasonName = "2026", farmId = 3, sowingDate = "01-11-2025")
)

private val sampleCropSummaries = listOf(
    CropProfitSummary(sampleCrops[0], income = 148000.0, expense = 42500.0, profit = 105500.0),
    CropProfitSummary(sampleCrops[1], income = 95000.0, expense = 38000.0, profit = 57000.0),
    CropProfitSummary(sampleCrops[2], income = 52000.0, expense = 19500.0, profit = 32500.0)
)

private val sampleTransactions = listOf(
    FarmTransaction(
        id = 1, date = "05-12-2026", type = "INCOME", farmId = 1, cropSeasonId = 1,
        category = "Wheat Sale", quantity = 40.0, rate = 2450.0,
        totalAmount = 98000.0, paidAmount = 98000.0, paymentStatus = "PAID"
    ),
    FarmTransaction(
        id = 2, date = "04-12-2026", type = "EXPENSE", farmId = null, cropSeasonId = null,
        category = "Diesel & Tractor", totalAmount = 4200.0, paidAmount = 4200.0, paymentStatus = "PAID"
    ),
    FarmTransaction(
        id = 3, date = "03-12-2026", type = "EXPENSE", farmId = 2, cropSeasonId = 2,
        category = "Urea & DAP", totalAmount = 6850.0, paidAmount = 3000.0, paymentStatus = "PART_PAID", dueDate = "15-12-2026"
    ),
    FarmTransaction(
        id = 4, date = "02-12-2026", type = "INCOME", farmId = 3, cropSeasonId = 3,
        category = "Mustard Sale", totalAmount = 52000.0, paidAmount = 52000.0, paymentStatus = "PAID"
    )
)

private val sampleAlerts = listOf(
    SmartAlert(
        id = "alert_1",
        title = "East Canal Plot • Wheat (Day 20)",
        message = "First crown-root irrigation & top-dress Urea due around Day 21.",
        severity = AlertSeverity.WARNING
    )
)

private val sampleWorkers = listOf(
    Worker(id = 1, name = "Ramesh Kumar", phone = "9876543210", type = "PERMANENT", rate = 14000.0),
    Worker(id = 2, name = "Suresh Yadav", phone = "9811223344", type = "TEMPORARY", rate = 450.0),
    Worker(id = 3, name = "Mahesh Singh", phone = "9900112233", type = "DRIVER", rate = 18000.0)
)

private val sampleDailyLogs = listOf(
    DailyLog(date = "2026-12-05", workerId = 1, attendance = 1.0, advancePaid = 0.0),
    DailyLog(date = "2026-12-05", workerId = 2, attendance = 0.5, advancePaid = 500.0),
    DailyLog(date = "2026-12-05", workerId = 3, attendance = 1.0, advancePaid = 0.0)
)

@Composable
private fun PreviewScaffoldShell(
    selectedTab: Int,
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val strings = stringsFor(AppLanguage.EN)
    FarmHisabTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            Scaffold(
                containerColor = CanvasBg,
                bottomBar = {
                    Surface(color = CardSurface, shadowElevation = 0.dp) {
                        Column {
                            HorizontalDivider(color = CardBorder, thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().height(60.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val tabs = listOf(
                                    Triple(0, Icons.Rounded.Home, "Home"),
                                    Triple(1, Icons.AutoMirrored.Rounded.ReceiptLong, "Ledger"),
                                    Triple(2, Icons.Rounded.Landscape, "Farms"),
                                    Triple(3, Icons.Rounded.Groups, "Crew")
                                )
                                tabs.forEach { (idx, icon, label) ->
                                    val isSelected = selectedTab == idx
                                    val tint = if (isSelected) ForestPrimary else MutedInk
                                    Column(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSelected) ForestTint else Color.Transparent)
                                                .padding(horizontal = 14.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = label,
                                            color = tint,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { pad ->
                Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                    content()
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeLight() {
    PreviewScaffoldShell(selectedTab = 0, themeMode = "LIGHT") {
        LandingScreenContent(
            transactions = sampleTransactions,
            cropSummaries = sampleCropSummaries,
            farms = sampleFarms,
            activeBook = "Chaudhary Farms",
            books = listOf("Chaudhary Farms", "Orchard Book"),
            onSelectBook = {},
            ownerName = "Amit",
            smartAlerts = sampleAlerts,
            strings = LocalAppStrings.current
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeDark() {
    PreviewScaffoldShell(selectedTab = 0, themeMode = "DARK") {
        LandingScreenContent(
            transactions = sampleTransactions,
            cropSummaries = sampleCropSummaries,
            farms = sampleFarms,
            activeBook = "Chaudhary Farms",
            books = listOf("Chaudhary Farms"),
            onSelectBook = {},
            ownerName = "Amit",
            smartAlerts = sampleAlerts,
            strings = LocalAppStrings.current
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewDailyBookLight() {
    PreviewScaffoldShell(selectedTab = 1, themeMode = "LIGHT") {
        FarmHisabScreenContent(
            transactions = sampleTransactions.filter { it.farmId == null },
            farms = sampleFarms,
            crops = sampleCrops,
            parties = emptyList(),
            categories = emptyList(),
            todayDate = "05-12-2026"
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewFarmsLight() {
    PreviewScaffoldShell(selectedTab = 2, themeMode = "LIGHT") {
        FarmsListContent(
            farms = sampleFarms,
            transactions = sampleTransactions,
            activeCrops = sampleCrops,
            embeddedInTab = true
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewCrewLight() {
    PreviewScaffoldShell(selectedTab = 3, themeMode = "LIGHT") {
        TodayScreenContent(
            selectedDate = "2026-12-05",
            todayDateString = "2026-12-05",
            workers = sampleWorkers,
            farms = sampleFarms,
            dailyLogs = sampleDailyLogs,
            todayStats = TodaySummaryStats(presentCount = 3, totalWorkers = 3, totalAdvanceGivenToday = 500.0)
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewSettingsLight() {
    val strings = stringsFor(AppLanguage.EN)
    FarmHisabTheme(themeMode = "LIGHT") {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            MoreScreen(
                currentLanguage = AppLanguage.EN,
                themeMode = "LIGHT",
                reminderEnabled = true,
                onBack = {},
                onCycleTheme = {},
                onOpenFarms = {},
                onOpenLabour = {},
                onOpenReports = {},
                onOpenBackup = {},
                onOpenLanguage = {},
                onToggleReminder = {},
                onCheckUpdate = {},
                onOpenWelcome = {}
            )
        }
    }
}

package com.farm.hisab.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.ui.theme.*

@Composable
fun LedgerHubScreen(
    viewModel: FarmViewModel,
    contractFarmingEnabled: Boolean,
    onOpenContracts: () -> Unit,
    onOpenReportsFull: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val strings = com.farm.hisab.LocalAppStrings.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = if (contractFarmingEnabled) {
        listOf(strings.dailyBook, strings.navParties, strings.navReports, strings.contracts)
    } else {
        listOf(strings.dailyBook, strings.navParties, strings.navReports)
    }
    if (subTab >= tabs.size) subTab = 0
    BackHandler(enabled = subTab != 0) { subTab = 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = subTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { subTab = idx },
                        color = if (active) CardSurface else Color.Transparent,
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else MutedInk
                        )
                    }
                }
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = subTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(220)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(180)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(160)))
                },
                label = "ledgerSubTab"
            ) { current ->
                when (current) {
                    0 -> FarmHisabScreen(viewModel = viewModel, onOpenReports = { subTab = 2 })
                    1 -> KhataScreen(
                        viewModel = viewModel,
                        contractFarmingEnabled = contractFarmingEnabled,
                        onOpenContracts = { if (contractFarmingEnabled) subTab = 3 else onOpenContracts() }
                    )
                    2 -> ReportsScreen(viewModel = viewModel)
                    else -> ContractsScreen(viewModel = viewModel, onBack = { subTab = 0 })
                }
            }
        }
    }
}

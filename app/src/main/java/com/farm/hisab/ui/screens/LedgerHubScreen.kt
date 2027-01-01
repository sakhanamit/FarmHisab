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
import androidx.compose.material.icons.filled.Search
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
    onOpenReportsFull: (String) -> Unit,
    onOpenFarmDetail: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val strings = com.farm.hisab.LocalAppStrings.current
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    var activeBookMode by remember { mutableStateOf("FARM") } // "FARM" or "DAILY"
    var showMonthPicker by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.navKhata,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = ForestPrimary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f)
            )
            com.farm.hisab.ui.components.GlobalMonthPill(
                yearMonth = selectedMonth,
                onClick = { showMonthPicker = true }
            )
            IconButton(
                onClick = {
                    searchVisible = !searchVisible
                    if (!searchVisible) searchQuery = ""
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Search,
                    contentDescription = "Search",
                    tint = SlateInk
                )
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Khata entries...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedBorderColor = ForestPrimary,
                    unfocusedBorderColor = CardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            FarmHisabScreen(
                viewModel = viewModel,
                initialBookMode = activeBookMode,
                searchQuery = searchQuery,
                onBookModeChange = { activeBookMode = it },
                onOpenFarmDetail = onOpenFarmDetail,
                onOpenReports = { mode ->
                    activeBookMode = mode
                    onOpenReportsFull(mode)
                }
            )
        }
    }

    if (showMonthPicker) {
        com.farm.hisab.ui.components.SingleMonthPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = {
                viewModel.setSelectedMonth(it)
                showMonthPicker = false
            }
        )
    }
}

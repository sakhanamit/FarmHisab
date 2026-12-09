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
    onOpenReportsFull: (String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val strings = com.farm.hisab.LocalAppStrings.current
    var activeBookMode by remember { mutableStateOf("FARM") } // "FARM" or "DAILY"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.navKhata,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = ForestPrimary
            )
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            FarmHisabScreen(
                viewModel = viewModel,
                initialBookMode = activeBookMode,
                onBookModeChange = { activeBookMode = it },
                onOpenReports = { mode ->
                    activeBookMode = mode
                    onOpenReportsFull(mode)
                }
            )
        }
    }
}

package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.ui.components.GlobalMonthPill
import com.farm.hisab.ui.components.SingleMonthPickerDialog
import com.farm.hisab.ui.components.parseAcresValue
import com.farm.hisab.ui.theme.*
import java.util.Locale

@Composable
fun FarmsAndCropsHubScreen(
    viewModel: FarmViewModel,
    initialFarmId: Int? = null,
    resetNonce: Int = 0,
    onOpenSettings: () -> Unit = {}
) {
    val strings = com.farm.hisab.LocalAppStrings.current
    val farms by viewModel.farms.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    var showMonthPicker by remember { mutableStateOf(false) }
    var addFarmTrigger by remember { mutableIntStateOf(0) }
    var viewingFarmDetail by remember { mutableStateOf(false) }

    val totalAcres = remember(farms) { farms.sumOf { parseAcresValue(it.area) } }
    val areaUnit = remember(farms) {
        val bighaCount = farms.count { it.area.contains("bigha", ignoreCase = true) }
        val acreCount = farms.count { it.area.contains("acre", ignoreCase = true) }
        if (bighaCount > acreCount) "Bigha" else "Acres"
    }
    val summaryText = remember(farms.size, totalAcres, areaUnit) {
        val farmLabel = "${farms.size} Active ${if (farms.size == 1) "Farm" else "Farms"}"
        if (totalAcres > 0.0) {
            val formattedArea = if (totalAcres % 1.0 == 0.0) totalAcres.toInt().toString()
            else String.format(Locale.US, "%.1f", totalAcres)
            "$farmLabel • $formattedArea $areaUnit"
        } else {
            farmLabel
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        // Only show outer hub header on the Farms overview grid (never duplicate above Plot Detail)
        if (!viewingFarmDetail) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.farmsLandArea,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SlateInk,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                GlobalMonthPill(
                    yearMonth = selectedMonth,
                    onClick = { showMonthPicker = true }
                )
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedInk,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedButton(
                    onClick = { addFarmTrigger++ },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ForestPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Farm", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ForestPrimary, maxLines = 1)
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            FarmsScreen(
                viewModel = viewModel,
                initialFarmId = initialFarmId,
                resetNonce = resetNonce,
                externalAddFarmTrigger = addFarmTrigger,
                onSelectedFarmChanged = { viewingFarmDetail = it != null },
                embeddedInTab = true,
                onBack = {}
            )
        }
    }

    if (showMonthPicker) {
        SingleMonthPickerDialog(
            initialMonth = selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = {
                viewModel.setSelectedMonth(it)
                showMonthPicker = false
            }
        )
    }
}

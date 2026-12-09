package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.*
import com.farm.hisab.ui.components.*
import com.farm.hisab.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyCropsScreen(
    viewModel: FarmViewModel,
    onBack: () -> Unit,
    onOpenFarm: (Int?) -> Unit
) {
    val cropSummaries by viewModel.cropProfitSummaries.collectAsState()
    val farms by viewModel.farms.collectAsState()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currentLang = LanguagePrefs.getLanguage(context)
    var showArchived by remember { mutableStateOf(false) }
    var deletingCrop by remember { mutableStateOf<CropSeason?>(null) }

    val farmMap = remember(farms) { farms.associateBy { it.id } }
    val displayed = remember(cropSummaries, showArchived, farmMap) {
        cropSummaries.filter { summary ->
            val crop = summary.crop
            val farmExists = crop.farmId == null || farmMap.containsKey(crop.farmId)
            crop.isArchived == showArchived && farmExists
        }
    }
    val totalIncome = remember(displayed) { displayed.sumOf { it.income } }
    val totalExpense = remember(displayed) { displayed.sumOf { it.expense } }
    val netProfit = totalIncome - totalExpense

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SlateInk)
                }
                Text(
                    text = strings.navMyCrops,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SlateInk
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SubtleSurface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to strings.activeCrops, true to "Archived").forEach { (arch, label) ->
                    val active = showArchived == arch
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showArchived = arch },
                        color = if (active) CardSurface else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (arch) "Archived" else strings.allLabel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ForestPrimary else MutedInk
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp)
        ) {
            // Combined Crop Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ForestTint,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${displayed.size} ${strings.activeCrops}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ForestPrimary
                        )
                        Text(
                            text = "${strings.netProfit}: ${formatInr(netProfit)}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (netProfit >= 0) ForestPrimary else AbsentRed
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("↓ ${strings.income}: ${formatInr(totalIncome)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PresentGreen)
                            Text("↑ ${strings.expense}: ${formatInr(totalExpense)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AbsentRed)
                        }
                    }
                }
            }

            if (displayed.isEmpty()) {
                item {
                    LedgerCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.noEntriesYet, color = MutedInk)
                        }
                    }
                }
            } else {
                items(displayed, key = { it.crop.id }) { summary ->
                    val crop = summary.crop
                    val farm = crop.farmId?.let { farmMap[it] }
                    val (_, tint) = cropVectorAndColor(crop.cropName)
                    val dayCount = remember(crop.sowingDate) { SmartAlertsEngine.calculateCropDays(crop.sowingDate) }

                    LedgerCard(onClick = { onOpenFarm(crop.farmId) }) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CropVectorIcon(cropName = crop.cropName, tint = tint, modifier = Modifier.size(24.dp))
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    FlowRow(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${crop.cropName} • ${crop.seasonName}",
                                            fontWeight = FontWeight.Bold,
                                            color = SlateInk,
                                            maxLines = 2
                                        )
                                        if (dayCount != null && !crop.isArchived) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = ForestTint) {
                                                Text(
                                                    text = "Day $dayCount",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ForestPrimary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        val isSugarcane = crop.cropName.contains("Sugarcane", ignoreCase = true) ||
                                            crop.cropName.contains("Ganna", ignoreCase = true)
                                        if (isSugarcane && !crop.isArchived) {
                                            val scouted = crop.fieldScoutedFlag
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (scouted) Color(0xFFE8F5E9) else AmberTint,
                                                modifier = Modifier.clickable {
                                                    viewModel.setCropFieldScouted(crop.id, !scouted)
                                                }
                                            ) {
                                                Text(
                                                    text = if (scouted) strings.scoutedLabel else strings.needsScoutingLabel,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (scouted) PresentGreen else HarvestAmber,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    if (farm != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Landscape, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = if (farm.area.isNotBlank()) "${farm.name} (${farm.area})" else farm.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ForestPrimary
                                            )
                                        }
                                    }

                                    val meta = buildList {
                                        if (crop.sowingDate.isNotBlank()) add("${strings.sownLabel}: ${formatDateDdMmYyyy(crop.sowingDate)}")
                                        if (crop.harvestDate.isNotBlank()) add("${strings.harvestLabel}: ${formatDateDdMmYyyy(crop.harvestDate)}")
                                        if (crop.yieldQuintals > 0.0) add("Yield: ${crop.yieldQuintals} qtl")
                                    }.joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MutedInk)
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatInr(summary.profit),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = if (summary.profit >= 0) PresentGreen else AbsentRed
                                    )
                                    IconButton(
                                        onClick = { deletingCrop = crop },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Crop",
                                            tint = AbsentRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SubtleSurface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "↓ ${strings.income}: ${formatInr(summary.income)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PresentGreen
                                )
                                Text(
                                    text = "↑ ${strings.expense}: ${formatInr(summary.expense)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AbsentRed
                                )
                            }

                            if (dayCount != null && !crop.isArchived) {
                                val nextMilestone = remember(crop.cropName, dayCount) {
                                    CropCycleTemplates.templateForCrop(crop.cropName)
                                        ?.milestones
                                        ?.firstOrNull { it.day >= dayCount }
                                }
                                if (nextMilestone != null) {
                                    val daysLeft = (nextMilestone.day - dayCount).coerceAtLeast(0)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (daysLeft <= 1) AmberTint else SubtleSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${strings.nextCare}: Day ${nextMilestone.day} — ${nextMilestone.localizedAction(currentLang)}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (daysLeft <= 1) HarvestAmber else ForestPrimary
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

    if (deletingCrop != null) {
        AlertDialog(
            onDismissRequest = { deletingCrop = null },
            containerColor = CardSurface,
            title = { Text("Delete Crop?", fontWeight = FontWeight.Bold, color = AbsentRed) },
            text = { Text("Delete ${deletingCrop!!.cropName} (${deletingCrop!!.seasonName})? This will remove this crop record.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCropSeason(deletingCrop!!)
                        deletingCrop = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingCrop = null }) { Text(strings.cancel) }
            }
        )
    }
}

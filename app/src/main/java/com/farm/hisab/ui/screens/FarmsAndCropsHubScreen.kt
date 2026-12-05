package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.ui.theme.CanvasBg
import com.farm.hisab.ui.theme.SlateInk

@Composable
fun FarmsAndCropsHubScreen(
    viewModel: FarmViewModel,
    initialFarmId: Int? = null,
    onOpenSettings: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val strings = com.farm.hisab.LocalAppStrings.current
            Text(
                text = strings.farmsLandArea,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = SlateInk
            )
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SlateInk)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            FarmsScreen(
                viewModel = viewModel,
                initialFarmId = initialFarmId,
                embeddedInTab = true,
                onBack = {}
            )
        }
    }
}

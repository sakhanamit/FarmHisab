package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.farm.hisab.FarmViewModel
import com.farm.hisab.Worker
import com.farm.hisab.ui.theme.*

@Composable
fun LabourHubScreen(
    viewModel: FarmViewModel,
    onSelectWorker: (Worker) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SubtleSurface)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Daily Attendance", "Monthly Hisab", "Crew").forEachIndexed { idx, title ->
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
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ForestPrimary else MutedInk
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (subTab) {
                0 -> TodayScreen(viewModel = viewModel, onSelectWorker = onSelectWorker)
                1 -> HisabScreen(viewModel = viewModel, onSelectWorker = onSelectWorker)
                else -> CrewScreen(viewModel = viewModel, onSelectWorker = onSelectWorker)
            }
        }
    }
}

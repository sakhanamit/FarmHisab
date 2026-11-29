package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.BuildConfig
import com.farm.hisab.ui.components.LedgerCard
import com.farm.hisab.ui.theme.*

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Editorial Hero
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(colors = listOf(ForestPrimary, ForestAccent)))
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "VERSION ${BuildConfig.VERSION_NAME} • WELCOME",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberTint
                        )
                    }

                    Text(
                        text = "FarmHisab",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        letterSpacing = (-0.8).sp,
                        color = Color.White
                    )

                    Text(
                        text = "Your offline-first ledger for farm labor attendance, cash advances, and transparent monthly hisab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ForestTint.copy(alpha = 0.95f)
                    )
                }
            }

            // Fresh-Install Quick Guide
            LedgerCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "How FarmHisab Works",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = ForestPrimary
                    )

                    GuideStepRow(
                        icon = Icons.Default.PersonAdd,
                        tint = PermanentTint,
                        iconColor = PermanentBlue,
                        title = "1. Add Your Crew",
                        description = "Tap Add or open Crew to add Permanent (monthly) or Daily Wage workers."
                    )
                    GuideStepRow(
                        icon = Icons.Default.Today,
                        tint = PresentTint,
                        iconColor = PresentGreen,
                        title = "2. Mark Daily Attendance & Advances",
                        description = "In Today, tap P / ½ / A and log cash advances on the spot."
                    )
                    GuideStepRow(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        tint = ForestTint,
                        iconColor = ForestPrimary,
                        title = "3. Check Monthly Hisab",
                        description = "View earned wages, advances paid, and net balance due per worker."
                    )
                    GuideStepRow(
                        icon = Icons.Default.PictureAsPdf,
                        tint = AmberTint,
                        iconColor = TemporaryOrange,
                        title = "4. Generate Worker Reports",
                        description = "Pick a worker & months for a Brief Summary or Detailed Report, then share as PDF or Excel."
                    )
                }
            }

            // Thank You Note Card
            LedgerCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = HarvestAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Thank You!",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = SlateInk
                        )
                    }

                    Text(
                        text = "Thank you for choosing FarmHisab. Every day you track attendance and advances fairly helps build trust with your farm crew and keeps your records crystal clear.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedInk
                    )

                    HorizontalDivider(color = CardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = ForestPrimary, modifier = Modifier.size(16.dp))
                            Text("100% Offline", style = MaterialTheme.typography.labelMedium, color = SlateInk)
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = HarvestAmber, modifier = Modifier.size(16.dp))
                            Text("Daily Reminder", style = MaterialTheme.typography.labelMedium, color = SlateInk)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Continue CTA
        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(
                containerColor = ForestPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Get Started", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun GuideStepRow(
    icon: ImageVector,
    tint: Color,
    iconColor: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = SlateInk)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        }
    }
}

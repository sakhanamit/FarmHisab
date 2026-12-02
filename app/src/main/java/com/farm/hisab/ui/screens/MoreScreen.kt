package com.farm.hisab.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.AppLanguage
import com.farm.hisab.LocalAppStrings
import com.farm.hisab.ui.theme.*

@Composable
fun MoreScreen(
    currentLanguage: AppLanguage,
    themeMode: String = "LIGHT",
    contractFarmingEnabled: Boolean,
    reminderEnabled: Boolean,
    onBack: (() -> Unit)? = null,
    onCycleTheme: () -> Unit = {},
    onToggleContractFarming: (Boolean) -> Unit,
    onOpenFarms: () -> Unit,
    onOpenLabour: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenContracts: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLanguage: () -> Unit,
    onToggleReminder: () -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenWelcome: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onBack != null) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(onClick = onBack),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = CardSurface,
                        shadowElevation = 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = SlateInk)
                        }
                    }
                }
                Text(
                    text = "App settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = (-0.5).sp,
                    color = SlateInk
                )
            }
        }

        // Section 1: Farm Tools (iOS Grouped Inset List)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionHeader("FARM TOOLS")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Default.Landscape,
                        badgeColor = HarvestAmber,
                        title = "Farms & Land Area",
                        subtitle = "Acres / Bigha & independent ledgers",
                        onClick = onOpenFarms
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.Groups,
                        badgeColor = PermanentBlue,
                        title = strings.navLabour,
                        subtitle = "Daily attendance, advances & payroll",
                        onClick = onOpenLabour
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.Assessment,
                        badgeColor = ForestAccent,
                        title = strings.navReports,
                        subtitle = "Season P&L, Crop & Worker PDF/CSV",
                        onClick = onOpenReports
                    )
                    if (contractFarmingEnabled) {
                        IosInsetDivider()
                        IosSettingsRow(
                            icon = Icons.Default.Handshake,
                            badgeColor = TemporaryOrange,
                            title = strings.contracts,
                            subtitle = "Buyer contracts & harvest deliveries",
                            onClick = onOpenContracts
                        )
                    }
                }
            }
        }

        // Section 2: Preferences & Toggles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionHeader("PREFERENCES")
                IosGroupedCard {
                    IosSwitchRow(
                        icon = Icons.Default.Handshake,
                        badgeColor = TemporaryOrange,
                        title = strings.contracts,
                        subtitle = "Show contract & harvest tracking",
                        checked = contractFarmingEnabled,
                        onCheckedChange = onToggleContractFarming
                    )
                    IosInsetDivider()
                    IosSwitchRow(
                        icon = Icons.Default.NotificationsActive,
                        badgeColor = AbsentRed,
                        title = "Daily 7:00 PM Reminder",
                        subtitle = "Evening entry reminder",
                        checked = reminderEnabled,
                        onCheckedChange = { onToggleReminder() }
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.Translate,
                        badgeColor = ForestPrimary,
                        title = strings.language,
                        trailingText = currentLanguage.nativeName,
                        onClick = onOpenLanguage
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.Palette,
                        badgeColor = ForestPrimary,
                        title = "Appearance",
                        trailingText = when (themeMode) {
                            "DARK" -> "Dark"
                            "SYSTEM" -> "System"
                            else -> "Light"
                        },
                        onClick = onCycleTheme
                    )
                    IosInsetDivider()
                    val context = androidx.compose.ui.platform.LocalContext.current
                    var unitsLabel by androidx.compose.runtime.remember {
                        androidx.compose.runtime.mutableStateOf(com.farm.hisab.FarmBookPrefs.getUnitsLabel(context))
                    }
                    IosSettingsRow(
                        icon = Icons.Default.Straighten,
                        badgeColor = HarvestAmber,
                        title = "Units",
                        subtitle = "Land & crop measurement",
                        trailingText = unitsLabel,
                        onClick = {
                            val units = listOf("Acre / Bigha", "Hectare / Kg", "Bigha / Man")
                            val next = units[(units.indexOf(unitsLabel) + 1) % units.size]
                            unitsLabel = next
                            com.farm.hisab.FarmBookPrefs.setUnitsLabel(context, next)
                        }
                    )
                }
            }
        }

        // Section 3: Backup & App Info (shifted from 3-dot menu)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IosSectionHeader("CLOUD SYNC & APP")
                IosGroupedCard {
                    IosSettingsRow(
                        icon = Icons.Default.CloudUpload,
                        badgeColor = PresentGreen,
                        title = strings.backupDrive,
                        subtitle = "Google Drive & local JSON backup",
                        onClick = onOpenBackup
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.SystemUpdate,
                        badgeColor = ForestPrimary,
                        title = "Check for App Update",
                        subtitle = "GitHub Releases",
                        onClick = onCheckUpdate
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        badgeColor = HarvestAmber,
                        title = "Replay Welcome Screen",
                        subtitle = "Preview intro & setup anytime",
                        onClick = onOpenWelcome
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.HelpOutline,
                        badgeColor = ForestPrimary,
                        title = "Help & FAQ",
                        subtitle = "User guide, Daily Book & backup FAQ",
                        onClick = { showHelpDialog = true }
                    )
                    IosInsetDivider()
                    IosSettingsRow(
                        icon = Icons.Default.Gavel,
                        badgeColor = MutedInk,
                        title = "Terms & Conditions",
                        subtitle = "Indian law, privacy & offline terms",
                        onClick = { showTermsDialog = true }
                    )
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = CardSurface,
            title = { Text("Help & User FAQ", fontWeight = FontWeight.Bold, color = SlateInk) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FaqItem(
                        q = "1. Does FarmHisab need internet or login?",
                        a = "No. FarmHisab is 100% offline-first for Indian farmers with zero login. All farm, crop, labour, and Daily Book data stays privately on your device."
                    )
                    FaqItem(
                        q = "2. Where do I add crops, expenses, and crop sales?",
                        a = "Open the Farms tab and tap any Farm Card to open its dedicated Farm Detail Page. You must add an active crop before logging crop expenses or sales."
                    )
                    FaqItem(
                        q = "3. How does Shared (Batai) farming work?",
                        a = "Mark a plot as 'Shared' and enter your share percentage (e.g., 50% or 33%). FarmHisab automatically calculates your net share of income and expenses."
                    )
                    FaqItem(
                        q = "4. What is the Daily Book vs. Farm Expenses?",
                        a = "Daily Book (in Ledger) is for general overheads like tractor servicing, diesel, and equipment repairs. When buying on credit or paying a shopkeeper, you can auto-create a separate Party account right from Daily Book."
                    )
                    FaqItem(
                        q = "5. How do Crew Wages sync with Farm & Daily Book?",
                        a = "In Crew → Monthly Summary, tap 'Pay Crew' to assign field wages to a specific Farm Detail Page or permanent staff/driver wages to the Daily Book."
                    )
                    FaqItem(
                        q = "6. How do I backup or restore my data?",
                        a = "Go to Settings → Backup & Restore to export a local JSON file anytime. On a new phone, use Auto-Detect JSON Backup on the Welcome screen or in Settings."
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("Close") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = CardSurface,
            title = { Text("Terms & Conditions (India)", fontWeight = FontWeight.Bold, color = SlateInk) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Effective Date: December 2026 • Applicable in India",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                    FaqItem(
                        q = "1. Acceptance of Terms",
                        a = "By using FarmHisab, you agree to these Terms under the Information Technology Act, 2000 and applicable Indian laws. If you do not agree, please discontinue use."
                    )
                    FaqItem(
                        q = "2. Offline Data & Privacy (DPDP Act, 2023)",
                        a = "FarmHisab operates 100% offline with no central server, no user login, and no personal data collection by the developer. You retain full ownership and control of your local SQLite records and JSON backups."
                    )
                    FaqItem(
                        q = "3. User Responsibility & Backups",
                        a = "Because all data is stored locally on your device, you are solely responsible for exporting periodic JSON backups before uninstalling, resetting, or changing your device."
                    )
                    FaqItem(
                        q = "4. Agricultural & Financial Disclaimer",
                        a = "Crop-cycle reminders, irrigation intervals, weather alerts, and profit/loss summaries are informational aids only and do not constitute certified agronomic, legal, tax, or financial advice under Indian law."
                    )
                    FaqItem(
                        q = "5. Limitation of Liability",
                        a = "To the maximum extent permitted under Indian law, the developer is not liable for indirect or consequential losses arising from device failure, data loss without backups, or farming decisions."
                    )
                    FaqItem(
                        q = "6. Governing Law & Jurisdiction",
                        a = "These Terms are governed by the laws of the Republic of India, with disputes subject to the exclusive jurisdiction of competent courts in India."
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text("I Understand") } }
        )
    }
}

@Composable
private fun FaqItem(q: String, a: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(q, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ForestPrimary)
        Text(a, style = MaterialTheme.typography.bodySmall, color = SlateInk)
    }
}

@Composable
private fun IosSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        color = MutedInk,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun IosGroupedCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface
    ) {
        Column(content = content)
    }
}

@Composable
private fun IosInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp),
        thickness = 0.5.dp,
        color = CardBorder
    )
}

@Composable
private fun IosSettingsRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = SlateInk)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MutedInk)
            }
        }
        if (trailingText != null) {
            Text(trailingText, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedInk.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun IosSwitchRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = SlateInk)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MutedInk)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PresentGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = CardBorder
            )
        )
    }
}

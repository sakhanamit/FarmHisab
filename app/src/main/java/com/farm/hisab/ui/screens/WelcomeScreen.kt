package com.farm.hisab.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.AppLanguage
import com.farm.hisab.BackupManager
import com.farm.hisab.FarmPlot
import com.farm.hisab.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    initialOwnerName: String = "",
    initialFarmGroupName: String = "",
    themeMode: String = "LIGHT",
    onThemeModeChange: (String) -> Unit = {},
    contractFarmingEnabled: Boolean,
    onContractFarmingToggle: (Boolean) -> Unit,
    initialBookName: String,
    detectedBackups: List<BackupManager.DetectedBackup> = emptyList(),
    onRestoreDetectedBackup: (BackupManager.DetectedBackup) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    onCreateInitialFarm: (FarmPlot) -> Unit = {},
    onStartNewBook: (bookName: String, ownerName: String) -> Unit,
    onRestoreCloudSync: () -> Unit
) {
    // Stage 0: Apple-style Hello Greeting + Animated Vector Logo + Get Started
    // Stage 1: Swipeable 3-card setup carousel (Profile + Auto-Detect Backup, Language + Theme, Permissions)
    var showSetupCarousel by remember { mutableStateOf(false) }

    var ownerName by remember { mutableStateOf(initialOwnerName) }
    var farmGroupName by remember {
        mutableStateOf(initialFarmGroupName.ifBlank { initialBookName.ifBlank { "K.P Farms" } })
    }
    var locationTriggered by remember { mutableStateOf(false) }
    var notificationsTriggered by remember { mutableStateOf(false) }

    if (!showSetupCarousel) {
        AppleHelloOnboardingHero(
            onGetStarted = { showSetupCarousel = true }
        )
        return
    }

    val totalCards = 3
    val pagerState = rememberPagerState(pageCount = { totalCards })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top minimal header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (pagerState.currentPage == 0) {
                        showSetupCarousel = false
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = SlateInk)
            }
            Text(
                text = "FarmHisab Setup",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = SlateInk
            )
            Text(
                text = "${pagerState.currentPage + 1} / $totalCards",
                style = MaterialTheme.typography.labelMedium,
                color = MutedInk,
                modifier = Modifier.padding(end = 10.dp)
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> ProfileAndBackupCard(
                    ownerName = ownerName,
                    onOwnerNameChange = { ownerName = it },
                    farmGroupName = farmGroupName,
                    onFarmGroupNameChange = { farmGroupName = it },
                    detectedBackups = detectedBackups,
                    onRestoreDetectedBackup = onRestoreDetectedBackup,
                    onBrowseJsonBackup = onRestoreCloudSync
                )
                1 -> LanguageAndThemeCard(
                    currentLanguage = currentLanguage,
                    onLanguageSelected = onLanguageSelected,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
                else -> PermissionsOnboardingCard(
                    locationTriggered = locationTriggered,
                    notificationsTriggered = notificationsTriggered,
                    onEnableLocation = {
                        locationTriggered = true
                        onRequestLocationPermission()
                    },
                    onEnableNotifications = {
                        notificationsTriggered = true
                        onRequestNotificationPermission()
                    }
                )
            }
        }

        // Bottom bar: dot indicators + Continue / Finish button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(totalCards) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) ForestPrimary else ForestPrimary.copy(alpha = 0.25f))
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < totalCards - 1) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        val finalGroup = farmGroupName.trim().ifBlank { "My Farm Book" }
                        onStartNewBook(finalGroup, ownerName.trim())
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) {
                Text(
                    text = if (pagerState.currentPage < totalCards - 1) "Continue" else "Start Using FarmHisab",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AppleHelloOnboardingHero(
    onGetStarted: () -> Unit
) {
    val greetings = remember {
        listOf("Hello", "नमस्ते", "सत श्री अकाल", "राम राम", "आदाब")
    }
    var greetingIndex by remember { mutableIntStateOf(0) }
    var showButton by remember { mutableStateOf(false) }

    val logoProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
        showButton = true
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1850)
            greetingIndex = (greetingIndex + 1) % greetings.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Stroke-animated / fade-scale FarmHisab vector logo
            Surface(
                modifier = Modifier
                    .size(104.dp)
                    .scale(0.84f + 0.16f * logoProgress.value)
                    .alpha(logoProgress.value),
                shape = RoundedCornerShape(28.dp),
                color = ForestPrimary,
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val amberColor = HarvestAmber
                    Canvas(modifier = Modifier.size(62.dp)) {
                        val w = size.width
                        val h = size.height
                        val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        // Horizon + sun + wheat sprout strokes
                        drawArc(
                            color = amberColor,
                            startAngle = 190f,
                            sweepAngle = 160f * logoProgress.value,
                            useCenter = false,
                            topLeft = Offset(w * 0.25f, h * 0.16f),
                            size = androidx.compose.ui.geometry.Size(w * 0.50f, h * 0.42f),
                            style = stroke
                        )
                        val ridge = Path().apply {
                            moveTo(w * 0.08f, h * 0.72f)
                            quadraticTo(w * 0.42f, h * 0.46f, w * 0.92f, h * 0.68f)
                        }
                        drawPath(ridge, Color.White, style = stroke)
                        val stem = Path().apply {
                            moveTo(w * 0.48f, h * 0.88f)
                            lineTo(w * 0.48f, h * 0.34f)
                            moveTo(w * 0.48f, h * 0.56f)
                            quadraticTo(w * 0.26f, h * 0.44f, w * 0.24f, h * 0.56f)
                            moveTo(w * 0.48f, h * 0.48f)
                            quadraticTo(w * 0.70f, h * 0.36f, w * 0.74f, h * 0.48f)
                        }
                        drawPath(stem, Color.White, style = stroke)
                    }
                }
            }

            // Apple iOS-style multilingual cursive/calligraphy greeting transition
            Box(
                modifier = Modifier.height(74.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = greetings[greetingIndex],
                    transitionSpec = {
                        (fadeIn(tween(520)) + slideInVertically(tween(520)) { it / 4 }) togetherWith
                            fadeOut(tween(420))
                    },
                    label = "helloGreeting"
                ) { word ->
                    Text(
                        text = word,
                        fontSize = 44.sp,
                        fontFamily = FontFamily.Cursive,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        color = SlateInk,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.alpha(logoProgress.value)
            ) {
                Text(
                    text = "FarmHisab",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = ForestPrimary
                )
                Text(
                    text = "100% Offline • Zero Login • Plot-First Farm Ledger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedInk,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Upward-sliding Get Started pill button
        AnimatedVisibility(
            visible = showButton,
            enter = slideInVertically(tween(520, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(420)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) {
                Text("Get Started", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ProfileAndBackupCard(
    ownerName: String,
    onOwnerNameChange: (String) -> Unit,
    farmGroupName: String,
    onFarmGroupNameChange: (String) -> Unit,
    detectedBackups: List<BackupManager.DetectedBackup>,
    onRestoreDetectedBackup: (BackupManager.DetectedBackup) -> Unit,
    onBrowseJsonBackup: () -> Unit
) {
    var showBackupScanMessage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Farmer & Farm Group Profile",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = SlateInk
        )
        Text(
            text = "Personalize your offline ledger or restore an existing JSON backup in one tap.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = onOwnerNameChange,
                    label = { Text("Farmer Name") },
                    placeholder = { Text("e.g. Amit Chaudhary") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = ForestPrimary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = farmGroupName,
                    onValueChange = onFarmGroupNameChange,
                    label = { Text("Farm Group Name") },
                    placeholder = { Text("e.g. K.P Farms") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = PresentGreen)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Existing Backup?", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(
                            "Auto-detect FarmHisab JSON files on local storage",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                }

                Button(
                    onClick = {
                        if (detectedBackups.isNotEmpty()) {
                            onRestoreDetectedBackup(detectedBackups.first())
                        } else {
                            showBackupScanMessage = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestTint, contentColor = ForestPrimary)
                ) {
                    Text(
                        if (detectedBackups.isNotEmpty())
                            "Auto-Detect & Restore (${detectedBackups.first().name})"
                        else
                            "Auto-Detect Existing JSON Backup",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showBackupScanMessage && detectedBackups.isEmpty()) {
                    Text(
                        text = "No automatic JSON backup found in Downloads/FarmHisab. You can browse manually below.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedInk
                    )
                }

                OutlinedButton(
                    onClick = onBrowseJsonBackup,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose JSON Backup File", color = SlateInk)
                }
            }
        }
    }
}

@Composable
private fun LanguageAndThemeCard(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val isDark = themeMode == "DARK"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Language & Appearance",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = SlateInk
        )
        Text(
            text = "Choose your preferred language and switch live between Light and Dark mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = null,
                        tint = HarvestAmber
                    )
                    Column {
                        Text("Dark Mode", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(
                            if (isDark) "Soft Slate Dark active" else "Warm Parchment Light active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                }
                Switch(
                    checked = isDark,
                    onCheckedChange = { checked -> onThemeModeChange(if (checked) "DARK" else "LIGHT") }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                AppLanguage.entries.forEachIndexed { idx, lang ->
                    val selected = lang == currentLanguage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) ForestTint else Color.Transparent)
                            .clickable { onLanguageSelected(lang) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = lang.nativeName,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ForestPrimary else SlateInk
                            )
                            Text(lang.code.uppercase(), style = MaterialTheme.typography.labelSmall, color = MutedInk)
                        }
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ForestPrimary)
                        }
                    }
                    if (idx < AppLanguage.entries.lastIndex) {
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsOnboardingCard(
    locationTriggered: Boolean,
    notificationsTriggered: Boolean,
    onEnableLocation: () -> Unit,
    onEnableNotifications: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Smart Farm Advisories",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = SlateInk
        )
        Text(
            text = "Enable optional permissions for crop-cycle irrigation alerts and local weather advisories.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PresentGreen.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = PresentGreen)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Location (Weather & Mandi)", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(
                            "Frost, heatwave, and unseasonal rain alerts tailored to your region.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                }
                Button(
                    onClick = onEnableLocation,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (locationTriggered) PresentGreen else ForestPrimary
                    )
                ) {
                    Text(if (locationTriggered) "Location Requested ✓" else "Allow Location")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HarvestAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = HarvestAmber)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Crop-Cycle Notifications", fontWeight = FontWeight.Bold, color = SlateInk)
                        Text(
                            "Automatic reminders for 15–21 day irrigation, urea, and spray schedules.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                }
                Button(
                    onClick = onEnableNotifications,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (notificationsTriggered) PresentGreen else ForestPrimary
                    )
                ) {
                    Text(if (notificationsTriggered) "Notifications Requested ✓" else "Allow Notifications")
                }
            }
        }
    }
}

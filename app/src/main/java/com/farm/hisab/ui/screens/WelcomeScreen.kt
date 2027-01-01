package com.farm.hisab.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.material.icons.filled.Eco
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
import androidx.compose.ui.graphics.Brush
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
import kotlin.math.cos
import kotlin.math.sin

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
        listOf("Hello", "नमस्ते", "सत श्री अकाल")
    }
    var activeGreetingIdx by remember { mutableIntStateOf(0) }
    var showGreeting0 by remember { mutableStateOf(false) }
    var showGreeting1 by remember { mutableStateOf(false) }
    var showGreeting2 by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }

    val entrance = remember { Animatable(0f) }
    val infiniteTransition = rememberInfiniteTransition(label = "namasteAura")
    val rayPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rayPulse"
    )
    val rayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rayRotation"
    )

    LaunchedEffect(Unit) {
        entrance.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
        showGreeting0 = true
        delay(220)
        showGreeting1 = true
        delay(220)
        showGreeting2 = true
        delay(260)
        showButton = true
        while (true) {
            delay(1700)
            activeGreetingIdx = (activeGreetingIdx + 1) % greetings.size
        }
    }

    val skyBlue = Color(0xFFA8D5FA)
    val creamGold = Color(0xFFF3E5C8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10151C), Color(0xFF151C24), Color(0xFF0E1318))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        // Top centered FarmHisab header with App Logo
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .alpha(entrance.value),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.farm.hisab.R.drawable.ic_launcher),
                contentDescription = "FarmHisab Logo",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
            )
            Text(
                text = "FarmHisab",
                color = Color(0xFFE6EDF5),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        }

        // Center Namaste Hands + Welcome to Farm Hisab + Stacked Greetings
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Animated Namaste Hands with Radial Light Rays
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .scale(0.86f + 0.14f * entrance.value)
                    .alpha(entrance.value),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w * 0.5f, h * 0.44f)

                    // Soft radial aura behind hands
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x40FDE68A),
                                Color(0x18A8D5FA),
                                Color.Transparent
                            ),
                            center = center,
                            radius = w * 0.48f * rayPulse
                        ),
                        radius = w * 0.48f * rayPulse,
                        center = center
                    )

                    // Rotating subtle starburst rays
                    val rayCount = 24
                    for (i in 0 until rayCount) {
                        val angleRad = Math.toRadians((i * (360.0 / rayCount)) + rayRotation * 0.15)
                        val innerR = w * 0.18f
                        val outerR = w * (if (i % 2 == 0) 0.46f else 0.37f) * rayPulse
                        val start = Offset(
                            center.x + (cos(angleRad) * innerR).toFloat(),
                            center.y + (sin(angleRad) * innerR).toFloat()
                        )
                        val end = Offset(
                            center.x + (cos(angleRad) * outerR).toFloat(),
                            center.y + (sin(angleRad) * outerR).toFloat()
                        )
                        drawLine(
                            color = Color(0x38E5D3B3),
                            start = start,
                            end = end,
                            strokeWidth = 1.4f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Subtle wheat/leaf fronds flanking the hands
                    for (side in listOf(-1f, 1f)) {
                        for (k in 0..3) {
                            val baseY = h * (0.58f - k * 0.05f)
                            val tipX = w * (0.5f + side * (0.36f - k * 0.03f))
                            val tipY = h * (0.44f - k * 0.05f)
                            drawLine(
                                color = Color(0x45A8D5FA),
                                start = Offset(w * (0.5f + side * 0.14f), baseY),
                                end = Offset(tipX, tipY),
                                strokeWidth = 1.8f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Left Hand (Namaste)
                    val leftHand = Path().apply {
                        moveTo(w * 0.495f, h * 0.15f)
                        quadraticTo(w * 0.455f, h * 0.16f, w * 0.435f, h * 0.25f)
                        lineTo(w * 0.375f, h * 0.56f)
                        quadraticTo(w * 0.355f, h * 0.65f, w * 0.27f, h * 0.74f)
                        lineTo(w * 0.17f, h * 0.84f)
                        lineTo(w * 0.31f, h * 0.90f)
                        quadraticTo(w * 0.42f, h * 0.78f, w * 0.475f, h * 0.67f)
                        lineTo(w * 0.495f, h * 0.52f)
                        close()
                    }
                    drawPath(
                        path = leftHand,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFDE68A), Color(0xFFE7C582), Color(0xFF2B5B4E)),
                            startY = h * 0.15f,
                            endY = h * 0.90f
                        )
                    )
                    drawPath(
                        path = leftHand,
                        color = Color(0xFF1E293B),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Right Hand (Namaste)
                    val rightHand = Path().apply {
                        moveTo(w * 0.505f, h * 0.15f)
                        quadraticTo(w * 0.545f, h * 0.16f, w * 0.565f, h * 0.25f)
                        lineTo(w * 0.625f, h * 0.56f)
                        quadraticTo(w * 0.645f, h * 0.65f, w * 0.73f, h * 0.74f)
                        lineTo(w * 0.83f, h * 0.84f)
                        lineTo(w * 0.69f, h * 0.90f)
                        quadraticTo(w * 0.58f, h * 0.78f, w * 0.525f, h * 0.67f)
                        lineTo(w * 0.505f, h * 0.52f)
                        close()
                    }
                    drawPath(
                        path = rightHand,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFDE68A), Color(0xFFBBDDF7), Color(0xFF2B5B4E)),
                            startY = h * 0.15f,
                            endY = h * 0.90f
                        )
                    )
                    drawPath(
                        path = rightHand,
                        color = Color(0xFF1E293B),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Center finger-join & thumb accents
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(w * 0.50f, h * 0.16f),
                        end = Offset(w * 0.50f, h * 0.58f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(w * 0.455f, h * 0.22f),
                        end = Offset(w * 0.425f, h * 0.44f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(w * 0.545f, h * 0.22f),
                        end = Offset(w * 0.575f, h * 0.44f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // "Welcome to / Farm Hisab"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.alpha(entrance.value)
            ) {
                Text(
                    text = "Welcome to",
                    fontSize = 32.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD5E1EC)
                )
                Text(
                    text = "Farm Hisab",
                    fontSize = 32.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    color = skyBlue
                )
            }

            // Stacked Animated Greetings ("Hello", "नमस्ते", "सत श्री अकाल")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val visibleFlags = listOf(showGreeting0, showGreeting1, showGreeting2)
                val sizes = listOf(27.sp, 29.sp, 24.sp)
                greetings.forEachIndexed { idx, word ->
                    AnimatedVisibility(
                        visible = visibleFlags[idx],
                        enter = fadeIn(tween(460)) + slideInVertically(tween(460)) { it / 3 }
                    ) {
                        val isHighlighted = activeGreetingIdx == idx
                        Text(
                            text = word,
                            fontSize = sizes[idx],
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                            color = if (isHighlighted) creamGold else creamGold.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom 3-dot indicator + Sky-blue "Let's Begin" button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(18.dp)
                        .clip(CircleShape)
                        .background(skyBlue)
                )
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4B5563))
                    )
                }
            }

            AnimatedVisibility(
                visible = showButton,
                enter = slideInVertically(tween(480, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(380)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = skyBlue,
                        contentColor = Color(0xFF0F172A)
                    )
                ) {
                    Text("Let's Begin", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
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
                    onCheckedChange = { checked -> onThemeModeChange(if (checked) "DARK" else "LIGHT") },
                    modifier = Modifier.semantics { contentDescription = "Toggle Dark Mode" }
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

package com.farm.hisab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farm.hisab.AppLockManager
import com.farm.hisab.BackupCrypto
import com.farm.hisab.PinHasher
import com.farm.hisab.PinVerifyResult
import com.farm.hisab.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun AppLockOverlay(
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(AppLockManager.remainingLockoutSeconds(context)) }
    val biometricEnabled = remember { AppLockManager.isBiometricEnabled(context) }

    fun triggerBiometric() {
        AppLockManager.promptBiometric(
            context = context,
            onSuccess = onUnlocked,
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(Unit) {
        if (biometricEnabled && lockoutSeconds <= 0) {
            triggerBiometric()
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds = AppLockManager.remainingLockoutSeconds(context)
            if (lockoutSeconds <= 0) {
                errorMessage = null
            }
        }
    }

    fun onDigit(digit: String) {
        if (lockoutSeconds > 0 || enteredPin.length >= PinHasher.PIN_LENGTH) return
        errorMessage = null
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == PinHasher.PIN_LENGTH) {
            when (val res = AppLockManager.verifyPin(context, next)) {
                is PinVerifyResult.Success -> {
                    enteredPin = ""
                    onUnlocked()
                }
                is PinVerifyResult.WrongPin -> {
                    enteredPin = ""
                    errorMessage = "Incorrect PIN (${res.remainingAttempts} tries left)"
                }
                is PinVerifyResult.LockedOut -> {
                    enteredPin = ""
                    lockoutSeconds = res.remainingSeconds
                    errorMessage = "Too many attempts. Try again in ${res.remainingSeconds}s."
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CanvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = CircleShape,
                    color = ForestTint,
                    border = BorderStroke(1.dp, ForestPrimary.copy(alpha = 0.25f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = ForestPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = "FarmHisab is Locked",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = SlateInk
                )
                Text(
                    text = if (lockoutSeconds > 0) {
                        "Try again in ${lockoutSeconds}s"
                    } else {
                        "Enter your 4-digit PIN to continue"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (lockoutSeconds > 0) AbsentRed else MutedInk,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(PinHasher.PIN_LENGTH) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) ForestPrimary else CardBorder)
                        )
                    }
                }

                Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = AbsentRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                enabled = lockoutSeconds <= 0,
                                onClick = { onDigit(digit) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (biometricEnabled) {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = lockoutSeconds <= 0) { triggerBiometric() },
                            shape = CircleShape,
                            color = ForestTint
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Unlock with biometrics",
                                    tint = ForestPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(72.dp))
                    }
                    PinKeyButton(
                        label = "0",
                        enabled = lockoutSeconds <= 0,
                        onClick = { onDigit("0") }
                    )
                    Surface(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enteredPin.isNotEmpty()) {
                                enteredPin = enteredPin.dropLast(1)
                                errorMessage = null
                            },
                        shape = CircleShape,
                        color = Color.Transparent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete",
                                tint = SlateInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) SlateInk else MutedInk
            )
        }
    }
}

enum class PinDialogMode {
    SET,
    CHANGE,
    DISABLE
}

@Composable
fun PinSetupDialog(
    mode: PinDialogMode,
    onDismiss: () -> Unit,
    onCompleted: (enabled: Boolean) -> Unit
) {
    val context = LocalContext.current
    var step by remember {
        mutableStateOf(if (mode == PinDialogMode.SET) "NEW" else "CURRENT")
    }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val title = when {
        mode == PinDialogMode.DISABLE -> "Turn Off App Lock"
        step == "CURRENT" -> "Verify Current PIN"
        step == "NEW" -> if (mode == PinDialogMode.CHANGE) "Enter New PIN" else "Set 4-Digit PIN"
        else -> "Confirm PIN"
    }

    val value = when (step) {
        "CURRENT" -> currentPin
        "NEW" -> newPin
        else -> confirmPin
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold, color = SlateInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        mode == PinDialogMode.DISABLE -> "Enter your current 4-digit PIN to disable App Lock."
                        step == "CURRENT" -> "Enter your current 4-digit PIN to continue."
                        step == "NEW" -> "Choose a 4-digit PIN to protect FarmHisab on this device."
                        else -> "Re-enter the same 4-digit PIN to confirm."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { raw ->
                        val digits = raw.filter { it in '0'..'9' }.take(PinHasher.PIN_LENGTH)
                        error = null
                        when (step) {
                            "CURRENT" -> currentPin = digits
                            "NEW" -> newPin = digits
                            else -> confirmPin = digits
                        }
                    },
                    singleLine = true,
                    label = { Text("4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = AbsentRed
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedInk) }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (step) {
                        "CURRENT" -> {
                            when (val res = AppLockManager.verifyPin(context, currentPin)) {
                                is PinVerifyResult.Success -> {
                                    if (mode == PinDialogMode.DISABLE) {
                                        AppLockManager.disableLock(context)
                                        onCompleted(false)
                                    } else {
                                        step = "NEW"
                                        error = null
                                    }
                                }
                                is PinVerifyResult.WrongPin -> {
                                    error = "Incorrect PIN (${res.remainingAttempts} tries left)"
                                }
                                is PinVerifyResult.LockedOut -> {
                                    error = "Too many attempts. Try again in ${res.remainingSeconds}s."
                                }
                            }
                        }
                        "NEW" -> {
                            if (!PinHasher.isValidPin(newPin)) {
                                error = "PIN must be exactly 4 digits"
                            } else {
                                step = "CONFIRM"
                                error = null
                            }
                        }
                        "CONFIRM" -> {
                            if (confirmPin != newPin) {
                                error = "PINs do not match"
                                confirmPin = ""
                            } else {
                                AppLockManager.setPinAndEnable(context, newPin)
                                onCompleted(true)
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                enabled = value.length == PinHasher.PIN_LENGTH
            ) {
                Text(
                    text = when {
                        mode == PinDialogMode.DISABLE -> "Turn Off"
                        step == "CONFIRM" -> "Save PIN"
                        else -> "Next"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun BackupPasswordDialog(
    title: String,
    subtitle: String,
    requireConfirm: Boolean,
    errorText: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: errorText

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold, color = SlateInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localError = null
                    },
                    singleLine = true,
                    label = { Text("Backup password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (requireConfirm) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            localError = null
                        },
                        singleLine = true,
                        label = { Text("Confirm password") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!displayedError.isNullOrBlank()) {
                    Text(displayedError, style = MaterialTheme.typography.labelSmall, color = AbsentRed)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MutedInk) }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (requireConfirm) {
                        when {
                            password.length < BackupCrypto.MIN_PASSPHRASE_LENGTH ->
                                localError = "Password must be at least ${BackupCrypto.MIN_PASSPHRASE_LENGTH} characters"
                            password != confirmPassword ->
                                localError = "Passwords do not match"
                            else -> onSubmit(password)
                        }
                    } else {
                        if (password.isEmpty()) {
                            localError = "Enter your backup password"
                        } else {
                            onSubmit(password)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary)
            ) {
                Text(if (requireConfirm) "Continue" else "Unlock & Restore", fontWeight = FontWeight.Bold)
            }
        }
    )
}

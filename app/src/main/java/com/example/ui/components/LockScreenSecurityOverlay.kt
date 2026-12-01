package com.example.ui.components

import android.os.CancellationSignal
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.security.LockSecurityUtils
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.roundToInt

/**
 * Full-screen iOS 26 Liquid Glass Passcode & Fingerprint unlock overlay.
 */
@Composable
fun LockScreenPasscodeOverlay(
    passcodeEnabled: Boolean,
    passcodeLength: Int,
    fingerprintEnabled: Boolean,
    hapticsEnabled: Boolean,
    onVerifyPasscode: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val pinTargetLen = if (passcodeLength == 6) 6 else 4

    var enteredPin by remember { mutableStateOf("") }
    var statusText by remember(passcodeEnabled) {
        mutableStateOf(if (passcodeEnabled) "Enter Passcode" else "Touch Fingerprint Sensor")
    }
    var isError by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    var activeBioSignal by remember { mutableStateOf<CancellationSignal?>(null) }

    fun triggerBiometrics() {
        if (!fingerprintEnabled) return
        activeBioSignal?.cancel()
        activeBioSignal = LockSecurityUtils.launchBiometricPrompt(
            context = context,
            title = "Unlock Aether",
            subtitle = "Verify fingerprint to unlock",
            negativeButtonText = if (passcodeEnabled) "Use Passcode" else "Cancel",
            onSuccess = {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onUnlocked()
            },
            onError = { msg ->
                statusText = msg
                isError = true
            }
        )
    }

    LaunchedEffect(fingerprintEnabled) {
        if (fingerprintEnabled) {
            triggerBiometrics()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeBioSignal?.cancel()
            activeBioSignal = null
        }
    }

    LaunchedEffect(enteredPin) {
        if (passcodeEnabled && enteredPin.length == pinTargetLen) {
            if (onVerifyPasscode(enteredPin)) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onUnlocked()
            } else {
                isError = true
                statusText = "Wrong Passcode"
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                shakeOffset.snapTo(0f)
                for (target in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                    shakeOffset.animateTo(
                        targetValue = target,
                        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessHigh)
                    )
                }
                enteredPin = ""
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD2080B14))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* absorb backdrop taps */ }
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("lock_passcode_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (fingerprintEnabled && !passcodeEnabled) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = statusText,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = if (isError) Color(0xFFFCA5A5) else Color.White,
                    textAlign = TextAlign.Center
                )

                if (passcodeEnabled) {
                    Row(
                        modifier = Modifier
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pinTargetLen) { idx ->
                            val filled = idx < enteredPin.length
                            val dotScale by animateFloatAsState(
                                targetValue = if (filled) 1.15f else 1f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                label = "pinDot"
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(if (filled) Color.White else Color.Transparent)
                                    .border(
                                        width = 1.6.dp,
                                        color = if (isError) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.85f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            if (passcodeEnabled) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ")
                    )
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { (digit, letters) ->
                                IosPasscodeDigitButton(
                                    digit = digit,
                                    letters = letters,
                                    onClick = {
                                        if (enteredPin.length < pinTargetLen) {
                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isError = false
                                            statusText = "Enter Passcode"
                                            enteredPin += digit
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(76.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (fingerprintEnabled) {
                                Surface(
                                    onClick = { triggerBiometrics() },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .size(60.dp)
                                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        .testTag("lock_biometric_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = "Unlock with Fingerprint",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }

                        IosPasscodeDigitButton(
                            digit = "0",
                            letters = "",
                            onClick = {
                                if (enteredPin.length < pinTargetLen) {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isError = false
                                    statusText = "Enter Passcode"
                                    enteredPin += "0"
                                }
                            }
                        )

                        Box(
                            modifier = Modifier.size(76.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (enteredPin.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        enteredPin = enteredPin.dropLast(1)
                                    },
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Delete digit",
                                        tint = Color.White
                                    )
                                }
                            } else {
                                TextButton(onClick = onCancel) {
                                    Text("Cancel", color = Color.White.copy(alpha = 0.88f), fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            } else {
                // Fingerprint-only prompt card
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        onClick = { triggerBiometrics() },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(84.dp)
                            .border(1.4.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            .testTag("lock_biometric_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Scan Fingerprint",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Text(
                        text = "Tap icon to retry sensor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    TextButton(onClick = onCancel) {
                        Text("Cancel", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun IosPasscodeDigitButton(
    digit: String,
    letters: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessHigh),
        label = "keypadScale"
    )

    Box(
        modifier = Modifier
            .size(76.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (pressed) 0.36f else 0.14f))
            .border(0.9.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("passcode_key_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 28.sp,
                color = Color.White,
                lineHeight = 30.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

/**
 * Dialog for configuring or removing a 4-digit or 6-digit Lock Screen Passcode.
 */
@Composable
fun SetLockPasscodeDialog(
    hasExistingPasscode: Boolean,
    initialLength: Int,
    onSavePasscode: (pin: String, length: Int) -> Unit,
    onRemovePasscode: () -> Unit,
    onDismiss: () -> Unit
) {
    var pinLength by remember(initialLength) { mutableIntStateOf(if (initialLength == 6) 6 else 4) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirmStage by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activePin = if (isConfirmStage) confirmPin else firstPin

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            glassIntensity = 0.92f,
            specularBorders = true,
            tintColor = Color(0xFF101522),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("set_passcode_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isConfirmStage) "Confirm Passcode" else "Set Lock Passcode",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (!isConfirmStage) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = pinLength == 4,
                            onClick = {
                                pinLength = 4
                                firstPin = ""
                                confirmPin = ""
                                errorMsg = null
                            },
                            label = { Text("4-Digit PIN") },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = pinLength == 6,
                            onClick = {
                                pinLength = 6
                                firstPin = ""
                                confirmPin = ""
                                errorMsg = null
                            },
                            label = { Text("6-Digit PIN") },
                            shape = CircleShape
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(pinLength) { idx ->
                        val filled = idx < activePin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (filled) Color.White else Color.Transparent)
                                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        )
                    }
                }

                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFCA5A5))
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEach { d ->
                                SmallDialogDigitKey(digit = d) {
                                    errorMsg = null
                                    if (!isConfirmStage && firstPin.length < pinLength) {
                                        firstPin += d
                                        if (firstPin.length == pinLength) isConfirmStage = true
                                    } else if (isConfirmStage && confirmPin.length < pinLength) {
                                        confirmPin += d
                                        if (confirmPin.length == pinLength) {
                                            if (confirmPin == firstPin) {
                                                onSavePasscode(confirmPin, pinLength)
                                                onDismiss()
                                            } else {
                                                errorMsg = "Passcodes did not match. Try again."
                                                firstPin = ""
                                                confirmPin = ""
                                                isConfirmStage = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.size(56.dp))
                        SmallDialogDigitKey(digit = "0") {
                            errorMsg = null
                            if (!isConfirmStage && firstPin.length < pinLength) {
                                firstPin += "0"
                                if (firstPin.length == pinLength) isConfirmStage = true
                            } else if (isConfirmStage && confirmPin.length < pinLength) {
                                confirmPin += "0"
                                if (confirmPin.length == pinLength) {
                                    if (confirmPin == firstPin) {
                                        onSavePasscode(confirmPin, pinLength)
                                        onDismiss()
                                    } else {
                                        errorMsg = "Passcodes did not match. Try again."
                                        firstPin = ""
                                        confirmPin = ""
                                        isConfirmStage = false
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                if (isConfirmStage) {
                                    if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                                    else isConfirmStage = false
                                } else {
                                    firstPin = firstPin.dropLast(1)
                                }
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = Color.White)
                        }
                    }
                }

                if (hasExistingPasscode) {
                    OutlinedButton(
                        onClick = {
                            onRemovePasscode()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Turn Off Passcode", color = Color(0xFFFCA5A5))
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallDialogDigitKey(
    digit: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.14f),
        modifier = Modifier
            .size(56.dp)
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp,
                color = Color.White
            )
        }
    }
}

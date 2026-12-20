package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SecureScreenEffect
import kotlinx.coroutines.delay

enum class PinMode {
    UNLOCK_APP,
    UNLOCK_VAULT,
    SETUP_PIN
}

private const val PIN_LENGTH = 4

@Composable
fun PinLockScreen(
    mode: PinMode,
    lockoutUntilMs: Long = 0L,
    errorMessage: String? = null,
    biometricAvailable: Boolean = false,
    onRequestBiometric: (() -> Unit)? = null,
    onSubmitPin: (String) -> Boolean,
    onSetupComplete: (String) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    SecureScreenEffect(enabled = true)
    if (onBack != null) {
        BackHandler { onBack() }
    } else {
        // Prevent bypassing the app lock screen with system back
        BackHandler(enabled = true) { }
    }

    var entered by remember(mode) { mutableStateOf("") }
    var firstSetupPin by remember(mode) { mutableStateOf<String?>(null) }
    var localError by remember(mode, errorMessage) { mutableStateOf(errorMessage) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val remainingLockSec = ((lockoutUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
    val isLockedOut = remainingLockSec > 0L

    LaunchedEffect(lockoutUntilMs) {
        while (System.currentTimeMillis() < lockoutUntilMs) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    LaunchedEffect(mode, biometricAvailable) {
        if (biometricAvailable && mode != PinMode.SETUP_PIN && onRequestBiometric != null) {
            onRequestBiometric()
        }
    }

    val title = when (mode) {
        PinMode.UNLOCK_APP -> "docscanner Kilitli"
        PinMode.UNLOCK_VAULT -> "Gizli Kasa"
        PinMode.SETUP_PIN -> if (firstSetupPin == null) "Yeni PIN Belirle" else "PIN'i Doğrula"
    }
    val subtitle = when {
        isLockedOut -> "Çok fazla hatalı deneme • $remainingLockSec sn bekleyin"
        mode == PinMode.UNLOCK_APP -> "Devam etmek için 4 haneli PIN kodunuzu girin"
        mode == PinMode.UNLOCK_VAULT -> "Şifreli belgelere erişmek için PIN kodunuzu girin"
        firstSetupPin == null -> "Uygulama ve Gizli Kasa için 4 haneli bir şifre seçin"
        else -> "Doğrulamak için aynı 4 haneli PIN kodunu tekrar girin"
    }

    fun handleDigit(digit: String) {
        if (isLockedOut || entered.length >= PIN_LENGTH) return
        localError = null
        val next = entered + digit
        entered = next
        if (next.length == PIN_LENGTH) {
            when (mode) {
                PinMode.SETUP_PIN -> {
                    val first = firstSetupPin
                    if (first == null) {
                        firstSetupPin = next
                        entered = ""
                    } else if (first == next) {
                        onSetupComplete(next)
                        entered = ""
                        firstSetupPin = null
                    } else {
                        localError = "PIN kodları eşleşmedi, tekrar deneyin."
                        firstSetupPin = null
                        entered = ""
                    }
                }
                PinMode.UNLOCK_APP, PinMode.UNLOCK_VAULT -> {
                    val ok = onSubmitPin(next)
                    if (!ok) {
                        localError = "Hatalı PIN kodu"
                        entered = ""
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.weight(0.5f))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (mode == PinMode.UNLOCK_VAULT) Icons.Rounded.Shield else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isLockedOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            // 4-dot PIN indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(PIN_LENGTH) { idx ->
                    val filled = idx < entered.length
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            localError != null && !filled -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            filled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "pin_dot"
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = localError ?: "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.height(20.dp)
            )

            Spacer(modifier = Modifier.weight(0.5f))

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> if (biometricAvailable && mode != PinMode.SETUP_PIN && onRequestBiometric != null) {
                                    Surface(
                                        onClick = onRequestBiometric,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(72.dp)
                                            .testTag("pin_key_biometric")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = "Parmak izi veya yüz ile aç",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(72.dp))
                                }
                                "DEL" -> Surface(
                                    onClick = {
                                        if (entered.isNotEmpty()) {
                                            entered = entered.dropLast(1)
                                            localError = null
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("pin_key_del")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Sil",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                else -> Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isLockedOut) { handleDigit(key) }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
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
}

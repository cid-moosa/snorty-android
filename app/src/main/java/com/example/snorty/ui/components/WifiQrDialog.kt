package com.example.snorty.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticAmber
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private fun generateQrBitmap(payload: String, sizePx: Int = 640): Bitmap? {
    return try {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    } catch (_: Throwable) {
        null
    }
}

/**
 * Offline Wi-Fi QR code modal dialog using ZXing (zero API keys, zero network calls).
 */
@Composable
fun WifiQrDialog(
    network: WifiNetwork,
    matchedRule: KnownSmellRule? = null,
    onEditCredentials: ((WifiNetwork) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val protocol = SnortyLogic.parseSecurityProtocol(network.capabilities)
    val isOpen = protocol == "Open"
    val effectivePass = remember(network.savedPassphrase, matchedRule, network.ssid, network.bssid) {
        when {
            !network.savedPassphrase.isNullOrBlank() -> network.savedPassphrase
            matchedRule != null -> SnortyLogic.generateRulePassword(matchedRule, network)
            else -> null
        }
    }
    val keySourceLabel = when {
        !network.savedPassphrase.isNullOrBlank() -> "Saved passphrase"
        matchedRule != null -> "Snorty Smell key (${matchedRule.ssidModifier})"
        else -> null
    }
    val canGenerate = isOpen || !effectivePass.isNullOrBlank()

    var revealPass by remember { mutableStateOf(false) }

    val qrBitmap = remember(network.ssid, effectivePass, network.capabilities, canGenerate) {
        if (!canGenerate) null
        else {
            val payload = SnortyLogic.buildWifiQrPayload(
                ssid = network.ssid,
                passphrase = effectivePass,
                capabilities = network.capabilities,
                isHidden = network.ssid.isBlank()
            )
            generateQrBitmap(payload)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (state.isDark) Color(0xF8111824) else Color(0xFCFFFFFF),
            border = BorderStroke(1.2.dp, state.accent.border),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = state.accent.text,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = network.ssid.ifBlank { "<Hidden SSID>" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = state.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$protocol · ${SnortyLogic.getFrequencyBand(network.frequency)}",
                                style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                                color = state.textSecondary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (qrBitmap != null) {
                    // Pure white quiet-zone container for instant camera scanning
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Wi-Fi QR Code for ${network.ssid}",
                            modifier = Modifier.size(216.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Scan with any phone camera to join offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = state.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (!effectivePass.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(state.glassSubtleFillColor)
                                .border(1.dp, state.glassBorderColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = keySourceLabel ?: "Passphrase",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = state.textSecondary
                                )
                                Text(
                                    text = if (revealPass) effectivePass else "••••••••••••",
                                    style = MonoTelemetryStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                    color = state.accent.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { revealPass = !revealPass },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (revealPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Show or hide passphrase",
                                    tint = state.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { ClipboardHelper.copyText(context, "Passphrase", effectivePass) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy passphrase",
                                    tint = state.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SemanticAmber.copy(alpha = 0.12f))
                            .border(1.dp, SemanticAmber.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = SemanticAmber, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No password saved yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = state.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Save the passphrase for this $protocol network first so Snorty can generate a scannable login QR code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = state.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (onEditCredentials != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onEditCredentials(network)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = state.accent.solid,
                                contentColor = state.accent.onSolid
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Passphrase", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    color = state.glassSubtleFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = state.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

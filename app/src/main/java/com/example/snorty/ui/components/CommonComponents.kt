package com.example.snorty.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.SnortyMotion
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.animation.shimmerBrush
import com.example.snorty.ui.theme.LiquidGlassPanel
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoFontFamily
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticAmber
import com.example.snorty.ui.theme.SemanticEmeraldDark
import com.example.snorty.ui.theme.SemanticEmeraldLight
import com.example.snorty.ui.theme.SemanticRose
import com.example.snorty.ui.theme.SemanticSky
import kotlin.math.abs

object ClipboardHelper {
    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
    }
}

/**
 * 4-Bar Signal Strength Meter mirroring Web `SignalBars.tsx`.
 */
@Composable
fun SignalBars(
    levelDbm: Int,
    highlightAccent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val bars = SnortyLogic.calculateSignalLevel(levelDbm)
    val activeColor = when {
        highlightAccent -> state.accent.solid
        bars >= 3 -> if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight
        bars == 2 -> SemanticAmber
        else -> SemanticRose
    }
    val inactiveColor = if (state.isDark) Color.White.copy(alpha = 0.15f) else Color(0xFF0F172A).copy(alpha = 0.12f)
    val barHeights = listOf(5.dp, 8.dp, 12.dp, 16.dp)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        barHeights.forEachIndexed { idx, height ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height)
                    .clip(CircleShape)
                    .background(if (idx < bars) activeColor else inactiveColor)
            )
        }
    }
}

/**
 * Translucent Liquid Glass Switch with spring thumb slide honoring reducedMotion.
 */
@Composable
fun SettingSwitch(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) state.accent.solid else {
            if (state.isDark) Color.White.copy(alpha = 0.15f) else Color(0xFFCBD5E1)
        },
        animationSpec = SnortyMotion.standardSpring(state.preferences.reducedMotion),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = SnortyMotion.standardSpring(state.preferences.reducedMotion),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Dual MAC Copy chips: Exact (`AA:BB:CC:DD:EE:FF`) and Clean (`AABBCCDDEEFF` without colons).
 */
@Composable
fun DualMacCopyChips(
    bssid: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val cleanMac = remember(bssid) { SnortyLogic.getCleanMac(bssid) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = { ClipboardHelper.copyText(context, "Exact MAC", bssid.uppercase()) },
            shape = RoundedCornerShape(8.dp),
            color = state.glassSubtleFillColor,
            border = BorderStroke(1.dp, state.glassBorderColor),
            modifier = Modifier.bounceClick()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy MAC", style = MaterialTheme.typography.labelSmall, color = state.textPrimary)
            }
        }

        Surface(
            onClick = { ClipboardHelper.copyText(context, "Clean MAC", cleanMac) },
            shape = RoundedCornerShape(8.dp),
            color = state.accent.soft,
            border = BorderStroke(1.dp, state.accent.border),
            modifier = Modifier.bounceClick()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Clean",
                    style = MaterialTheme.typography.labelSmall,
                    color = state.accent.text,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Shimmer skeleton row during active Wi-Fi sweeps.
 */
@Composable
fun SkeletonNetworkRow() {
    val state = LocalSnortyThemeState.current
    val brush = shimmerBrush()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = state.rowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.52f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.36f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(brush)
        )
    }
}

/**
 * Interactive 2.4 GHz & 5 GHz RF Channel Spectrum Canvas with translucent Bezier domes.
 */
@Composable
fun SpectrumCanvas(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    selectedBssid: String?,
    onSelectNetwork: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    var spectrumBand by remember { mutableStateOf("5") }
    val textMeasurer: TextMeasurer = rememberTextMeasurer()

    val bandNetworks = remember(networks, spectrumBand) {
        networks.filter { net ->
            val band = SnortyLogic.getFrequencyBand(net.frequency)
            if (spectrumBand == "2.4") band == "2.4 GHz" else band == "5 GHz"
        }
    }

    LiquidGlassPanel(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Channel Spectrum",
                    style = MaterialTheme.typography.titleSmall,
                    color = state.textPrimary
                )
                Text(
                    text = "${bandNetworks.size} ${if (bandNetworks.size == 1) "AP" else "APs"} active on ${if (spectrumBand == "2.4") "2.4 GHz" else "5 GHz"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = state.textSecondary
                )
            }

            // Band segmented pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF0F172A).copy(alpha = 0.06f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf("2.4" to "2.4 GHz", "5" to "5 GHz").forEach { (id, label) ->
                    val active = spectrumBand == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) {
                                    if (state.isDark) Color.White.copy(alpha = 0.16f) else Color.White
                                } else Color.Transparent
                            )
                            .clickable { spectrumBand = id }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) state.textPrimary else state.textSecondary,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val plotBg = if (state.isDark) Color.Black.copy(alpha = 0.25f) else Color(0xFF0F172A).copy(alpha = 0.03f)
        val gridStroke = if (state.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.10f)
        val axisLabelColor = state.textSecondary

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(plotBg)
                .border(1.dp, state.glassBorderColor, RoundedCornerShape(14.dp))
        ) {
            val canvasWidthPx = constraints.maxWidth.toFloat()

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .pointerInput(bandNetworks, spectrumBand, canvasWidthPx) {
                        detectTapGestures { offset ->
                            if (bandNetworks.isEmpty()) return@detectTapGestures
                            val padLeft = 36.dp.toPx()
                            val padRight = 18.dp.toPx()
                            val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                            val closest = bandNetworks.minByOrNull { net ->
                                val ch = SnortyLogic.frequencyToChannel(net.frequency)
                                val cx = if (spectrumBand == "2.4") {
                                    val c = ch.coerceIn(1, 13)
                                    padLeft + ((c - 1) / 12f) * plotW
                                } else {
                                    val c = (if (ch == 0) 36 else ch).coerceIn(36, 165)
                                    padLeft + ((c - 36) / 129f) * plotW
                                }
                                abs(offset.x - cx)
                            }
                            if (closest != null) {
                                onSelectNetwork(closest.bssid)
                            }
                        }
                    }
            ) {
                val padLeft = 36.dp.toPx()
                val padRight = 18.dp.toPx()
                val padTop = 18.dp.toPx()
                val padBottom = 22.dp.toPx()
                val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baseY = padTop + plotH

                val minDbm = -95f
                val maxDbm = -35f

                fun dbmToY(dbm: Int): Float {
                    val clamped = dbm.toFloat().coerceIn(minDbm, maxDbm)
                    val ratio = (clamped - minDbm) / (maxDbm - minDbm)
                    return padTop + plotH * (1f - ratio)
                }

                fun channelToX(ch: Int): Float {
                    return if (spectrumBand == "2.4") {
                        val c = (if (ch == 0) 6 else ch).coerceIn(1, 13)
                        padLeft + ((c - 1) / 12f) * plotW
                    } else {
                        val c = (if (ch == 0) 36 else ch).coerceIn(36, 165)
                        padLeft + ((c - 36) / 129f) * plotW
                    }
                }

                // Y grid lines & dBm labels
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                val labelStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 8.sp,
                    color = axisLabelColor
                )
                listOf(-40, -60, -80).forEach { dbm ->
                    val y = dbmToY(dbm)
                    drawLine(
                        color = gridStroke,
                        start = Offset(padLeft, y),
                        end = Offset(size.width - padRight, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    val measured = textMeasurer.measure("$dbm", labelStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (padLeft - measured.size.width - 5.dp.toPx()).coerceAtLeast(2f),
                            y = y - measured.size.height / 2f
                        )
                    )
                }

                // Baseline
                drawLine(
                    color = gridStroke.copy(alpha = 0.25f),
                    start = Offset(padLeft, baseY),
                    end = Offset(size.width - padRight, baseY),
                    strokeWidth = 1.dp.toPx()
                )

                // X channel ticks
                val xTicks = if (spectrumBand == "2.4") listOf(1, 3, 6, 9, 11, 13) else listOf(36, 48, 64, 100, 149, 165)
                xTicks.forEach { ch ->
                    val x = channelToX(ch)
                    val text = if (ch == 1 || ch == 36 || ch == 165) "CH $ch" else "$ch"
                    val measured = textMeasurer.measure(text, labelStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (x - measured.size.width / 2f).coerceIn(padLeft, size.width - measured.size.width - 4f),
                            y = baseY + 5.dp.toPx()
                        )
                    )
                }

                // Signal cubic Bezier domes
                bandNetworks.forEach { net ->
                    val ch = SnortyLogic.frequencyToChannel(net.frequency)
                    val cx = channelToX(ch)
                    val peakY = dbmToY(net.level)
                    val halfSpan = if (spectrumBand == "2.4") {
                        if (net.channelWidth >= 40) 34.dp.toPx() else 22.dp.toPx()
                    } else {
                        when {
                            net.channelWidth >= 160 -> 34.dp.toPx()
                            net.channelWidth >= 80 -> 24.dp.toPx()
                            else -> 16.dp.toPx()
                        }
                    }

                    val leftX = (cx - halfSpan).coerceAtLeast(padLeft)
                    val rightX = (cx + halfSpan).coerceAtMost(size.width - padRight)
                    val ctrlOffset = (rightX - leftX) * 0.28f

                    val domePath = Path().apply {
                        moveTo(leftX, baseY)
                        cubicTo(
                            leftX + ctrlOffset, baseY,
                            cx - ctrlOffset * 0.65f, peakY,
                            cx, peakY
                        )
                        cubicTo(
                            cx + ctrlOffset * 0.65f, peakY,
                            rightX - ctrlOffset, baseY,
                            rightX, baseY
                        )
                        close()
                    }

                    val isMatched = SnortyLogic.matchNetworkToRule(net, rules) != null
                    val isSelected = selectedBssid != null && selectedBssid.equals(net.bssid, ignoreCase = true)
                    val domeColor = when {
                        isMatched -> state.accent.solid
                        isSelected -> SemanticSky
                        else -> Color(0xFF94A3B8)
                    }
                    val fillAlpha = when {
                        isSelected -> 0.34f
                        isMatched -> 0.22f
                        else -> 0.11f
                    }

                    drawPath(path = domePath, color = domeColor.copy(alpha = fillAlpha))
                    drawPath(
                        path = domePath,
                        color = domeColor.copy(alpha = if (isSelected || isMatched) 0.92f else 0.65f),
                        style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.25.dp.toPx())
                    )
                    drawCircle(
                        color = domeColor,
                        radius = if (isSelected) 3.5.dp.toPx() else 2.dp.toPx(),
                        center = Offset(cx, peakY)
                    )

                    if (isSelected) {
                        val label = net.ssid.ifBlank { "Hidden" }.take(12)
                        val peakStyle = MonoTelemetryStyle.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMatched) state.accent.text else state.textPrimary
                        )
                        val measured = textMeasurer.measure(label, peakStyle)
                        val textX = (cx - measured.size.width / 2f)
                            .coerceIn(padLeft + 2f, (size.width - padRight - measured.size.width - 2f).coerceAtLeast(padLeft))
                        val textY = (peakY - measured.size.height - 4.dp.toPx()).coerceAtLeast(3.dp.toPx())
                        drawText(textLayoutResult = measured, topLeft = Offset(textX, textY))
                    }
                }
            }
        }
    }
}

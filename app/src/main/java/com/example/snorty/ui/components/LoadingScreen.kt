package com.example.snorty.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.BuildConfig
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle

@Composable
fun SnortyLoadingScreen(
    progress: Float,
    statusText: String,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val reducedMotion = state.preferences.reducedMotion

    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )

    val infinite = rememberInfiniteTransition(label = "radarSplash")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarSweep"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarPulse"
    )

    val bgTop = if (state.isDark) Color(0xFF070B11) else Color(0xFFEEF3F8)
    val bgBottom = if (state.isDark) Color(0xFF0F1724) else Color(0xFFDFE8F2)
    val accentColor = state.accent.solid

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated RF Radar Emblem
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f - 6.dp.toPx()

                    // Subtle concentric range rings
                    listOf(0.45f, 0.72f, 1f).forEach { factor ->
                        drawCircle(
                            color = accentColor.copy(alpha = if (state.isDark) 0.16f else 0.20f),
                            radius = maxR * factor,
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    // Expanding pulse wave
                    if (!reducedMotion) {
                        drawCircle(
                            color = accentColor.copy(alpha = (1f - pulse) * 0.35f),
                            radius = maxR * (0.35f + pulse * 0.65f),
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Crosshair ticks
                    drawLine(
                        color = state.glassBorderColor,
                        start = Offset(center.x - maxR, center.y),
                        end = Offset(center.x + maxR, center.y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = state.glassBorderColor,
                        start = Offset(center.x, center.y - maxR),
                        end = Offset(center.x, center.y + maxR),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Sweeping arc wedge
                    val sweepStart = if (reducedMotion) -90f else sweepAngle
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.65f to accentColor.copy(alpha = 0.05f),
                            1f to accentColor.copy(alpha = 0.55f),
                            center = center
                        ),
                        startAngle = sweepStart,
                        sweepAngle = 72f,
                        useCenter = true,
                        topLeft = Offset(center.x - maxR, center.y - maxR),
                        size = Size(maxR * 2f, maxR * 2f)
                    )

                    // Bright leading arc rim
                    drawArc(
                        color = accentColor,
                        startAngle = sweepStart + 64f,
                        sweepAngle = 14f,
                        useCenter = false,
                        topLeft = Offset(center.x - maxR, center.y - maxR),
                        size = Size(maxR * 2f, maxR * 2f),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Center icon badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(state.accent.soft)
                        .border(1.5.dp, state.accent.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiFind,
                        contentDescription = "Snorty",
                        tint = state.accent.text,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "SNORTY",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 5.sp
                    ),
                    color = state.textPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = state.accent.text,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(state.accent.soft)
                        .border(1.dp, state.accent.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Wi-Fi Scanner · Wardrive Map · Encrypted Vault",
                style = MaterialTheme.typography.bodySmall,
                color = state.textSecondary
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Linear progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (state.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(smoothProgress)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                color = state.textSecondary
            )
        }
    }
}

package com.example.snorty.ui.theme

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.R
import com.example.snorty.model.NavTab
import com.example.snorty.ui.animation.SnortyMotion
import com.example.snorty.ui.animation.bounceClick
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * Optical Studio Backdrop: renders dark/light refractive backdrop images with smooth crossfade
 * and soft accent-tinted ambient light caustics, registered as a Haze source.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = LocalSnortyThemeState.current
    val darkAlpha by animateFloatAsState(
        targetValue = if (state.isDark) 0.65f else 0f,
        animationSpec = if (state.preferences.reducedMotion) snap() else tween(420),
        label = "darkBackdropAlpha"
    )
    val lightAlpha by animateFloatAsState(
        targetValue = if (state.isDark) 0f else 0.82f,
        animationSpec = if (state.preferences.reducedMotion) snap() else tween(420),
        label = "lightBackdropAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (state.isDark) CanvasDark else CanvasLight)
    ) {
        // Backdrop layer registered as Haze source
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = state.hazeState)
        ) {
            Image(
                painter = painterResource(id = R.drawable.liquid_glass_dark_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(darkAlpha)
            )
            Image(
                painter = painterResource(id = R.drawable.liquid_glass_light_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(lightAlpha)
            )

            // Soft accent-tinted ambient light caustics
            Box(
                modifier = Modifier
                    .size(360.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 90.dp, y = (-80).dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                state.accent.ambient.copy(alpha = if (state.isDark) 0.16f else 0.13f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(340.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-80).dp, y = 90.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                state.accent.ambient.copy(alpha = if (state.isDark) 0.11f else 0.09f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        content()
    }
}

/**
 * Optical Liquid Glass Modifier:
 * Translucent glass fill + 1.dp hairline border + subtle top inner specular highlight +
 * Haze real-time background blur on API 31+ (with clean translucent fallback below API 31).
 */
fun Modifier.liquidGlass(
    shape: Shape? = null,
    strong: Boolean = false,
    subtle: Boolean = false,
    borderColor: Color? = null
): Modifier = composed {
    val state = LocalSnortyThemeState.current
    val resolvedShape = shape ?: RoundedCornerShape(
        if (strong) state.controlRadius else state.cardRadius
    )
    val fill = when {
        subtle -> state.glassSubtleFillColor
        strong -> state.glassStrongFillColor
        else -> state.glassFillColor
    }
    val resolvedBorder = borderColor ?: state.glassBorderColor
    val blurRadius = if (strong) state.glassBlurRadius + 6.dp else state.glassBlurRadius
    val specularColor = state.glassSpecularColor

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.hazeEffect(
            state = state.hazeState,
            style = HazeStyle(
                backgroundColor = fill,
                tint = HazeTint(fill),
                blurRadius = blurRadius
            )
        )
    } else {
        Modifier.background(fill)
    }

    this
        .clip(resolvedShape)
        .then(blurModifier)
        .background(fill.copy(alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.35f else fill.alpha))
        .border(BorderStroke(1.dp, resolvedBorder), resolvedShape)
        .drawWithContent {
            drawContent()
            // Subtle top inner specular highlight edge (guarded against narrow layouts)
            if (size.width > 24f) {
                drawLine(
                    color = specularColor,
                    start = Offset(x = 12f, y = 1.dp.toPx()),
                    end = Offset(x = size.width - 12f, y = 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
}

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    shape: Shape? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val state = LocalSnortyThemeState.current
    val resolvedShape = shape ?: RoundedCornerShape(
        if (strong) state.controlRadius else state.cardRadius
    )
    Column(
        modifier = modifier
            .liquidGlass(shape = resolvedShape, strong = strong, borderColor = borderColor)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Top Floating Glass App Bar (48.dp height) with Snorty wordmark + 1 contextual action button.
 */
@Composable
fun SnortyTopGlassBar(
    activeTab: NavTab,
    isScanning: Boolean,
    isWardriving: Boolean,
    onNavigateToScanner: () -> Unit,
    onTriggerScan: () -> Unit,
    onToggleWardrive: () -> Unit,
    onExportBundle: () -> Unit,
    onOpenNewRule: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val spinTransition = rememberInfiniteTransition(label = "scanSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(48.dp)
            .liquidGlass(shape = RoundedCornerShape(state.controlRadius), strong = true)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Snorty",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = state.textPrimary,
            maxLines = 1,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onNavigateToScanner
                )
                .padding(vertical = 6.dp, horizontal = 4.dp)
        )

        when (activeTab) {
            NavTab.SCANNER -> {
                Button(
                    onClick = onTriggerScan,
                    enabled = !isScanning,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = state.accent.solid,
                        contentColor = state.accent.onSolid,
                        disabledContainerColor = state.accent.solid.copy(alpha = 0.7f),
                        disabledContentColor = state.accent.onSolid
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .bounceClick()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier
                            .size(15.dp)
                            .rotate(if (isScanning && !state.preferences.reducedMotion) spinAngle else 0f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isScanning) "Scanning" else "Scan Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            NavTab.WARDRIVE -> {
                val bg = if (isWardriving) SemanticRose.copy(alpha = 0.14f) else state.glassSubtleFillColor
                val fg = if (isWardriving) SemanticRose else state.textPrimary
                Surface(
                    onClick = onToggleWardrive,
                    shape = CircleShape,
                    color = bg,
                    border = BorderStroke(1.dp, if (isWardriving) SemanticRose.copy(alpha = 0.35f) else state.glassBorderColor),
                    modifier = Modifier
                        .height(34.dp)
                        .bounceClick()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isWardriving) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isWardriving) "Stop Session" else "Quick Start",
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            NavTab.VAULT -> {
                Button(
                    onClick = onExportBundle,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = state.accent.solid,
                        contentColor = state.accent.onSolid
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .bounceClick()
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export .snorty", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, maxLines = 1)
                }
            }
            NavTab.WORKSHOP -> {
                Button(
                    onClick = onOpenNewRule,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = state.accent.solid,
                        contentColor = state.accent.onSolid
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .bounceClick()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Rule", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, maxLines = 1)
                }
            }
            NavTab.SETTINGS -> {
                Surface(
                    onClick = onResetSettings,
                    shape = CircleShape,
                    color = state.glassSubtleFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier
                        .height(34.dp)
                        .bounceClick()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Reset Defaults", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, color = state.textPrimary, maxLines = 1)
                    }
                }
            }
        }
    }
}

private data class DockTabSpec(
    val tab: NavTab,
    val label: String,
    val icon: ImageVector
)

private val DOCK_TABS = listOf(
    DockTabSpec(NavTab.SCANNER, "Scanner", Icons.Rounded.Radio),
    DockTabSpec(NavTab.WARDRIVE, "Wardrive", Icons.Rounded.CompassCalibration),
    DockTabSpec(NavTab.VAULT, "Vault", Icons.Rounded.Archive),
    DockTabSpec(NavTab.WORKSHOP, "Workshop", Icons.Rounded.Build),
    DockTabSpec(NavTab.SETTINGS, "Settings", Icons.Rounded.Settings)
)

/**
 * Floating 5-Tab Bottom Glass Dock (64.dp height, 48.dp+ touch targets, spring sliding active capsule).
 */
@Composable
fun SnortyBottomGlassDock(
    activeTab: NavTab,
    isWardriving: Boolean,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val activeIndex = DOCK_TABS.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .height(64.dp)
            .liquidGlass(shape = RoundedCornerShape(state.controlRadius + 4.dp), strong = true)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        val tabWidth = maxWidth / DOCK_TABS.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * activeIndex,
            animationSpec = SnortyMotion.standardSpring(state.preferences.reducedMotion),
            label = "dockIndicatorOffset"
        )

        // Spring-animated sliding glass capsule behind the active tab
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .padding(2.dp)
                .clip(RoundedCornerShape(state.controlRadius))
                .background(state.accent.soft)
                .border(1.dp, state.accent.border, RoundedCornerShape(state.controlRadius))
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DOCK_TABS.forEach { spec ->
                val selected = spec.tab == activeTab
                val fg = if (selected) state.accent.text else state.textSecondary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(state.controlRadius))
                        .bounceClick(scaleDown = 0.94f) { onSelectTab(spec.tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.label,
                                tint = fg,
                                modifier = Modifier.size(19.dp)
                            )
                            if (spec.tab == NavTab.WARDRIVE && isWardriving) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .clip(CircleShape)
                                        .background(state.accent.solid)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = spec.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

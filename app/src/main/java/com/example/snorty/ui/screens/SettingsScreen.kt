package com.example.snorty.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.model.AuthUserSummary
import com.example.snorty.model.CornerStyle
import com.example.snorty.model.GlassIntensity
import com.example.snorty.model.MapTypeOption
import com.example.snorty.model.SnortyPreferences
import com.example.snorty.model.SnortyThemeMode
import com.example.snorty.model.UiDensity
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.components.SettingSwitch
import com.example.snorty.ui.theme.LiquidGlassPanel
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SnortyAccentPalettes
import com.example.snorty.wifi.LocationTracker

@Composable
fun SettingsScreen(
    ruleCount: Int,
    authUser: AuthUserSummary?,
    authLoading: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onUpdatePreferences: ((SnortyPreferences) -> SnortyPreferences) -> Unit,
    onNavigateToWorkshop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val prefs = state.preferences

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Settings & UI Customization", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Tune Liquid Glass optics, corner geometry, layout density, visible panels, and radio behavior — all changes apply live.",
                    style = MaterialTheme.typography.bodySmall,
                    color = state.textSecondary
                )
            }
        }

        // 1. Theme & Optical Accent
        item {
            LiquidGlassPanel {
                SectionHeader(icon = Icons.Rounded.Palette, title = "Theme & Optical Accent", subtitle = "Surface lighting mode and refractive accent palette", accentIcon = true)
                Spacer(modifier = Modifier.height(14.dp))

                Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(state.controlRadius))
                        .background(state.glassSubtleFillColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(SnortyThemeMode.SYSTEM, "System", Icons.Rounded.PhoneAndroid),
                        Triple(SnortyThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                        Triple(SnortyThemeMode.DARK, "Dark", Icons.Rounded.DarkMode)
                    ).forEach { (mode, label, icon) ->
                        val selected = prefs.themeMode == mode
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape((state.controlRadius - 4.dp).coerceAtLeast(2.dp)))
                                .background(
                                    if (selected) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable { onUpdatePreferences { it.copy(themeMode = mode) } }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) state.textPrimary else state.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) state.textPrimary else state.textSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = state.dividerColor)
                Spacer(modifier = Modifier.height(12.dp))

                Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SnortyAccentPalettes.forEach { palette ->
                        val selected = prefs.accentColor == palette.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) state.accent.soft else state.glassSubtleFillColor)
                                .border(1.dp, if (selected) state.accent.border else state.glassBorderColor, RoundedCornerShape(14.dp))
                                .bounceClick { onUpdatePreferences { it.copy(accentColor = palette.id) } }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.swatch),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = palette.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = state.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }

        // 2. Interface Customization
        item {
            LiquidGlassPanel {
                SectionHeader(icon = Icons.Rounded.Tune, title = "Interface Customization", subtitle = "Tune glass refraction, card geometry, density, and active panels")
                Spacer(modifier = Modifier.height(14.dp))

                SegmentedSettingRow(
                    title = "Glass Material",
                    badge = prefs.glassIntensity.label.uppercase(),
                    options = GlassIntensity.entries.map { it to it.label },
                    selected = prefs.glassIntensity,
                    onSelect = { g -> onUpdatePreferences { it.copy(glassIntensity = g) } }
                )

                Spacer(modifier = Modifier.height(12.dp))
                SegmentedSettingRow(
                    title = "Corner Geometry",
                    badge = prefs.cornerStyle.label.uppercase(),
                    options = CornerStyle.entries.map { it to it.label },
                    selected = prefs.cornerStyle,
                    onSelect = { c -> onUpdatePreferences { it.copy(cornerStyle = c) } }
                )

                Spacer(modifier = Modifier.height(12.dp))
                SegmentedSettingRow(
                    title = "List Density",
                    badge = prefs.density.label.uppercase(),
                    options = UiDensity.entries.map { it to it.label },
                    selected = prefs.density,
                    onSelect = { d -> onUpdatePreferences { it.copy(density = d) } }
                )

                Spacer(modifier = Modifier.height(12.dp))
                SegmentedSettingRow(
                    title = "Default Map Style",
                    badge = prefs.defaultMapType.label.uppercase(),
                    options = MapTypeOption.entries.map { it to it.label },
                    selected = prefs.defaultMapType,
                    onSelect = { m -> onUpdatePreferences { it.copy(defaultMapType = m) } }
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = state.dividerColor)

                SwitchRow(
                    title = "Show MAC (BSSID) in Lists",
                    subtitle = "Hide MAC addresses on collapsed rows for a cleaner minimal phone layout",
                    checked = prefs.showBssidInList,
                    onToggle = { onUpdatePreferences { it.copy(showBssidInList = !it.showBssidInList) } }
                )
                HorizontalDivider(color = state.dividerColor)

                SwitchRow(
                    title = "Show RF Channel Spectrum",
                    subtitle = "Display live 2.4 & 5 GHz channel curve graph in Scanner",
                    checked = prefs.showSpectrum,
                    onToggle = { onUpdatePreferences { it.copy(showSpectrum = !it.showSpectrum) } }
                )
                HorizontalDivider(color = state.dividerColor)

                SwitchRow(
                    title = "Show Map Telemetry Overlay",
                    subtitle = "Display live in-range & saved pin counter on the Wardrive Map",
                    checked = prefs.showMapTelemetry,
                    onToggle = { onUpdatePreferences { it.copy(showMapTelemetry = !it.showMapTelemetry) } },
                    leadingIcon = Icons.Rounded.Layers
                )
                HorizontalDivider(color = state.dividerColor)

                SwitchRow(
                    title = "Reduce Motion",
                    subtitle = "Disable spring animations and glass transitions across the interface",
                    checked = prefs.reducedMotion,
                    onToggle = { onUpdatePreferences { it.copy(reducedMotion = !it.reducedMotion) } }
                )
            }
        }

        // 3. Radio & Lifecycle
        item {
            LiquidGlassPanel {
                SectionHeader(icon = Icons.Rounded.Radio, title = "Radio & Lifecycle", subtitle = "Location automation and Wardrive sweep timing")
                Spacer(modifier = Modifier.height(8.dp))

                SwitchRow(
                    title = "Auto Location Lifecycle",
                    subtitle = "Enable Wi-Fi & Location on start, release on background",
                    checked = prefs.autoLocationLifecycle,
                    onToggle = { onUpdatePreferences { it.copy(autoLocationLifecycle = !it.autoLocationLifecycle) } }
                )
                HorizontalDivider(color = state.dividerColor)

                SwitchRow(
                    title = "GPS / Location Service",
                    subtitle = "Required for Snorty Agent instant connect & Wardrive pins",
                    checked = prefs.locationEnabled,
                    onToggle = {
                        val next = !prefs.locationEnabled
                        onUpdatePreferences { it.copy(locationEnabled = next) }
                        if (next && !LocationTracker.isSystemLocationEnabled(context)) {
                            LocationTracker.openLocationSettings(context)
                        }
                    },
                    leadingIcon = Icons.Rounded.LocationOn
                )
                HorizontalDivider(color = state.dividerColor)

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Wardrive Scan Interval", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                    Text("${prefs.wardriveIntervalMs / 1000L}s cycle", style = MonoTelemetryStyle.copy(fontSize = 11.sp), color = state.textSecondary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(state.glassSubtleFillColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(2000L to "2s", 3000L to "3s", 4000L to "4s", 6000L to "6s").forEach { (ms, label) ->
                        val active = prefs.wardriveIntervalMs == ms
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable { onUpdatePreferences { it.copy(wardriveIntervalMs = ms) } }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MonoTelemetryStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                color = if (active) state.textPrimary else state.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 4. Account Sync Card
        item {
            LiquidGlassPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(state.accent.soft)
                                .border(1.dp, state.accent.border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Google Cloud Vault Sync", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                            Text(
                                text = when {
                                    authUser != null -> authUser.email ?: authUser.displayName ?: "Signed in — Firebase Firestore sync active"
                                    prefs.operatorAlias.isNotBlank() -> "Local profile: ${prefs.operatorAlias} (sign in to sync across devices)"
                                    else -> "Sync saved Wi-Fi networks & rules across devices via Firebase"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = state.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (authUser != null) {
                        Surface(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sign Out", style = MaterialTheme.typography.labelMedium, color = state.textPrimary)
                            }
                        }
                    } else {
                        Button(
                            onClick = onSignIn,
                            enabled = !authLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (authLoading) "Signing in..." else "Sign In", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 5. Workshop Shortcut Card
        item {
            LiquidGlassPanel(
                modifier = Modifier.bounceClick { onNavigateToWorkshop() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(state.accent.soft)
                                .border(1.dp, state.accent.border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Workshop", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                            Text(
                                "Configure MAC extraction & $ruleCount known Wi-Fi ${if (ruleCount == 1) "pattern" else "patterns"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = state.textSecondary
                            )
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = state.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentIcon: Boolean = false
) {
    val state = LocalSnortyThemeState.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (accentIcon) state.accent.soft else state.glassSubtleFillColor)
                .border(1.dp, if (accentIcon) state.accent.border else state.glassBorderColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (accentIcon) state.accent.text else state.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
        }
    }
}

@Composable
private fun <T> SegmentedSettingRow(
    title: String,
    badge: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val state = LocalSnortyThemeState.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
            Text(badge, style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.textSecondary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(state.controlRadius))
                .background(state.glassSubtleFillColor)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (value, label) ->
                val active = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape((state.controlRadius - 4.dp).coerceAtLeast(2.dp)))
                        .background(
                            if (active) {
                                if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                            } else Color.Transparent
                        )
                        .clickable { onSelect(value) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = if (options.size >= 4) 10.sp else 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) state.textPrimary else state.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    val state = LocalSnortyThemeState.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = state.textSecondary, modifier = Modifier.padding(top = 2.dp, end = 8.dp).size(16.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        SettingSwitch(checked = checked, onToggle = onToggle)
    }
}

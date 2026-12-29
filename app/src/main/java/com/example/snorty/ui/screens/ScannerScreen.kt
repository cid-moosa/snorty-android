package com.example.snorty.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.BandFilter
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.SnortyMotion
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.components.DualMacCopyChips
import com.example.snorty.ui.components.SignalBars
import com.example.snorty.ui.components.SkeletonNetworkRow
import com.example.snorty.ui.components.SpectrumCanvas
import com.example.snorty.ui.theme.LiquidGlassPanel
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticAmber
import com.example.snorty.ui.theme.SemanticEmeraldDark
import com.example.snorty.ui.theme.SemanticEmeraldLight
import com.example.snorty.ui.theme.SemanticSky
import com.example.snorty.ui.theme.liquidGlass
import com.example.snorty.wifi.LocationTracker

@Composable
fun ScannerScreen(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    isScanning: Boolean,
    searchQuery: String,
    bandFilter: BandFilter,
    expandedBssid: String?,
    hasPermissions: Boolean,
    isLocationEnabled: Boolean,
    onRequestPermissions: () -> Unit,
    onSearchChange: (String) -> Unit,
    onBandFilterChange: (BandFilter) -> Unit,
    onToggleExpand: (String?) -> Unit,
    onOpenAgent: (WifiNetwork, KnownSmellRule) -> Unit,
    onOpenSaveModal: (WifiNetwork) -> Unit,
    onLocateOnMap: (String) -> Unit,
    onTriggerScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val prefs = state.preferences

    val inRangeNetworks = remember(networks) {
        networks.filter { it.inRange }
    }
    val filteredNetworks = remember(inRangeNetworks, rules, searchQuery, bandFilter) {
        SnortyLogic.filterNetworks(inRangeNetworks, rules, searchQuery, bandFilter)
    }
    val matchedCount = remember(inRangeNetworks, rules) {
        inRangeNetworks.count { SnortyLogic.matchNetworkToRule(it, rules) != null }
    }
    val peakRssi = remember(inRangeNetworks) {
        inRangeNetworks.maxByOrNull { it.level }?.level
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact header + inline unboxed metric strip
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = "Wi-Fi Spectrum Scanner",
                    style = MaterialTheme.typography.headlineMedium,
                    color = state.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricInline(
                        value = "${inRangeNetworks.size}",
                        label = "APs in range",
                        valueColor = state.textPrimary
                    )
                    Text("·", color = state.textSecondary)
                    MetricInline(
                        value = "$matchedCount",
                        label = "Known smells",
                        valueColor = state.accent.text
                    )
                    if (peakRssi != null) {
                        Text("·", color = state.textSecondary)
                        MetricInline(
                            value = "$peakRssi dBm",
                            label = "peak RSSI",
                            valueColor = state.textPrimary
                        )
                    }
                }
            }
        }

        // Permissions / GPS banners only if missing
        if (!hasPermissions) {
            item {
                LiquidGlassPanel(
                    borderColor = SemanticAmber.copy(alpha = 0.40f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = SemanticAmber, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wi-Fi & Location Permission Required", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                            Text("Grant runtime permissions so Android can deliver live 2.4 & 5 GHz scan frames.", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text("Grant", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else if (!isLocationEnabled) {
            item {
                LiquidGlassPanel(
                    borderColor = SemanticAmber.copy(alpha = 0.40f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = SemanticAmber, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("GPS / Location Service Disabled", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                            Text("Android requires Location active to scan nearby Wi-Fi BSSIDs.", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { LocationTracker.openLocationSettings(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = SemanticAmber, contentColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text("Enable", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Search input + horizontal segmented filter pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            "Search SSID, BSSID, vendor, or protocol...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = state.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = state.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(state.controlRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = state.accent.solid,
                        unfocusedBorderColor = state.glassBorderColor,
                        focusedContainerColor = state.glassSubtleFillColor,
                        unfocusedContainerColor = state.glassSubtleFillColor,
                        focusedTextColor = state.textPrimary,
                        unfocusedTextColor = state.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(state.controlRadius))
                        .background(state.glassSubtleFillColor)
                        .border(1.dp, state.glassBorderColor, RoundedCornerShape(state.controlRadius))
                        .horizontalScroll(rememberScrollState())
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BandFilter.entries.forEach { tab ->
                        val active = bandFilter == tab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape((state.controlRadius - 4.dp).coerceAtLeast(2.dp)))
                                .background(
                                    if (active) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable { onBandFilterChange(tab) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) state.textPrimary else state.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (tab == BandFilter.MATCHED) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "$matchedCount",
                                        style = MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = state.accent.text
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional RF Channel Spectrum Canvas
        if (prefs.showSpectrum) {
            item {
                SpectrumCanvas(
                    networks = inRangeNetworks,
                    rules = rules,
                    selectedBssid = expandedBssid,
                    onSelectNetwork = { bssid -> onToggleExpand(bssid) }
                )
            }
        }

        // Access Point List Header (virtualized rows prevent oversized Haze RenderNodes)
        item(key = "scanner_ap_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nearby Access Points (${filteredNetworks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = state.textPrimary
                )
                Text(
                    text = "Known Smells · RSSI",
                    style = MaterialTheme.typography.labelSmall,
                    color = state.textSecondary
                )
            }
        }

        when {
            isScanning && filteredNetworks.isEmpty() -> {
                item(key = "scanner_loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass()
                    ) {
                        repeat(6) { idx ->
                            SkeletonNetworkRow()
                            if (idx < 5) HorizontalDivider(color = state.dividerColor)
                        }
                    }
                }
            }
            filteredNetworks.isEmpty() -> {
                item(key = "scanner_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass()
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No matching networks found", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Adjust your search or band filter, or trigger a fresh RF sweep.", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onSearchChange("")
                                onBandFilterChange(BandFilter.ALL)
                                onTriggerScan()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text("Reset Filter & Scan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            else -> {
                itemsIndexed(
                    items = filteredNetworks,
                    key = { _, net -> net.bssid }
                ) { _, net ->
                    val matchedRule = SnortyLogic.matchNetworkToRule(net, rules)
                    val isExpanded = expandedBssid != null && expandedBssid.equals(net.bssid, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(state.controlRadius.coerceAtLeast(12.dp)),
                        color = state.glassFillColor,
                        border = BorderStroke(1.dp, if (matchedRule != null) state.accent.border else state.glassBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ScannerApRow(
                            network = net,
                            matchedRule = matchedRule,
                            expanded = isExpanded,
                            showBssidInList = prefs.showBssidInList,
                            onToggleExpand = {
                                onToggleExpand(if (isExpanded) null else net.bssid)
                            },
                            onOpenAgent = { if (matchedRule != null) onOpenAgent(net, matchedRule) },
                            onOpenSaveModal = { onOpenSaveModal(net) },
                            onLocateOnMap = { onLocateOnMap(net.bssid) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricInline(
    value: String,
    label: String,
    valueColor: Color
) {
    val state = LocalSnortyThemeState.current
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            style = MonoTelemetryStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            color = state.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ScannerApRow(
    network: WifiNetwork,
    matchedRule: KnownSmellRule?,
    expanded: Boolean,
    showBssidInList: Boolean,
    onToggleExpand: () -> Unit,
    onOpenAgent: () -> Unit,
    onOpenSaveModal: () -> Unit,
    onLocateOnMap: () -> Unit
) {
    val state = LocalSnortyThemeState.current
    val signalBars = SnortyLogic.calculateSignalLevel(network.level)
    val band = SnortyLogic.getFrequencyBand(network.frequency)
    val channel = SnortyLogic.frequencyToChannel(network.frequency)
    val security = SnortyLogic.parseSecurityProtocol(network.capabilities)
    val isConnected = network.connectionStatus == ConnectionStatus.CONNECTED

    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = SnortyMotion.standardSpring(state.preferences.reducedMotion),
        label = "rowChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (expanded) {
                    if (state.isDark) Color.White.copy(alpha = 0.055f) else Color(0xFF0F172A).copy(alpha = 0.04f)
                } else Color.Transparent
            )
    ) {
        // Minimal 2-line collapsed row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = state.rowVerticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (matchedRule != null) state.accent.soft
                        else if (state.isDark) Color.White.copy(alpha = 0.05f)
                        else Color(0xFF0F172A).copy(alpha = 0.04f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (matchedRule != null) state.accent.border else state.glassBorderColor,
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (signalBars > 0) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = if (matchedRule != null) state.accent.text else state.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = network.ssid.ifBlank { "<Hidden SSID>" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (matchedRule != null) state.accent.text else state.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (network.isSavedProfile) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdded,
                            contentDescription = "Saved in Vault",
                            tint = SemanticSky,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isConnected) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Connected",
                            tint = if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = buildString {
                    if (showBssidInList) {
                        append(network.bssid)
                        append(" · ")
                    }
                    append(band)
                    append(" · ")
                    append(if (matchedRule != null) "Known Smell" else security)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = if (matchedRule != null) state.accent.text.copy(alpha = 0.9f) else state.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${network.level} dBm",
                    style = MonoTelemetryStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = state.textPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                SignalBars(levelDbm = network.level, highlightAccent = matchedRule != null)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = state.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronAngle)
                )
            }
        }

        // Smoothly expanding inline detail drawer
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = SnortyMotion.standardSpring<IntSize>(state.preferences.reducedMotion)),
            exit = shrinkVertically(animationSpec = SnortyMotion.standardSpring<IntSize>(state.preferences.reducedMotion))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp)
            ) {
                HorizontalDivider(color = state.dividerColor)
                Spacer(modifier = Modifier.height(10.dp))

                // 2-Column Telemetry Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DetailCell(label = "MAC (BSSID)", value = network.bssid, mono = true, modifier = Modifier.weight(1f))
                    DetailCell(label = "Security", value = security, mono = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DetailCell(
                        label = "Channel",
                        value = "CH $channel · ${network.channelWidth} MHz (${network.frequency})",
                        mono = true,
                        modifier = Modifier.weight(1f)
                    )
                    DetailCell(label = "Vendor", value = network.vendor, mono = false, modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(10.dp))
                DualMacCopyChips(bssid = network.bssid)
                Spacer(modifier = Modifier.height(12.dp))

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (matchedRule != null) {
                        Button(
                            onClick = onOpenAgent,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = state.accent.solid,
                                contentColor = state.accent.onSolid
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Snorty Agent", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    Surface(
                        onClick = onOpenSaveModal,
                        shape = RoundedCornerShape(12.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier.bounceClick()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (network.isSavedProfile) "Vault" else "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                color = state.textPrimary
                            )
                        }
                    }

                    Surface(
                        onClick = onLocateOnMap,
                        shape = RoundedCornerShape(12.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier.bounceClick()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Map", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, color = state.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCell(
    label: String,
    value: String,
    mono: Boolean,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = state.textSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = if (mono) MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium) else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = state.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

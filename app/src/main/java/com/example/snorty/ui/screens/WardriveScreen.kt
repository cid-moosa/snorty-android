package com.example.snorty.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.BuildConfig
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MapTypeOption
import com.example.snorty.model.WardriveLog
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.components.DualMacCopyChips
import com.example.snorty.ui.components.SignalBars
import com.example.snorty.ui.theme.LiquidGlassPanel
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticAmber
import com.example.snorty.ui.theme.SemanticEmeraldDark
import com.example.snorty.ui.theme.SemanticEmeraldLight
import com.example.snorty.ui.theme.SemanticRose
import com.example.snorty.ui.theme.SemanticSky
import com.example.snorty.ui.theme.SemanticViolet
import com.example.snorty.ui.theme.liquidGlass
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerInfoWindowContent
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch

@Composable
fun WardriveScreen(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    isWardriving: Boolean,
    totalScans: Int,
    logs: List<WardriveLog>,
    focusedBssid: String?,
    hasLocationPermission: Boolean,
    onSelectBssid: (String?) -> Unit,
    onToggleWardrive: () -> Unit,
    onClearLogs: () -> Unit,
    onExportBundle: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenSaveModal: (WifiNetwork) -> Unit,
    onConnectOrStage: (WifiNetwork) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val prefs = state.preferences

    var activeMapType by remember(prefs.defaultMapType) { mutableStateOf(prefs.defaultMapType) }
    var fitTrigger by remember { mutableIntStateOf(0) }

    val uniqueAps = remember(logs) { SnortyLogic.countUniqueBssids(logs) }
    val matchedSightings = remember(logs) { logs.count { it.matchedRuleName != null } }

    val focusedNetwork = remember(focusedBssid, networks) {
        if (focusedBssid == null) null
        else networks.find { it.bssid.equals(focusedBssid, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Export / Clear Actions
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Wardrive Map & Audit Log", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Plot scanned APs on Google Maps, save credentials offline, and capture rolling GPS sweeps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = state.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeaderChipButton(
                        icon = Icons.Rounded.Description,
                        label = "Export .snorty",
                        enabled = true,
                        onClick = onExportBundle
                    )
                    HeaderChipButton(
                        icon = Icons.Rounded.Download,
                        label = "Export CSV",
                        enabled = logs.isNotEmpty(),
                        onClick = onExportCsv
                    )
                    HeaderChipButton(
                        icon = Icons.Rounded.DeleteSweep,
                        label = "Clear",
                        enabled = logs.isNotEmpty() || totalScans > 0,
                        onClick = onClearLogs
                    )
                }
            }
        }

        // Session Controller Glass Card
        item {
            val spinTransition = rememberInfiniteTransition(label = "wardriveCompass")
            val spinAngle by spinTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "compassAngle"
            )

            LiquidGlassPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (isWardriving) state.accent.soft else state.glassSubtleFillColor)
                                .border(1.dp, if (isWardriving) state.accent.border else state.glassBorderColor, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CompassCalibration,
                                contentDescription = null,
                                tint = if (isWardriving) state.accent.text else state.textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (isWardriving && !prefs.reducedMotion) spinAngle else 0f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Wardrive Logging", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                                if (isWardriving) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "· Live (${prefs.wardriveIntervalMs / 1000L}s)",
                                        style = MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                        color = state.accent.text
                                    )
                                }
                            }
                            Text(
                                text = if (isWardriving) "Active sweep — runs across all tabs" else "Tap Start to log continuous GPS sweeps",
                                style = MaterialTheme.typography.bodySmall,
                                color = state.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onToggleWardrive,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isWardriving) SemanticRose else state.accent.solid,
                            contentColor = if (isWardriving) Color.White else state.accent.onSolid
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                        modifier = Modifier.bounceClick()
                    ) {
                        Icon(
                            imageVector = if (isWardriving) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isWardriving) "Stop" else "Start",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = state.dividerColor)
                Spacer(modifier = Modifier.height(12.dp))

                // 4-Column Metric Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WardriveMetricCell("Total Scans", "$totalScans", state.textPrimary, Modifier.weight(1f))
                    WardriveMetricCell("Mapped APs", "${maxOf(uniqueAps, networks.size)}", state.accent.text, Modifier.weight(1f))
                    WardriveMetricCell("Buffer", "${logs.size}/${SnortyLogic.MAX_WARDRIVE_LOG_BUFFER}", state.textPrimary, Modifier.weight(1f))
                    WardriveMetricCell("Smells", "$matchedSightings", state.textPrimary, Modifier.weight(1f))
                }
            }
        }

        // Interactive Google Map Panel
        item {
            WardriveGoogleMapPanel(
                networks = networks,
                rules = rules,
                focusedBssid = focusedBssid,
                mapTypeOption = activeMapType,
                showTelemetry = prefs.showMapTelemetry,
                hasLocationPermission = hasLocationPermission,
                fitTrigger = fitTrigger,
                onSelectMapType = { activeMapType = it },
                onTriggerFitAll = { fitTrigger += 1 },
                onSelectBssid = onSelectBssid,
                onConnectOrStage = onConnectOrStage
            )
        }

        // Interactive Selected Pin Quick Card (clickable Connect / Stage Offline & Save / Edit)
        if (focusedNetwork != null) {
            item {
                val isStaged = focusedNetwork.connectionStatus == ConnectionStatus.STAGED_OFFLINE
                val isConnected = focusedNetwork.connectionStatus == ConnectionStatus.CONNECTED
                val matched = SnortyLogic.matchNetworkToRule(focusedNetwork, rules)
                LiquidGlassPanel(
                    borderColor = state.accent.border,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = focusedNetwork.ssid.ifBlank { "<Hidden SSID>" },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (matched != null) state.accent.text else state.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${focusedNetwork.bssid} · ${SnortyLogic.getFrequencyBand(focusedNetwork.frequency)} CH ${SnortyLogic.frequencyToChannel(focusedNetwork.frequency)} · ${focusedNetwork.level} dBm",
                                style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                                color = state.textSecondary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val statusText = when {
                                isConnected -> "Connected"
                                isStaged -> "Pre-staged (Auto-connects in range)"
                                focusedNetwork.inRange -> "In RF Range · ${SnortyLogic.parseSecurityProtocol(focusedNetwork.capabilities)}"
                                else -> "Out of Range · ${SnortyLogic.parseSecurityProtocol(focusedNetwork.capabilities)}"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isConnected -> if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight
                                    isStaged -> SemanticViolet
                                    !focusedNetwork.inRange -> SemanticAmber
                                    else -> state.accent.text
                                }
                            )
                            if (focusedNetwork.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(focusedNetwork.notes, style = MaterialTheme.typography.bodySmall, color = state.textSecondary, maxLines = 2)
                            }
                        }

                        IconButton(onClick = { onSelectBssid(null) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close pin", tint = state.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    DualMacCopyChips(bssid = focusedNetwork.bssid)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val btnLabel = when {
                            isConnected -> "Connected"
                            focusedNetwork.inRange -> "Connect"
                            isStaged -> "Staged"
                            else -> "Stage Offline"
                        }
                        Button(
                            onClick = { onConnectOrStage(focusedNetwork) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!focusedNetwork.inRange) SemanticViolet else state.accent.solid,
                                contentColor = if (!focusedNetwork.inRange) Color.White else state.accent.onSolid
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(btnLabel, style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
                        }

                        Surface(
                            onClick = { onOpenSaveModal(focusedNetwork) },
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier.bounceClick()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (focusedNetwork.isSavedProfile) "Edit" else "Save",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 12.sp,
                                    color = state.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Audit Log List
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Audit Log", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                    Text(
                        text = "${logs.size} ${if (logs.size == 1) "entry" else "entries"}",
                        style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                        color = state.textSecondary
                    )
                }
                HorizontalDivider(color = state.dividerColor)

                if (logs.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Audit log is empty", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Press Start to stream timestamped GPS sightings and tap any entry to pan the Google Map to its pin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textSecondary
                        )
                    }
                } else {
                    logs.forEachIndexed { idx, log ->
                        val isFocused = focusedBssid != null && focusedBssid.equals(log.bssid, ignoreCase = true)
                        val matchedNet = networks.find { it.bssid.equals(log.bssid, ignoreCase = true) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isFocused) state.accent.soft else Color.Transparent)
                                .clickable { onSelectBssid(log.bssid) }
                                .padding(horizontal = 14.dp, vertical = state.rowVerticalPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (log.matchedRuleName != null) state.accent.soft else state.glassSubtleFillColor)
                                    .border(1.dp, if (log.matchedRuleName != null) state.accent.border else state.glassBorderColor, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    tint = if (log.matchedRuleName != null) state.accent.text else state.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = log.ssid.ifBlank { "<Hidden SSID>" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (log.matchedRuleName != null) state.accent.text else state.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (log.matchedRuleName != null) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "· ${log.matchedRuleName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = state.accent.text,
                                            maxLines = 1
                                        )
                                    }
                                }
                                val sub = buildString {
                                    if (prefs.showBssidInList) {
                                        append(log.bssid)
                                        append(" · ")
                                    }
                                    append(SnortyLogic.getFrequencyBand(log.frequency))
                                    append(" · ")
                                    append(log.timestamp)
                                }
                                Text(sub, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = state.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            if (matchedNet != null) {
                                IconButton(
                                    onClick = { onOpenSaveModal(matchedNet) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = "Save credentials", tint = state.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }

                            Text(
                                text = "${log.level} dBm",
                                style = MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                color = state.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            SignalBars(levelDbm = log.level, highlightAccent = log.matchedRuleName != null)
                        }
                        if (idx < logs.lastIndex) {
                            HorizontalDivider(color = state.dividerColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WardriveGoogleMapPanel(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    focusedBssid: String?,
    mapTypeOption: MapTypeOption,
    showTelemetry: Boolean,
    hasLocationPermission: Boolean,
    fitTrigger: Int,
    onSelectMapType: (MapTypeOption) -> Unit,
    onTriggerFitAll: () -> Unit,
    onSelectBssid: (String?) -> Unit,
    onConnectOrStage: (WifiNetwork) -> Unit
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val scope = rememberCoroutineScope()

    val defaultTarget = remember(networks) {
        val first = networks.firstOrNull { it.lat != 0.0 && it.lng != 0.0 }
        if (first != null) LatLng(first.lat, first.lng)
        else LatLng(SnortyLogic.DEFAULT_LAT, SnortyLogic.DEFAULT_LNG)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultTarget, 15f)
    }

    // Animate camera to focused pin when tapped in Audit Log or Scanner
    LaunchedEffect(focusedBssid, networks) {
        if (focusedBssid == null) return@LaunchedEffect
        val target = networks.find { it.bssid.equals(focusedBssid, ignoreCase = true) } ?: return@LaunchedEffect
        val pos = LatLng(target.lat, target.lng)
        val nextZoom = maxOf(cameraPositionState.position.zoom, 16f)
        try {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(pos, nextZoom), 450)
        } catch (_: Throwable) {
        }
    }

    // Fit All Bounds
    LaunchedEffect(fitTrigger) {
        if (fitTrigger == 0 || networks.isEmpty()) return@LaunchedEffect
        val valid = networks.filter { it.lat.isFinite() && it.lng.isFinite() }
        if (valid.isEmpty()) return@LaunchedEffect
        try {
            val builder = LatLngBounds.Builder()
            valid.forEach { builder.include(LatLng(it.lat, it.lng)) }
            cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(builder.build(), 80), 500)
        } catch (_: Throwable) {
        }
    }

    val mapStats = remember(networks) {
        val inRange = networks.count { it.inRange }
        val outOfRange = networks.size - inRange
        val saved = networks.count { it.isSavedProfile }
        Triple(inRange, outOfRange, saved)
    }

    val googleMapType = when (mapTypeOption) {
        MapTypeOption.ROADMAP -> MapType.NORMAL
        MapTypeOption.HYBRID -> MapType.HYBRID
        MapTypeOption.SATELLITE -> MapType.SATELLITE
        MapTypeOption.TERRAIN -> MapType.TERRAIN
    }

    val transparentIcon = remember {
        try {
            MapsInitializer.initialize(context.applicationContext)
            val bmp = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            BitmapDescriptorFactory.fromBitmap(bmp)
        } catch (_: Throwable) {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
    ) {
        // Map Header Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Geolocated AP Map", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                Spacer(modifier = Modifier.width(5.dp))
                Text("· ${networks.size} pins", style = MonoTelemetryStyle.copy(fontSize = 11.sp), color = state.textSecondary)
            }

            Surface(
                onClick = {
                    scope.launch { onTriggerFitAll() }
                },
                shape = RoundedCornerShape(10.dp),
                color = state.glassSubtleFillColor,
                border = BorderStroke(1.dp, state.glassBorderColor),
                modifier = Modifier.bounceClick()
            ) {
                Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Fit All", style = MaterialTheme.typography.labelMedium, color = state.textPrimary)
                }
            }
        }

        // Map style segmented selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(state.glassSubtleFillColor)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf(
                MapTypeOption.ROADMAP to "Map",
                MapTypeOption.HYBRID to "Hybrid",
                MapTypeOption.SATELLITE to "Satellite",
                MapTypeOption.TERRAIN to "Terrain"
            ).forEach { (type, label) ->
                val active = mapTypeOption == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) {
                                if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                            } else Color.Transparent
                        )
                        .clickable { onSelectMapType(type) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        color = if (active) state.textPrimary else state.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // 300.dp Google Map Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    mapType = googleMapType,
                    isMyLocationEnabled = hasLocationPermission
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    mapToolbarEnabled = false,
                    myLocationButtonEnabled = hasLocationPermission
                ),
                onMapClick = { onSelectBssid(null) }
            ) {
                networks.forEach { net ->
                    val isMatched = SnortyLogic.matchNetworkToRule(net, rules) != null
                    val isSelected = focusedBssid != null && focusedBssid.equals(net.bssid, ignoreCase = true)
                    val isSaved = net.isSavedProfile
                    val isStaged = net.connectionStatus == ConnectionStatus.STAGED_OFFLINE
                    val isConnected = net.connectionStatus == ConnectionStatus.CONNECTED

                    val pinBg = when {
                        isConnected -> Color(0xFF10B981)
                        !net.inRange -> SemanticViolet
                        isSaved -> SemanticSky
                        isMatched -> state.accent.solid
                        else -> Color(0xFF0F172A)
                    }

                    val markerState = rememberUpdatedMarkerState(position = LatLng(net.lat, net.lng))

                    MarkerComposable(
                        net.bssid,
                        isSelected,
                        isConnected,
                        isStaged,
                        isSaved,
                        isMatched,
                        net.inRange,
                        state = markerState,
                        anchor = Offset(0.5f, 0.5f),
                        zIndex = when {
                            isSelected -> 40f
                            isSaved -> 20f
                            else -> 10f
                        },
                        onClick = {
                            onSelectBssid(net.bssid)
                            true
                        }
                    ) {
                        Box(modifier = Modifier.size(if (isSelected) 36.dp else 28.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(pinBg)
                                    .border(
                                        width = 2.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        !net.inRange -> Icons.Rounded.WifiOff
                                        isSaved -> Icons.Rounded.BookmarkAdded
                                        else -> Icons.Rounded.Wifi
                                    },
                                    contentDescription = net.ssid,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isSelected) 16.dp else 13.dp)
                                )
                            }
                            if (isStaged) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(SemanticAmber)
                                        .border(1.dp, Color.White, CircleShape)
                                )
                            }
                        }
                    }

                    // Rich Compose MarkerInfoWindowContent for focused pin
                    if (isSelected && transparentIcon != null) {
                        val infoState = rememberUpdatedMarkerState(position = LatLng(net.lat, net.lng))
                        LaunchedEffect(net.bssid, isSelected) {
                            infoState.showInfoWindow()
                        }
                        MarkerInfoWindowContent(
                            state = infoState,
                            icon = transparentIcon,
                            anchor = Offset(0.5f, 0.5f),
                            infoWindowAnchor = Offset(0.5f, 0f),
                            onInfoWindowClick = { onConnectOrStage(net) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(220.dp)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = net.ssid.ifBlank { "<Hidden SSID>" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${net.level} dBm",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155)
                                    )
                                }
                                Text(
                                    text = "${net.bssid} · ${SnortyLogic.getFrequencyBand(net.frequency)} CH ${SnortyLogic.frequencyToChannel(net.frequency)}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF475569)
                                )
                                Text(
                                    text = when {
                                        isConnected -> "Connected"
                                        isStaged -> "Pre-staged (Auto-connect)"
                                        net.inRange -> "In RF Range"
                                        else -> "Out of Range"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isStaged) Color(0xFF6D28D9) else Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            }

            if (BuildConfig.MAPS_API_KEY == "UNCONFIGURED") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = state.glassStrongFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Add MAPS_API_KEY in local.properties for live Google map tiles",
                        style = MaterialTheme.typography.labelSmall,
                        color = state.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Optional Floating Glass Map Telemetry HUD
            if (showTelemetry) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .liquidGlass(shape = RoundedCornerShape(12.dp), strong = true)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mapStats.first} in range", style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.textPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SemanticViolet))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mapStats.second} out", style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.textPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = SemanticSky, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mapStats.third} saved", style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WardriveMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = state.textSecondary, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTelemetryStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun HeaderChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val state = LocalSnortyThemeState.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = state.glassSubtleFillColor.copy(alpha = if (enabled) 1f else 0.45f),
        border = BorderStroke(1.dp, state.glassBorderColor),
        modifier = if (enabled) Modifier.bounceClick() else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) state.textPrimary else state.textSecondary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) state.textPrimary else state.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

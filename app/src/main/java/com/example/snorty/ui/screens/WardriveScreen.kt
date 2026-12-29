package com.example.snorty.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

private val CartoDarkTileSource: OnlineTileSourceBase = XYTileSource(
    "CartoDarkMatter",
    0,
    19,
    256,
    ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_all/",
        "https://b.basemaps.cartocdn.com/dark_all/",
        "https://c.basemaps.cartocdn.com/dark_all/"
    ),
    "© OpenStreetMap contributors © CARTO"
)

private val EsriSatelliteTileSource: OnlineTileSourceBase = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    0,
    19,
    256,
    "",
    arrayOf(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"
    ),
    "© Esri, Maxar, Earthstar Geographics"
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private fun buildDarkInvertFilter(): ColorMatrixColorFilter {
    val invert = ColorMatrix(
        floatArrayOf(
            -0.90f, 0f, 0f, 0f, 235f,
            0f, -0.90f, 0f, 0f, 240f,
            0f, 0f, -0.85f, 0f, 245f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorMatrixColorFilter(invert)
}

private fun createApMarkerDrawable(
    context: android.content.Context,
    fillColor: Color,
    isSelected: Boolean,
    hasStagedBadge: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = ((if (isSelected) 34f else 26f) * density).toInt()
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx / 2f - 2f * density

    // Soft outer ring for selected pin
    if (isSelected) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor.copy(alpha = 0.30f).toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx / 2f, haloPaint)
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, fillPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.5f else 1.8f) * density
    }
    canvas.drawCircle(cx, cy, radius, borderPaint)

    // Simple center signal dot inside marker
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 3.2f * density, dotPaint)

    if (hasStagedBadge) {
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SemanticAmber.toArgb()
            style = Paint.Style.FILL
        }
        val bx = sizePx - 5f * density
        val by = 5f * density
        canvas.drawCircle(bx, by, 4f * density, badgePaint)
        canvas.drawCircle(bx, by, 4f * density, borderPaint.apply { strokeWidth = 1f * density })
    }

    return BitmapDrawable(context.resources, bmp)
}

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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Export / Clear Actions
        item(key = "wd_header") {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Wardrive Map & Audit Log", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Live satellite & street maps (no API key needed) with deduplicated GPS logging.",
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
        item(key = "wd_controller") {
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
                                text = if (isWardriving) "Active sweep — deduplicating by BSSID" else "Tap Start to log unique GPS sightings",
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

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WardriveMetricCell("Sweeps", "$totalScans", state.textPrimary, Modifier.weight(1f))
                    WardriveMetricCell("Unique APs", "${maxOf(uniqueAps, networks.size)}", state.accent.text, Modifier.weight(1f))
                    WardriveMetricCell("Log Size", "${logs.size}/${SnortyLogic.MAX_WARDRIVE_LOG_BUFFER}", state.textPrimary, Modifier.weight(1f))
                    WardriveMetricCell("Smells", "$matchedSightings", state.textPrimary, Modifier.weight(1f))
                }
            }
        }

        // Interactive Free OpenStreetMap Panel (zero API keys)
        item(key = "wd_map") {
            WardriveOsmMapPanel(
                networks = networks,
                rules = rules,
                focusedBssid = focusedBssid,
                mapTypeOption = activeMapType,
                showTelemetry = prefs.showMapTelemetry,
                hasLocationPermission = hasLocationPermission,
                fitTrigger = fitTrigger,
                onSelectMapType = { activeMapType = it },
                onTriggerFitAll = { fitTrigger += 1 },
                onSelectBssid = onSelectBssid
            )
        }

        // Interactive Selected Pin Quick Card
        if (focusedNetwork != null) {
            item(key = "wd_selected_${focusedNetwork.bssid}") {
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

        // Audit Log Header
        item(key = "wd_log_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Unique Sightings Log", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                Text(
                    text = "${logs.size} unique ${if (logs.size == 1) "AP" else "APs"}",
                    style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                    color = state.textSecondary
                )
            }
        }

        // Empty State or Virtualized Per-AP Rows (no duplicate stacking, no giant Haze blur)
        if (logs.isEmpty()) {
            item(key = "wd_log_empty") {
                Surface(
                    shape = RoundedCornerShape(state.cardRadius),
                    color = state.glassFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                            "Press Start to capture unique APs with GPS coordinates. Repeated scans update the same row and bump its seen count.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = logs,
                key = { _, log -> log.bssid }
            ) { _, log ->
                val isFocused = focusedBssid != null && focusedBssid.equals(log.bssid, ignoreCase = true)
                val matchedNet = networks.find { it.bssid.equals(log.bssid, ignoreCase = true) }

                Surface(
                    shape = RoundedCornerShape(state.controlRadius.coerceAtLeast(12.dp)),
                    color = if (isFocused) state.accent.soft else state.glassFillColor,
                    border = BorderStroke(1.dp, if (isFocused) state.accent.border else state.glassBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectBssid(log.bssid) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                if (log.seenCount > 1) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "×${log.seenCount}",
                                        style = MonoTelemetryStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = state.accent.text,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(state.accent.soft)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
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
                                if (log.peakLevel > log.level) {
                                    append(" · peak ${log.peakLevel} dBm")
                                }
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
                }
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun WardriveOsmMapPanel(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    focusedBssid: String?,
    mapTypeOption: MapTypeOption,
    showTelemetry: Boolean,
    hasLocationPermission: Boolean,
    fitTrigger: Int,
    onSelectMapType: (MapTypeOption) -> Unit,
    onTriggerFitAll: () -> Unit,
    onSelectBssid: (String?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = LocalSnortyThemeState.current

    // Configure osmdroid once using app-local cache (no storage permission or API key needed)
    remember(context) {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = "${context.packageName}/3.2 (Snorty)"
        val base = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidBasePath = base
        cfg.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
        true
    }

    val defaultPoint = remember(networks) {
        val first = networks.firstOrNull { it.lat.isFinite() && it.lng.isFinite() && (it.lat != 0.0 || it.lng != 0.0) }
        if (first != null) GeoPoint(first.lat, first.lng)
        else GeoPoint(SnortyLogic.DEFAULT_LAT, SnortyLogic.DEFAULT_LNG)
    }

    val mapStats = remember(networks) {
        val inRange = networks.count { it.inRange }
        val outOfRange = networks.size - inRange
        val saved = networks.count { it.isSavedProfile }
        Triple(inRange, outOfRange, saved)
    }

    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(16.0)
            controller.setCenter(defaultPoint)
            isTilesScaledToDpi = true
            clipChildren = true
            clipToPadding = true
            clipToOutline = true
            outlineProvider = ViewOutlineProvider.BOUNDS
            // Prevent LazyColumn from stealing pan/zoom gestures inside the map
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    val locationOverlay = remember(mapView) {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    if (hasLocationPermission) {
                        try {
                            locationOverlay.enableMyLocation()
                        } catch (_: SecurityException) {
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    locationOverlay.disableMyLocation()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            locationOverlay.disableMyLocation()
            mapView.onDetach()
        }
    }

    // Apply tile source & dark mode color matrix cleanly
    LaunchedEffect(mapTypeOption, state.isDark) {
        val source = when (mapTypeOption) {
            MapTypeOption.ROADMAP -> TileSourceFactory.MAPNIK
            MapTypeOption.HYBRID -> CartoDarkTileSource
            MapTypeOption.SATELLITE -> EsriSatelliteTileSource
            MapTypeOption.TERRAIN -> TileSourceFactory.OpenTopo
        }
        mapView.setTileSource(source)
        mapView.overlayManager.tilesOverlay.setColorFilter(
            if (state.isDark && mapTypeOption == MapTypeOption.ROADMAP) buildDarkInvertFilter() else null
        )
        mapView.invalidate()
    }

    // Pan smoothly to focused AP
    LaunchedEffect(focusedBssid, networks) {
        if (focusedBssid == null) return@LaunchedEffect
        val target = networks.find { it.bssid.equals(focusedBssid, ignoreCase = true) } ?: return@LaunchedEffect
        if (!target.lat.isFinite() || !target.lng.isFinite()) return@LaunchedEffect
        mapView.controller.animateTo(GeoPoint(target.lat, target.lng), maxOf(mapView.zoomLevelDouble, 16.5), 400L)
    }

    // Fit all mapped APs
    LaunchedEffect(fitTrigger) {
        if (fitTrigger == 0) return@LaunchedEffect
        val valid = networks.filter { it.lat.isFinite() && it.lng.isFinite() && (it.lat != 0.0 || it.lng != 0.0) }
        if (valid.isEmpty()) return@LaunchedEffect
        if (valid.size == 1) {
            mapView.controller.animateTo(GeoPoint(valid[0].lat, valid[0].lng), 16.0, 400L)
        } else {
            try {
                val box = BoundingBox.fromGeoPoints(valid.map { GeoPoint(it.lat, it.lng) })
                mapView.zoomToBoundingBox(box, true, 90)
            } catch (_: Throwable) {
            }
        }
    }

    // Keep markers synced cleanly
    LaunchedEffect(networks, rules, focusedBssid, state.accent.solid, hasLocationPermission) {
        mapView.overlays.clear()
        if (hasLocationPermission) {
            try {
                if (!locationOverlay.isMyLocationEnabled) locationOverlay.enableMyLocation()
                mapView.overlays.add(locationOverlay)
            } catch (_: SecurityException) {
            }
        }
        networks.forEach { net ->
            if (!net.lat.isFinite() || !net.lng.isFinite()) return@forEach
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

            val marker = Marker(mapView).apply {
                position = GeoPoint(net.lat, net.lng)
                title = net.ssid.ifBlank { "<Hidden SSID>" }
                snippet = "${net.bssid} · ${net.level} dBm"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = createApMarkerDrawable(context, pinBg, isSelected, isStaged)
                setOnMarkerClickListener { _, _ ->
                    onSelectBssid(net.bssid)
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    val attributionText = when (mapTypeOption) {
        MapTypeOption.ROADMAP -> "© OpenStreetMap"
        MapTypeOption.HYBRID -> "© OpenStreetMap © CARTO"
        MapTypeOption.SATELLITE -> "© Esri, Maxar, Earthstar"
        MapTypeOption.TERRAIN -> "© OpenStreetMap © OpenTopoMap"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
    ) {
        // Map Header Toolbar & Terrain Selector (kept above map z-layer)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
        ) {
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
                    Text(
                        text = if (mapTypeOption == MapTypeOption.SATELLITE) "Satellite Map" else "Wardrive Map",
                        style = MaterialTheme.typography.titleSmall,
                        color = state.textPrimary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("· ${networks.size} pins", style = MonoTelemetryStyle.copy(fontSize = 11.sp), color = state.textSecondary)
                }

                Surface(
                    onClick = onTriggerFitAll,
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

            // Free map terrain selector (Street / Dark / Satellite / Topo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(state.glassSubtleFillColor)
                    .border(BorderStroke(1.dp, state.glassBorderColor), RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    MapTypeOption.ROADMAP to "Street",
                    MapTypeOption.HYBRID to "Dark",
                    MapTypeOption.SATELLITE to "Satellite",
                    MapTypeOption.TERRAIN to "Topo"
                ).forEach { (type, label) ->
                    val active = mapTypeOption == type
                    Surface(
                        onClick = { onSelectMapType(type) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) state.accent.soft else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, state.accent.border) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                fontSize = 11.sp,
                                color = if (active) state.accent.text else state.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = state.dividerColor)
        }

        // 320.dp Live Map Canvas (doubly clipped at Compose + Android ViewGroup bounds)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .zIndex(0f)
                .graphicsLayer { clip = true }
                .clipToBounds()
        ) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        clipChildren = true
                        clipToPadding = true
                        clipToOutline = true
                        outlineProvider = ViewOutlineProvider.BOUNDS
                        (mapView.parent as? android.view.ViewGroup)?.removeView(mapView)
                        addView(
                            mapView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            )

            // Subtle attribution badge (required by tile providers)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = state.glassStrongFillColor,
                border = BorderStroke(1.dp, state.glassBorderColor),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = attributionText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = state.textSecondary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            // Optional Map Telemetry HUD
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
    val bgColor = if (enabled) {
        state.glassSubtleFillColor
    } else {
        state.glassSubtleFillColor.copy(alpha = state.glassSubtleFillColor.alpha * 0.45f)
    }
    val fgColor = if (enabled) state.textPrimary else state.textSecondary.copy(alpha = 0.55f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, state.glassBorderColor.copy(alpha = if (enabled) state.glassBorderColor.alpha else state.glassBorderColor.alpha * 0.5f)),
        modifier = if (enabled) Modifier.bounceClick() else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

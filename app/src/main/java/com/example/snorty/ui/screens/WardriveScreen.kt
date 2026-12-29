package com.example.snorty.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SatelliteAlt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.WardriveLog
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.components.DualMacCopyChips
import com.example.snorty.ui.components.SignalBars
import com.example.snorty.ui.components.WifiQrDialog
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
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

private data class MapPinPlacement(
    val network: WifiNetwork,
    val point: GeoPoint,
    val fieldRadiusMeters: Double
)

/**
 * Realistic phone-scale RF placement around each scan cluster (display ONLY; DB/CSV untouched).
 * - Distance from user follows mixed indoor/outdoor path-loss (n=2.8) clamped to 3m..40m.
 * - Bearing is deterministically seeded by BSSID and gently nudged apart when two APs share a
 *   similar distance so SSID pills remain clickable without jumping between scans.
 */
private fun computeMapPlacements(networks: List<WifiNetwork>): List<MapPinPlacement> {
    val valid = networks
        .filter { it.lat.isFinite() && it.lng.isFinite() && (it.lat != 0.0 || it.lng != 0.0) }
        .sortedBy { it.bssid }

    // Distance-based clustering (~28m) groups APs seen during the same stationary scan
    val clusters = mutableListOf<MutableList<WifiNetwork>>()
    val centers = mutableListOf<Pair<Double, Double>>()
    for (net in valid) {
        val matchIdx = centers.indexOfFirst { (cLat, cLng) ->
            kotlin.math.abs(net.lat - cLat) < 0.00025 && kotlin.math.abs(net.lng - cLng) < 0.00032
        }
        if (matchIdx >= 0) {
            clusters[matchIdx].add(net)
        } else {
            clusters.add(mutableListOf(net))
            centers.add(net.lat to net.lng)
        }
    }

    val placements = ArrayList<MapPinPlacement>(valid.size)
    clusters.forEachIndexed { cIdx, group ->
        val (centerLat, centerLng) = centers[cIdx]
        val latRad = centerLat * PI / 180.0
        val lngScale = cos(latRad).coerceAtLeast(0.2)

        // Track placed offsets (meters east/north) to nudge colliding pills cleanly apart
        val placedXY = mutableListOf<Pair<Double, Double>>()
        val ordered = group.sortedBy { SnortyLogic.estimatePhoneRangeMeters(it.level, it.frequency) }

        ordered.forEach { net ->
            val rangeM = SnortyLogic.estimatePhoneRangeMeters(net.level, net.frequency)
            val fieldM = SnortyLogic.estimateApCoverageRadiusMeters(net.level, net.frequency)

            if (group.size == 1 && !net.inRange) {
                placements.add(MapPinPlacement(net, GeoPoint(net.lat, net.lng), fieldM))
                return@forEach
            }

            // Deterministic pseudo-random bearing seeded from BSSID (stable across scans)
            val hash = net.bssid.hashCode() and 0x7fffffff
            var angleRad = ((hash % 360) * PI) / 180.0
            var xM = rangeM * cos(angleRad)
            var yM = rangeM * sin(angleRad)

            // Gently rotate/nudge away if closer than 12m horizontally or 9m vertically to another pill
            var attempt = 0
            while (attempt < 18 && placedXY.any { (px, py) ->
                    kotlin.math.abs(xM - px) < 16.0 && kotlin.math.abs(yM - py) < 8.5
                }
            ) {
                attempt++
                angleRad += (37.0 * PI) / 180.0
                val rAdjusted = (rangeM + if (attempt > 9) 4.0 else 0.0)
                    .coerceIn(4.0, SnortyLogic.PHONE_MAX_SCAN_RANGE_METERS)
                xM = rAdjusted * cos(angleRad)
                yM = rAdjusted * sin(angleRad)
            }

            placedXY.add(xM to yM)
            val dLat = yM / 111_320.0
            val dLng = xM / (111_320.0 * lngScale)
            placements.add(MapPinPlacement(net, GeoPoint(centerLat + dLat, centerLng + dLng), fieldM))
        }
    }
    return placements
}

private fun truncateSsid(raw: String, maxChars: Int = 12): String {
    val clean = raw.ifBlank { "<Hidden>" }.trim()
    return if (clean.length > maxChars) clean.take(maxChars - 1) + "…" else clean
}

private fun createUserDotBitmap(context: android.content.Context): Bitmap {
    val d = context.resources.displayMetrics.density
    val sizePx = (22f * d).toInt().coerceAtLeast(24)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c = sizePx / 2f
    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(75, 56, 189, 248)
        style = Paint.Style.FILL
    }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(14, 165, 233)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, 10f * d, halo)
    canvas.drawCircle(c, c, 6.2f * d, ring)
    canvas.drawCircle(c, c, 4.4f * d, dot)
    return bmp
}

/**
 * Draws a crisp dark-pill map marker with a colored Wi-Fi icon badge + readable SSID label.
 */
private fun createWifiSsidMarkerDrawable(
    context: android.content.Context,
    ssidLabel: String,
    accentColor: Color,
    isSmellMatch: Boolean,
    isSelected: Boolean
): BitmapDrawable {
    val d = context.resources.displayMetrics.density
    val textSizePx = (if (isSelected) 10.5f else 9.5f) * d
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = textSizePx
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val label = truncateSsid(ssidLabel)
    val textWidth = textPaint.measureText(label)
    val badgeDia = 18f * d
    val padLeft = 3.5f * d
    val gap = 4.5f * d
    val padRight = if (isSmellMatch) 11f * d else 8f * d
    val pillHeight = 24f * d
    val pointerH = 4f * d
    val strokeW = (if (isSelected || isSmellMatch) 2.0f else 1.3f) * d
    val shadowPad = 3f * d

    val pillW = padLeft + badgeDia + gap + textWidth + padRight
    val bmpW = (pillW + shadowPad * 2f).toInt().coerceAtLeast(32)
    val bmpH = (pillHeight + pointerH + shadowPad * 2f).toInt().coerceAtLeast(32)

    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val left = shadowPad
    val top = shadowPad
    val rect = RectF(left, top, left + pillW, top + pillHeight)
    val radius = pillHeight / 2f

    // Soft outer halo for selected or smell-matched Wi-Fi pins
    if (isSelected || isSmellMatch) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.copy(alpha = if (isSelected) 0.42f else 0.28f).toArgb()
            style = Paint.Style.FILL
        }
        val haloRect = RectF(rect.left - 2.5f * d, rect.top - 2.5f * d, rect.right + 2.5f * d, rect.bottom + 2.5f * d)
        canvas.drawRoundRect(haloRect, radius + 2.5f * d, radius + 2.5f * d, haloPaint)
    }

    // Pill background
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(232, 11, 18, 28)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(rect, radius, radius, bgPaint)

    // Pointer triangle at bottom center
    val cx = rect.centerX()
    val tri = android.graphics.Path().apply {
        moveTo(cx - 4.5f * d, rect.bottom - 1f * d)
        lineTo(cx, rect.bottom + pointerH)
        lineTo(cx + 4.5f * d, rect.bottom - 1f * d)
        close()
    }
    canvas.drawPath(tri, bgPaint)

    // Pill border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected || isSmellMatch) accentColor.toArgb() else android.graphics.Color.argb(210, 226, 232, 240)
        style = Paint.Style.STROKE
        strokeWidth = strokeW
    }
    canvas.drawRoundRect(rect, radius, radius, borderPaint)

    // Left circular Wi-Fi icon badge
    val badgeCx = rect.left + padLeft + badgeDia / 2f
    val badgeCy = rect.centerY()
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(badgeCx, badgeCy, badgeDia / 2f, badgePaint)

    // Minimal Wi-Fi arcs inside the circle
    val wifiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 1.6f * d
    }
    val dotY = badgeCy + 4.2f * d
    val arc1 = RectF(badgeCx - 3.0f * d, dotY - 3.0f * d, badgeCx + 3.0f * d, dotY + 3.0f * d)
    val arc2 = RectF(badgeCx - 5.6f * d, dotY - 5.6f * d, badgeCx + 5.6f * d, dotY + 5.6f * d)
    canvas.drawArc(arc1, -135f, 90f, false, wifiPaint)
    canvas.drawArc(arc2, -135f, 90f, false, wifiPaint)
    val wifiDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(badgeCx, dotY, 1.3f * d, wifiDotPaint)

    // SSID text
    val fm = textPaint.fontMetrics
    val textY = rect.centerY() - (fm.ascent + fm.descent) / 2f
    canvas.drawText(label, rect.left + padLeft + badgeDia + gap, textY, textPaint)

    // Small amber/green smell indicator dot on the right edge
    if (isSmellMatch) {
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SemanticAmber.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(rect.right - 6f * d, rect.centerY(), 2.8f * d, sparkPaint)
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
    onOpenAgent: (WifiNetwork, KnownSmellRule) -> Unit,
    onQuickConnectSmell: (WifiNetwork, KnownSmellRule) -> Unit,
    onConnectOrStage: (WifiNetwork) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current
    val prefs = state.preferences

    val fitTriggerState = remember { mutableIntStateOf(0) }
    var qrTarget by remember { mutableStateOf<WifiNetwork?>(null) }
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
                Text("Satellite Map & Wardrive", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Tap any Wi-Fi icon on the satellite map to inspect or quick-connect Snorty smells.",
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

        // Satellite-only Live Map Panel (Esri World Imagery, zero API keys)
        item(key = "wd_map") {
            WardriveSatelliteMapPanel(
                networks = networks,
                rules = rules,
                focusedBssid = focusedBssid,
                showTelemetry = prefs.showMapTelemetry,
                hasLocationPermission = hasLocationPermission,
                fitTrigger = fitTriggerState.intValue,
                onTriggerFitAll = { fitTriggerState.intValue += 1 },
                onSelectBssid = onSelectBssid
            )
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

        // Empty State or Virtualized Per-AP Rows (no duplicate stacking)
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

    // Floating Popup Menu when user taps any Wi-Fi icon/SSID on the satellite map or in the log
    if (focusedNetwork != null) {
        val matchedRule = SnortyLogic.matchNetworkToRule(focusedNetwork, rules)
        WifiMapActionDialog(
            network = focusedNetwork,
            matchedRule = matchedRule,
            onDismiss = { onSelectBssid(null) },
            onQuickConnectSmell = { net, rule ->
                onQuickConnectSmell(net, rule)
                onSelectBssid(null)
            },
            onOpenAgent = { net, rule ->
                onSelectBssid(null)
                onOpenAgent(net, rule)
            },
            onConnectOrStage = { net ->
                onConnectOrStage(net)
                onSelectBssid(null)
            },
            onOpenSaveModal = { net ->
                onSelectBssid(null)
                onOpenSaveModal(net)
            },
            onShowQr = { net ->
                onSelectBssid(null)
                qrTarget = net
            }
        )
    }

    qrTarget?.let { net ->
        WifiQrDialog(
            network = net,
            matchedRule = SnortyLogic.matchNetworkToRule(net, rules),
            onEditCredentials = onOpenSaveModal,
            onDismiss = { qrTarget = null }
        )
    }
}

@Composable
private fun WifiMapActionDialog(
    network: WifiNetwork,
    matchedRule: KnownSmellRule?,
    onDismiss: () -> Unit,
    onQuickConnectSmell: (WifiNetwork, KnownSmellRule) -> Unit,
    onOpenAgent: (WifiNetwork, KnownSmellRule) -> Unit,
    onConnectOrStage: (WifiNetwork) -> Unit,
    onOpenSaveModal: (WifiNetwork) -> Unit,
    onShowQr: (WifiNetwork) -> Unit
) {
    val state = LocalSnortyThemeState.current
    val isConnected = network.connectionStatus == ConnectionStatus.CONNECTED
    val isStaged = network.connectionStatus == ConnectionStatus.STAGED_OFFLINE
    val security = SnortyLogic.parseSecurityProtocol(network.capabilities)
    val band = SnortyLogic.getFrequencyBand(network.frequency)
    val channel = SnortyLogic.frequencyToChannel(network.frequency)
    val predictedPass = remember(matchedRule, network.ssid, network.bssid) {
        if (matchedRule != null) SnortyLogic.generateRulePassword(matchedRule, network) else null
    }
    val statusText = when {
        isConnected -> "Connected"
        isStaged -> "Pre-staged (auto-connects in range)"
        network.inRange -> "In Range · $security"
        else -> "Out of Range · $security"
    }
    val statusColor = when {
        isConnected -> if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight
        matchedRule != null -> state.accent.text
        isStaged -> SemanticViolet
        !network.inRange -> SemanticAmber
        else -> state.accent.text
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (state.isDark) Color(0xF5111824) else Color(0xF8FFFFFF),
            border = BorderStroke(1.2.dp, if (matchedRule != null) state.accent.border else state.glassBorderColor),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isConnected -> Color(0x2810B981)
                                        matchedRule != null -> state.accent.soft
                                        network.isSavedProfile -> SemanticSky.copy(alpha = 0.16f)
                                        else -> state.glassSubtleFillColor
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (matchedRule != null) state.accent.border else state.glassBorderColor,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = network.ssid.ifBlank { "<Hidden SSID>" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = state.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val approxMeters = remember(network.level, network.frequency) {
                                    SnortyLogic.estimatePhoneRangeMeters(network.level, network.frequency).toInt()
                                }
                                Text(
                                    text = "$band · CH $channel · ${network.level} dBm · ~${approxMeters}m",
                                    style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                                    color = state.textSecondary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                SignalBars(levelDbm = network.level, highlightAccent = matchedRule != null)
                            }
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Status & Smell Match badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    if (matchedRule != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(state.accent.soft)
                                .border(1.dp, state.accent.border, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Smell: ${matchedRule.ssidModifier}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = state.accent.text
                            )
                        }
                    }
                }

                if (network.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(network.notes, style = MaterialTheme.typography.bodySmall, color = state.textSecondary, maxLines = 2)
                }

                // If matched by a Snorty Smell rule, display the derived key cleanly
                if (matchedRule != null && !predictedPass.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(state.accent.soft)
                            .border(1.dp, state.accent.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Snorty Smell Key", style = MaterialTheme.typography.labelSmall, color = state.textSecondary)
                            Text(
                                text = predictedPass,
                                style = MonoTelemetryStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = state.accent.text
                            )
                        }
                        Text(
                            text = matchedRule.passwordAction.name.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = state.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                DualMacCopyChips(bssid = network.bssid)
                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                if (matchedRule != null && network.inRange && !isConnected) {
                    // 1-tap Quick Connect for Snorty Smell SSIDs
                    Button(
                        onClick = { onQuickConnectSmell(network, matchedRule) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = state.accent.solid,
                            contentColor = state.accent.onSolid
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick()
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Quick Connect (Snorty Smell)", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onOpenAgent(network, matchedRule) },
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Agent", style = MaterialTheme.typography.labelMedium, color = state.textPrimary, maxLines = 1)
                            }
                        }
                        Surface(
                            onClick = { onShowQr(network) },
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("QR Code", style = MaterialTheme.typography.labelMedium, color = state.textPrimary, maxLines = 1)
                            }
                        }
                        Surface(
                            onClick = { onOpenSaveModal(network) },
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (network.isSavedProfile) "Edit" else "Save", style = MaterialTheme.typography.labelMedium, color = state.textPrimary, maxLines = 1)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val btnLabel = when {
                            isConnected -> "Connected"
                            network.inRange -> "Connect"
                            isStaged -> "Unstage"
                            else -> "Stage Offline"
                        }
                        Button(
                            onClick = { onConnectOrStage(network) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!network.inRange) SemanticViolet else state.accent.solid,
                                contentColor = if (!network.inRange) Color.White else state.accent.onSolid
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick()
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(btnLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }

                        Surface(
                            onClick = { onShowQr(network) },
                            shape = RoundedCornerShape(12.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier.bounceClick()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("QR", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                            }
                        }

                        Surface(
                            onClick = { onOpenSaveModal(network) },
                            shape = RoundedCornerShape(12.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier.bounceClick()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (network.isSavedProfile) "Edit" else "Save",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = state.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun WardriveSatelliteMapPanel(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    focusedBssid: String?,
    showTelemetry: Boolean,
    hasLocationPermission: Boolean,
    fitTrigger: Int,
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

    val placements = remember(networks) { computeMapPlacements(networks) }

    val defaultPoint = remember(placements) {
        placements.firstOrNull()?.point ?: GeoPoint(SnortyLogic.DEFAULT_LAT, SnortyLogic.DEFAULT_LNG)
    }

    val mapStats = remember(networks, rules) {
        val total = networks.size
        val smells = networks.count { SnortyLogic.matchNetworkToRule(it, rules) != null }
        val saved = networks.count { it.isSavedProfile }
        Triple(total, smells, saved)
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(EsriSatelliteTileSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(19.0)
            controller.setCenter(defaultPoint)
            isTilesScaledToDpi = true
            clipChildren = true
            clipToPadding = true
            clipToOutline = true
            outlineProvider = ViewOutlineProvider.BOUNDS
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
        val dot = createUserDotBitmap(context)
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            setPersonIcon(dot)
            setDirectionIcon(dot)
            setPersonAnchor(0.5f, 0.5f)
            setDirectionAnchor(0.5f, 0.5f)
        }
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

    // Pan smoothly to selected SSID pin
    LaunchedEffect(focusedBssid, placements) {
        if (focusedBssid == null) return@LaunchedEffect
        val target = placements.find { it.network.bssid.equals(focusedBssid, ignoreCase = true) } ?: return@LaunchedEffect
        mapView.controller.animateTo(target.point, maxOf(mapView.zoomLevelDouble, 17.0), 350L)
    }

    // Fit all displayed Wi-Fi SSID pins cleanly
    LaunchedEffect(fitTrigger) {
        if (fitTrigger == 0) return@LaunchedEffect
        if (placements.isEmpty()) return@LaunchedEffect
        if (placements.size == 1) {
            mapView.controller.animateTo(placements[0].point, 19.0, 350L)
        } else {
            try {
                val box = BoundingBox.fromGeoPoints(placements.map { it.point })
                mapView.zoomToBoundingBox(box, true, 120)
            } catch (_: Throwable) {
            }
        }
    }

    // Render phone scan horizon + RF signal-field circles + user GPS dot + Wi-Fi icon/SSID pins
    LaunchedEffect(placements, rules, focusedBssid, state.accent.solid, hasLocationPermission) {
        mapView.overlays.clear()

        // 0) Draw subtle 40m phone scan horizon ring around the active scan center
        val horizonCenter = networks
            .firstOrNull { it.inRange && it.lat.isFinite() && it.lng.isFinite() && (it.lat != 0.0 || it.lng != 0.0) }
            ?.let { GeoPoint(it.lat, it.lng) }
        if (horizonCenter != null) {
            val scanHorizon = Polygon(mapView).apply {
                points = Polygon.pointsAsCircle(horizonCenter, SnortyLogic.PHONE_MAX_SCAN_RANGE_METERS)
                fillPaint.color = Color(0x0D38BDF8).toArgb()
                outlinePaint.color = Color(0x5538BDF8).toArgb()
                outlinePaint.strokeWidth = 2.0f
                infoWindow = null
            }
            mapView.overlays.add(scanHorizon)
        }

        // 1) Draw translucent RF coverage field circles underneath pins
        placements.forEach { placement ->
            val net = placement.network
            val isMatched = SnortyLogic.matchNetworkToRule(net, rules) != null
            val isSelected = focusedBssid != null && focusedBssid.equals(net.bssid, ignoreCase = true)
            val isSaved = net.isSavedProfile
            val isConnected = net.connectionStatus == ConnectionStatus.CONNECTED

            val fieldColor = when {
                isConnected -> Color(0xFF10B981)
                isMatched -> state.accent.solid
                !net.inRange -> SemanticViolet
                isSaved -> SemanticSky
                else -> Color(0xFF38BDF8)
            }

            val circle = Polygon(mapView).apply {
                points = Polygon.pointsAsCircle(placement.point, placement.fieldRadiusMeters)
                fillPaint.color = fieldColor.copy(alpha = if (isSelected) 0.24f else if (isMatched) 0.20f else 0.12f).toArgb()
                outlinePaint.color = fieldColor.copy(alpha = if (isSelected) 0.85f else if (isMatched) 0.72f else 0.45f).toArgb()
                outlinePaint.strokeWidth = if (isSelected || isMatched) 3.2f else 2.0f
                infoWindow = null
                setOnClickListener { _, _, _ ->
                    onSelectBssid(net.bssid)
                    true
                }
            }
            mapView.overlays.add(circle)
        }

        // 2) Draw user's compact blue GPS dot
        if (hasLocationPermission) {
            try {
                if (!locationOverlay.isMyLocationEnabled) locationOverlay.enableMyLocation()
                mapView.overlays.add(locationOverlay)
            } catch (_: SecurityException) {
            }
        }

        // 3) Draw crisp Wi-Fi icon + SSID label pills on top so every AP is effortless to tap
        placements.forEach { placement ->
            val net = placement.network
            val isMatched = SnortyLogic.matchNetworkToRule(net, rules) != null
            val isSelected = focusedBssid != null && focusedBssid.equals(net.bssid, ignoreCase = true)
            val isSaved = net.isSavedProfile
            val isConnected = net.connectionStatus == ConnectionStatus.CONNECTED

            val badgeColor = when {
                isConnected -> Color(0xFF10B981)
                isMatched -> state.accent.solid
                !net.inRange -> SemanticViolet
                isSaved -> SemanticSky
                else -> Color(0xFF334155)
            }

            val marker = Marker(mapView).apply {
                position = placement.point
                title = net.ssid.ifBlank { "<Hidden SSID>" }
                setInfoWindow(null) // Use custom Compose popup dialog instead of default bubble
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = createWifiSsidMarkerDrawable(
                    context = context,
                    ssidLabel = net.ssid,
                    accentColor = badgeColor,
                    isSmellMatch = isMatched,
                    isSelected = isSelected
                )
                setOnMarkerClickListener { _, _ ->
                    onSelectBssid(net.bssid)
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
    ) {
        // Minimal Satellite Map Header Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Satellite Map", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                Spacer(modifier = Modifier.width(5.dp))
                Text("· ${placements.size} Wi-Fi", style = MonoTelemetryStyle.copy(fontSize = 11.sp), color = state.textSecondary)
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

        HorizontalDivider(color = state.dividerColor)

        // 360.dp Live Satellite Canvas (doubly clipped at Compose + Android ViewGroup bounds)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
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

            // Attribution badge (required by Esri World Imagery)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = state.glassStrongFillColor,
                border = BorderStroke(1.dp, state.glassBorderColor),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "© Esri, Maxar, Earthstar",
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
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mapStats.first} Wi-Fi", style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.textPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${mapStats.second} smell", style = MonoTelemetryStyle.copy(fontSize = 10.sp), color = state.accent.text)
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

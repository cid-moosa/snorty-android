package com.example.snorty.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.snorty.data.ImportBundleOutcome
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.AuthUserSummary
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.VaultFilter
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.components.ClipboardHelper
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
import com.example.snorty.ui.theme.SemanticViolet

@Composable
fun VaultScreen(
    networks: List<WifiNetwork>,
    rules: List<KnownSmellRule>,
    importOutcome: ImportBundleOutcome?,
    authUser: AuthUserSummary?,
    authLoading: Boolean,
    isSyncingCloud: Boolean,
    lastCloudSyncMessage: String?,
    operatorAlias: String,
    onSetOperatorAlias: (String) -> Unit,
    onSyncCloud: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onImportBundle: () -> Unit,
    onExportBundle: () -> Unit,
    onConnectOrStage: (WifiNetwork) -> Unit,
    onEditCredentials: (WifiNetwork) -> Unit,
    onLocateOnMap: (String) -> Unit,
    onDeleteNetwork: (WifiNetwork) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val showBssid = state.preferences.showBssidInList

    var activeFilter by remember { mutableStateOf(VaultFilter.ALL) }
    var search by remember { mutableStateOf("") }
    var showAliasDialog by remember { mutableStateOf(false) }
    var selectedNetwork by remember { mutableStateOf<WifiNetwork?>(null) }
    var qrTarget by remember { mutableStateOf<WifiNetwork?>(null) }
    val revealedMap = remember { mutableStateMapOf<String, Boolean>() }

    // Vault keeps ONLY saved profiles, networks connected via Snorty, or pre-staged entries
    val vaultNetworks = remember(networks) {
        networks.filter { net ->
            net.isSavedProfile ||
                net.connectionStatus == ConnectionStatus.CONNECTED ||
                net.connectionStatus == ConnectionStatus.STAGED_OFFLINE ||
                !net.savedPassphrase.isNullOrBlank()
        }
    }

    val stats = remember(vaultNetworks) {
        val connected = vaultNetworks.count { it.connectionStatus == ConnectionStatus.CONNECTED }
        val staged = vaultNetworks.count { it.connectionStatus == ConnectionStatus.STAGED_OFFLINE }
        Triple(vaultNetworks.size, connected, staged)
    }

    val filtered = remember(vaultNetworks, activeFilter, search) {
        val q = search.trim().lowercase()
        vaultNetworks.filter { net ->
            val matchesTab = when (activeFilter) {
                VaultFilter.ALL -> true
                VaultFilter.SAVED -> !net.savedPassphrase.isNullOrBlank()
                VaultFilter.OUT_OF_RANGE -> !net.inRange
                VaultFilter.STAGED -> net.connectionStatus == ConnectionStatus.STAGED_OFFLINE
            }
            if (!matchesTab) return@filter false
            if (q.isEmpty()) return@filter true
            net.ssid.lowercase().contains(q) ||
                net.bssid.lowercase().contains(q) ||
                net.vendor.lowercase().contains(q) ||
                net.notes.lowercase().contains(q)
        }.sortedWith(
            compareByDescending<WifiNetwork> { it.connectionStatus == ConnectionStatus.CONNECTED }
                .thenByDescending { it.isSavedProfile }
                .thenByDescending { it.timestamp }
        )
    }

    // Virtualized LazyColumn — avoids placing all stored APs inside one giant Haze RenderNode.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Stats
        item(key = "vault_header") {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Network Vault & Backups", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${stats.first} saved", style = MonoTelemetryStyle.copy(fontSize = 12.sp), color = state.textPrimary)
                    Text("·", color = state.textSecondary)
                    Text("${stats.second} connected", style = MonoTelemetryStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = state.accent.text)
                    Text("·", color = state.textSecondary)
                    Text("${stats.third} pre-staged", style = MonoTelemetryStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = SemanticViolet)
                }
            }
        }

        // Custom .snorty Bundle Exchange Card
        item(key = "vault_bundle") {
            LiquidGlassPanel {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(state.accent.soft)
                            .border(1.dp, state.accent.border, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(".snorty Offline Backup", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Checksum-verified JSON file storing AP coordinates, saved passphrases, and rules. Works fully offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onImportBundle,
                        shape = RoundedCornerShape(12.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import .snorty", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, color = state.textPrimary)
                        }
                    }

                    Button(
                        onClick = onExportBundle,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export .snorty", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
                    }
                }

                if (importOutcome != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val bannerColor = if (importOutcome.ok) SemanticEmeraldLight else SemanticRose
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bannerColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = importOutcome.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (importOutcome.ok) state.accent.text else SemanticRose,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Account & Offline Profile Card (no private keys required)
        item(key = "vault_account") {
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
                                .background(state.glassSubtleFillColor)
                                .border(1.dp, state.glassBorderColor, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Google Cloud Vault Sync", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                            Text(
                                text = when {
                                    authUser != null && !lastCloudSyncMessage.isNullOrBlank() -> lastCloudSyncMessage
                                    authUser != null -> authUser.email ?: authUser.displayName ?: "Signed in — ready to sync"
                                    operatorAlias.isNotBlank() -> "Local profile: $operatorAlias (sign in to sync across devices)"
                                    else -> "Sign in with Google to sync saved Wi-Fi networks & rules across phones."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = state.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { showAliasDialog = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit local alias", tint = state.textPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (authUser != null) {
                        Button(
                            onClick = onSyncCloud,
                            enabled = !isSyncingCloud,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.bounceClick()
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isSyncingCloud) "Syncing..." else "Sync Now", style = MaterialTheme.typography.labelMedium)
                        }
                        Surface(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(10.dp),
                            color = state.glassSubtleFillColor,
                            border = BorderStroke(1.dp, state.glassBorderColor),
                            modifier = Modifier.bounceClick()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Sign Out", style = MaterialTheme.typography.labelMedium, color = state.textPrimary)
                            }
                        }
                    } else {
                        Button(
                            onClick = onSignIn,
                            enabled = !authLoading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.bounceClick()
                        ) {
                            Text(if (authLoading) "Opening..." else "Google Sign-In", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Surface(
                        onClick = { showAliasDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier.bounceClick()
                    ) {
                        Text(
                            text = if (operatorAlias.isBlank()) "Set Local Alias" else "Rename Alias",
                            style = MaterialTheme.typography.labelMedium,
                            color = state.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Filter tabs + search bar
        item(key = "vault_filters") {
            val innerChipRadius = (state.controlRadius - 4.dp).coerceAtLeast(2.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = {
                        Text(
                            "Filter stored SSIDs, BSSIDs, or notes...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = state.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = state.textSecondary, modifier = Modifier.size(16.dp))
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
                    VaultFilter.entries.forEach { tab ->
                        val active = activeFilter == tab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(innerChipRadius))
                                .background(
                                    if (active) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable { activeFilter = tab }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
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

        // Section Label
        item(key = "vault_list_header") {
            Text(
                text = "Saved Networks (${filtered.size}) · Tap any card for menu & QR",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = state.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Empty State or Virtualized Per-Row Cards (no giant single-texture blur!)
        if (filtered.isEmpty()) {
            item(key = "vault_empty") {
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
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No saved networks yet", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Connect to a Snorty Smell Wi-Fi, save credentials from Scanner or Satellite Map, or import a .snorty bundle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, net -> net.bssid }
            ) { _, net ->
                val isRevealed = revealedMap[net.bssid] == true
                val isStaged = net.connectionStatus == ConnectionStatus.STAGED_OFFLINE
                val isConnected = net.connectionStatus == ConnectionStatus.CONNECTED

                Surface(
                    shape = RoundedCornerShape(state.controlRadius.coerceAtLeast(12.dp)),
                    color = state.glassFillColor,
                    border = BorderStroke(1.dp, if (isConnected) state.accent.border else state.glassBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedNetwork = net }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = state.rowVerticalPadding)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        when {
                                            !net.inRange -> SemanticViolet.copy(alpha = 0.14f)
                                            net.isSavedProfile -> state.accent.soft
                                            else -> state.glassSubtleFillColor
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            !net.inRange -> SemanticViolet.copy(alpha = 0.35f)
                                            net.isSavedProfile -> state.accent.border
                                            else -> state.glassBorderColor
                                        },
                                        RoundedCornerShape(11.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (net.inRange) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = if (!net.inRange) SemanticViolet else if (net.isSavedProfile) state.accent.text else state.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = net.ssid.ifBlank { "<Hidden SSID>" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = state.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isConnected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            "Connected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.isDark) SemanticEmeraldDark else SemanticEmeraldLight
                                        )
                                    } else if (isStaged) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("· Pre-staged", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = SemanticViolet)
                                    } else if (!net.inRange) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("· Out of Range", style = MaterialTheme.typography.labelSmall, color = SemanticAmber)
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))
                                val sub = buildString {
                                    if (showBssid) {
                                        append(net.bssid)
                                        append(" · ")
                                    }
                                    append(SnortyLogic.getFrequencyBand(net.frequency))
                                    append(" · ")
                                    append(SnortyLogic.parseSecurityProtocol(net.capabilities))
                                }
                                Text(sub, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = state.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)

                                val savedPass = net.savedPassphrase
                                if (!savedPass.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Key:", style = MaterialTheme.typography.labelSmall, color = state.textSecondary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isRevealed) savedPass else "••••••••••••",
                                            style = MonoTelemetryStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                            color = state.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(state.glassSubtleFillColor)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                        IconButton(
                                            onClick = { revealedMap[net.bssid] = !isRevealed },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Reveal passphrase",
                                                tint = state.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { ClipboardHelper.copyText(context, "Passphrase", savedPass) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = state.textSecondary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }

                                if (net.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(net.notes, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = state.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        DualMacCopyChips(bssid = net.bssid)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Horizontally scrollable Row replaces FlowRow (avoids Compose LazyColumn measurement crash)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val actionLabel = when {
                                isConnected -> "Connected"
                                net.inRange -> "Connect"
                                isStaged -> "Staged Offline"
                                else -> "Pre-Stage"
                            }
                            val ctaColor = when {
                                isConnected -> SemanticEmeraldLight
                                !net.inRange -> if (isStaged) SemanticViolet.copy(alpha = 0.22f) else SemanticViolet
                                else -> state.accent.solid
                            }
                            val ctaTextColor = when {
                                isConnected -> Color.White
                                !net.inRange -> if (isStaged) SemanticViolet else Color.White
                                else -> state.accent.onSolid
                            }

                            Button(
                                onClick = { onConnectOrStage(net) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ctaColor, contentColor = ctaTextColor),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .bounceClick()
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(actionLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }

                            Surface(
                                onClick = { onEditCredentials(net) },
                                shape = RoundedCornerShape(10.dp),
                                color = state.glassSubtleFillColor,
                                border = BorderStroke(1.dp, state.glassBorderColor),
                                modifier = Modifier
                                    .height(34.dp)
                                    .bounceClick()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (net.isSavedProfile) "Credentials" else "Save",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = state.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = { qrTarget = net },
                                shape = RoundedCornerShape(10.dp),
                                color = state.glassSubtleFillColor,
                                border = BorderStroke(1.dp, state.glassBorderColor),
                                modifier = Modifier
                                    .height(34.dp)
                                    .bounceClick()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("QR", style = MaterialTheme.typography.labelMedium, color = state.textPrimary, maxLines = 1)
                                }
                            }

                            Surface(
                                onClick = { onLocateOnMap(net.bssid) },
                                shape = RoundedCornerShape(10.dp),
                                color = state.glassSubtleFillColor,
                                border = BorderStroke(1.dp, state.glassBorderColor),
                                modifier = Modifier
                                    .height(34.dp)
                                    .bounceClick()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Map, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Map", style = MaterialTheme.typography.labelMedium, color = state.textPrimary, maxLines = 1)
                                }
                            }

                            IconButton(
                                onClick = { onDeleteNetwork(net) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = SemanticRose, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    selectedNetwork?.let { net ->
        val matchedRule = SnortyLogic.matchNetworkToRule(net, rules)
        VaultNetworkActionDialog(
            network = net,
            matchedRule = matchedRule,
            onDismiss = { selectedNetwork = null },
            onConnectOrStage = {
                selectedNetwork = null
                onConnectOrStage(net)
            },
            onShowQr = {
                selectedNetwork = null
                qrTarget = net
            },
            onEditCredentials = {
                selectedNetwork = null
                onEditCredentials(net)
            },
            onLocateOnMap = {
                selectedNetwork = null
                onLocateOnMap(net.bssid)
            },
            onDelete = {
                selectedNetwork = null
                onDeleteNetwork(net)
            }
        )
    }

    qrTarget?.let { net ->
        WifiQrDialog(
            network = net,
            matchedRule = SnortyLogic.matchNetworkToRule(net, rules),
            onEditCredentials = onEditCredentials,
            onDismiss = { qrTarget = null }
        )
    }

    if (showAliasDialog) {
        var draftAlias by remember(operatorAlias) { mutableStateOf(operatorAlias) }
        AlertDialog(
            onDismissRequest = { showAliasDialog = false },
            title = { Text("Local Operator Alias") },
            text = {
                OutlinedTextField(
                    value = draftAlias,
                    onValueChange = { draftAlias = it.take(40) },
                    label = { Text("Handle or name (stored offline)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetOperatorAlias(draftAlias.trim())
                    showAliasDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAliasDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VaultNetworkActionDialog(
    network: WifiNetwork,
    matchedRule: KnownSmellRule?,
    onDismiss: () -> Unit,
    onConnectOrStage: () -> Unit,
    onShowQr: () -> Unit,
    onEditCredentials: () -> Unit,
    onLocateOnMap: () -> Unit,
    onDelete: () -> Unit
) {
    val state = LocalSnortyThemeState.current
    val isConnected = network.connectionStatus == ConnectionStatus.CONNECTED
    val isStaged = network.connectionStatus == ConnectionStatus.STAGED_OFFLINE
    val protocol = SnortyLogic.parseSecurityProtocol(network.capabilities)
    val band = SnortyLogic.getFrequencyBand(network.frequency)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (state.isDark) Color(0xF8111824) else Color(0xFCFFFFFF),
            border = BorderStroke(1.2.dp, if (matchedRule != null) state.accent.border else state.glassBorderColor),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = network.ssid.ifBlank { "<Hidden SSID>" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = state.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$band · $protocol · ${network.level} dBm",
                                style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                                color = state.textSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            SignalBars(levelDbm = network.level, highlightAccent = matchedRule != null)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(color = state.dividerColor)

                Button(
                    onClick = onConnectOrStage,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!network.inRange) SemanticViolet else state.accent.solid,
                        contentColor = if (!network.inRange) Color.White else state.accent.onSolid
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick()
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isConnected -> "Connected"
                            network.inRange -> "Connect"
                            isStaged -> "Unstage Offline"
                            else -> "Pre-Stage Offline"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Surface(
                    onClick = onShowQr,
                    shape = RoundedCornerShape(12.dp),
                    color = state.accent.soft,
                    border = BorderStroke(1.dp, state.accent.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Show QR Code", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                    }
                }

                Surface(
                    onClick = onEditCredentials,
                    shape = RoundedCornerShape(12.dp),
                    color = state.glassSubtleFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Edit Credentials", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                    }
                }

                Surface(
                    onClick = onLocateOnMap,
                    shape = RoundedCornerShape(12.dp),
                    color = state.glassSubtleFillColor,
                    border = BorderStroke(1.dp, state.glassBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Show on Satellite Map", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                    }
                }

                Surface(
                    onClick = onDelete,
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticRose.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SemanticRose.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = SemanticRose, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Delete from Vault", style = MaterialTheme.typography.labelLarge, color = SemanticRose)
                    }
                }
            }
        }
    }
}

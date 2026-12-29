package com.example.snorty.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticAmber
import com.example.snorty.wifi.LocationTracker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnortyAgentBottomSheet(
    network: WifiNetwork,
    rule: KnownSmellRule,
    isLocationEnabled: Boolean,
    onRefreshLocation: () -> Unit,
    onConnect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val state = LocalSnortyThemeState.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val derivedPassword = remember(network.bssid, network.ssid, rule) {
        SnortyLogic.generateRulePassword(rule, network)
    }
    var showPassword by remember(network.bssid) { mutableStateOf(false) }
    var copied by remember(network.bssid) { mutableStateOf(false) }
    var needsLocationWarning by remember(network.bssid, isLocationEnabled) {
        mutableStateOf(!isLocationEnabled)
    }
    var connectTriggered by remember(network.bssid) { mutableStateOf(false) }

    var showGuesser by remember { mutableStateOf(false) }
    var customClue by remember { mutableStateOf("") }

    val heuristics = remember(network.bssid, network.ssid, rule) {
        SnortyLogic.generateHeuristicCandidates(network.bssid, network.ssid, rule)
    }
    val clueMutations = remember(customClue, network.bssid) {
        SnortyLogic.mutateCustomSeed(customClue, network.bssid)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (state.isDark) Color(0xFF0E1523) else Color(0xFFF6F8FC),
        scrimColor = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(topStart = state.cardRadius, topEnd = state.cardRadius)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(state.accent.soft)
                            .border(1.dp, state.accent.border, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Snorty Agent", style = MaterialTheme.typography.titleLarge, color = state.textPrimary)
                        Text("Instant Connect · Wi-Fi Network Suggestion", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = state.dividerColor)

            // Telemetry Summary Rows
            AgentInfoRow("Target SSID", network.ssid.ifBlank { "<Hidden SSID>" })
            AgentInfoRow(
                "BSSID · Radio",
                "${network.bssid} · ${SnortyLogic.getFrequencyBand(network.frequency)} CH ${SnortyLogic.frequencyToChannel(network.frequency)}",
                mono = true
            )
            val actionLabel = when (rule.passwordAction) {
                PasswordAction.MAC_SSID_HYBRID -> "MAC Hybrid"
                PasswordAction.STATIC -> "Static Pass"
                PasswordAction.SEQUENCE_123 -> "123 Sequence"
            }
            val matchLabel = if (rule.matchType == MatchType.EXACT) "Exact" else "Starts with"
            AgentInfoRow("Matched Rule", "$matchLabel \"${rule.ssidModifier}\" · $actionLabel", accentText = true)
            AgentInfoRow("Security", SnortyLogic.parseSecurityProtocol(network.capabilities), mono = true)

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hardware MAC Copy", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                DualMacCopyChips(bssid = network.bssid)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Derived Passphrase Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Derived Passphrase", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                Text("${derivedPassword.length} chars", style = MonoTelemetryStyle.copy(fontSize = 11.sp), color = state.textSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.isDark) Color.Black.copy(alpha = 0.30f) else Color(0xFF0F172A).copy(alpha = 0.04f))
                    .border(1.dp, state.glassBorderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showPassword) derivedPassword else "•".repeat(derivedPassword.length.coerceAtLeast(8)),
                    style = MonoTelemetryStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = state.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showPassword = !showPassword }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = state.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        ClipboardHelper.copyText(context, "Derived Passphrase", derivedPassword)
                        copied = true
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy passphrase",
                        tint = if (copied) state.accent.text else state.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // GPS Prerequisite Warning
            if (needsLocationWarning) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SemanticAmber.copy(alpha = 0.12f))
                        .border(1.dp, SemanticAmber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SemanticAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GPS / Location services must be enabled before opening the system connect sheet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = state.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            LocationTracker.openLocationSettings(context)
                            onRefreshLocation()
                            needsLocationWarning = !LocationTracker.isSystemLocationEnabled(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SemanticAmber, contentColor = Color(0xFF1E293B)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Enable GPS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Optional Heuristic Guesser & Clue Mutator Drawer
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showGuesser = !showGuesser }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Heuristic Candidates & Clue Mutator (${heuristics.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = state.textSecondary
                    )
                }
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = state.textSecondary,
                    modifier = Modifier.rotate(if (showGuesser) 180f else 0f)
                )
            }

            AnimatedVisibility(visible = showGuesser) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedTextField(
                        value = customClue,
                        onValueChange = { customClue = it },
                        placeholder = { Text("Clue (owner name, apt, year, phone...)", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = state.accent.text) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val allExtra = (clueMutations + heuristics).distinctBy { it.password }.take(6)
                    allExtra.forEach { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(state.glassSubtleFillColor)
                                .border(1.dp, state.glassBorderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.password,
                                    style = MonoTelemetryStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = state.textPrimary
                                )
                                Text(
                                    text = "${candidate.category} · ${candidate.confidence}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = state.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { ClipboardHelper.copyText(context, "Candidate", candidate.password) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = state.textSecondary, modifier = Modifier.size(15.dp))
                            }
                            TextButton(
                                onClick = {
                                    onConnect(candidate.password)
                                    connectTriggered = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Try", style = MaterialTheme.typography.labelMedium, color = state.accent.text)
                            }
                        }
                    }
                }
            }

            if (connectTriggered) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = state.accent.soft,
                    border = BorderStroke(1.dp, state.accent.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "System Connect Suggestion applied — authenticated with ${network.ssid}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.accent.text
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(if (connectTriggered) "Done" else "Cancel", color = state.textSecondary)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = {
                        if (!LocationTracker.isSystemLocationEnabled(context)) {
                            needsLocationWarning = true
                            return@Button
                        }
                        onConnect(derivedPassword)
                        connectTriggered = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = state.accent.solid,
                        contentColor = state.accent.onSolid
                    ),
                    modifier = Modifier.bounceClick()
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Connect via Snorty Agent", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AgentInfoRow(
    label: String,
    value: String,
    mono: Boolean = false,
    accentText: Boolean = false
) {
    val state = LocalSnortyThemeState.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = state.textSecondary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = if (mono) MonoTelemetryStyle.copy(fontSize = 12.sp) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (accentText) state.accent.text else state.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(color = state.dividerColor)
    }
}

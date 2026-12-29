package com.example.snorty.ui.components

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.WifiNetwork
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveNetworkBottomSheet(
    network: WifiNetwork,
    matchedRule: KnownSmellRule?,
    onSave: (WifiNetwork) -> Unit,
    onDismiss: () -> Unit
) {
    val state = LocalSnortyThemeState.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val rulePass = remember(network.bssid, network.ssid, matchedRule) {
        matchedRule?.let { SnortyLogic.generateRulePassword(it, network) } ?: ""
    }

    var ssid by remember(network.bssid) { mutableStateOf(network.ssid) }
    var passphrase by remember(network.bssid) {
        mutableStateOf(network.savedPassphrase ?: rulePass)
    }
    var showPass by remember(network.bssid) { mutableStateOf(false) }
    var autoConnect by remember(network.bssid) { mutableStateOf(network.autoConnect || !network.isSavedProfile) }
    var stageOffline by remember(network.bssid) {
        mutableStateOf(!network.inRange || network.connectionStatus == ConnectionStatus.STAGED_OFFLINE)
    }
    var notes by remember(network.bssid) { mutableStateOf(network.notes) }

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
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Save Network Profile", style = MaterialTheme.typography.titleLarge, color = state.textPrimary)
                        Text(
                            text = "${network.bssid} · ${SnortyLogic.parseSecurityProtocol(network.capabilities)}",
                            style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                            color = state.textSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            DualMacCopyChips(bssid = network.bssid)

            if (!network.inRange) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SemanticViolet.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SemanticViolet.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = SemanticViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "This access point is currently out of RF range. Saving credentials pre-stages it in your Vault so Android connects automatically when back in coverage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Network Name (SSID)", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it },
                placeholder = { Text("Enter SSID") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Passphrase / Credentials", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                if (matchedRule != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                passphrase = SnortyLogic.generateRulePassword(matchedRule, network)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Use Known Smell", style = MaterialTheme.typography.labelMedium, color = state.accent.text)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                placeholder = { Text("Wi-Fi password (blank for Open)") },
                textStyle = MonoTelemetryStyle.copy(fontSize = 14.sp),
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle password",
                            tint = state.textSecondary
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Auto-Connect When In Range
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(state.glassSubtleFillColor)
                    .border(1.dp, state.glassBorderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Connect When In Range", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                    Text("Keep credentials queued via Android Network Suggestions", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                SettingSwitch(checked = autoConnect, onToggle = { autoConnect = !autoConnect })
            }

            // Pre-Stage Offline Connection (when out of range)
            if (!network.inRange) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(state.glassSubtleFillColor)
                        .border(1.dp, state.glassBorderColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pre-Stage Offline Connection", style = MaterialTheme.typography.labelLarge, color = state.textPrimary)
                        Text("Queue this profile immediately even though AP is out of range", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    SettingSwitch(checked = stageOffline, onToggle = { stageOffline = !stageOffline })
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Location Notes", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("e.g. Second floor lobby, west entrance...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = SnortyLogic.formatCoordinates(network.lat, network.lng),
                        style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                        color = state.textSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = state.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val nextStatus = when {
                                !network.inRange && stageOffline -> ConnectionStatus.STAGED_OFFLINE
                                network.connectionStatus == ConnectionStatus.CONNECTED -> ConnectionStatus.CONNECTED
                                else -> ConnectionStatus.DISCOVERED
                            }
                            onSave(
                                network.copy(
                                    ssid = ssid.trim().ifBlank { network.ssid },
                                    savedPassphrase = passphrase.trim().ifBlank { null },
                                    isSavedProfile = true,
                                    autoConnect = autoConnect,
                                    connectionStatus = nextStatus,
                                    notes = notes.trim()
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = state.accent.solid,
                            contentColor = state.accent.onSolid
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.bounceClick()
                    ) {
                        Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Profile", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

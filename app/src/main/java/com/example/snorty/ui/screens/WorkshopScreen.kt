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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Science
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.ui.animation.bounceClick
import com.example.snorty.ui.theme.LiquidGlassPanel
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.MonoTelemetryStyle
import com.example.snorty.ui.theme.SemanticRose
import com.example.snorty.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopScreen(
    rules: List<KnownSmellRule>,
    isAddModalOpen: Boolean,
    onOpenAddModal: () -> Unit,
    onCloseAddModal: () -> Unit,
    onAddRule: (KnownSmellRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onResetDefaultRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = LocalSnortyThemeState.current

    var testSsid by remember { mutableStateOf("GNXS-48A2F1") }
    var testBssid by remember { mutableStateOf("D8:0D:17:44:91:BC") }

    val sandboxMatch = remember(testSsid, rules) {
        SnortyLogic.matchNetworkToRule(testSsid, rules)
    }
    val sandboxPass = remember(sandboxMatch, testSsid, testBssid) {
        sandboxMatch?.let { SnortyLogic.generateRulePassword(it, testSsid, testBssid) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Actions
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Known Smell Workshop", style = MaterialTheme.typography.headlineMedium, color = state.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Configure SSID match rules and MAC-extraction heuristics for Snorty Agent instant connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = state.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onResetDefaultRules,
                        shape = RoundedCornerShape(12.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier.bounceClick()
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Defaults", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, color = state.textPrimary)
                        }
                    }

                    Button(
                        onClick = onOpenAddModal,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.bounceClick()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Add Rule", style = MaterialTheme.typography.labelLarge, fontSize = 12.sp)
                    }
                }
            }
        }

        // Active Pattern Rules Card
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
                    Text("Active Pattern Rules (${rules.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = state.textPrimary)
                    Text("Evaluated top-to-bottom", style = MaterialTheme.typography.labelSmall, color = state.textSecondary)
                }
                HorizontalDivider(color = state.dividerColor)

                if (rules.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = state.textSecondary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Known Smell rules configured", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Text("Add a custom SSID pattern or restore the default GNXS and KFON presets.", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                    }
                } else {
                    rules.forEachIndexed { idx, rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = state.rowVerticalPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(state.accent.soft)
                                    .border(1.dp, state.accent.border, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = state.accent.text, modifier = Modifier.size(17.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (rule.matchType == MatchType.EXACT) "Exact: " else "Starts with: ",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = state.textPrimary
                                    )
                                    Text(
                                        text = rule.ssidModifier,
                                        style = MonoTelemetryStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        color = state.accent.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                val actionDesc = when (rule.passwordAction) {
                                    PasswordAction.STATIC -> "Static Pass: ${rule.staticPassword}"
                                    PasswordAction.MAC_SSID_HYBRID -> "MAC + SSID Hybrid (First 6 MAC + Last 6 SSID)"
                                    PasswordAction.SEQUENCE_123 -> "123 Sequence (<SSID>@123)"
                                }
                                Text(actionDesc, style = MaterialTheme.typography.bodySmall, color = state.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete rule", tint = SemanticRose, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < rules.lastIndex) {
                            HorizontalDivider(color = state.dividerColor)
                        }
                    }
                }
            }
        }

        // Live Rule & Key Sandbox
        item {
            LiquidGlassPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(state.glassSubtleFillColor)
                            .border(1.dp, state.glassBorderColor, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, tint = state.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Rule & Key Sandbox", style = MaterialTheme.typography.titleSmall, color = state.textPrimary)
                        Text("Verify how active rules derive credentials live", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Sample SSID", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = testSsid,
                    onValueChange = { testSsid = it },
                    textStyle = MonoTelemetryStyle.copy(fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Sample BSSID (MAC)", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = testBssid,
                    onValueChange = { testBssid = it },
                    textStyle = MonoTelemetryStyle.copy(fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = state.dividerColor)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Evaluation Output", style = MaterialTheme.typography.labelMedium, color = state.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))

                if (sandboxMatch != null && sandboxPass != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = state.accent.soft,
                        border = BorderStroke(1.dp, state.accent.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Matched Rule", style = MaterialTheme.typography.labelMedium, color = state.accent.text)
                                Text(
                                    text = "${if (sandboxMatch.matchType == MatchType.EXACT) "Exact" else "Starts with"} \"${sandboxMatch.ssidModifier}\"",
                                    style = MonoTelemetryStyle.copy(fontSize = 11.sp),
                                    color = state.textPrimary
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Derived Passphrase", style = MaterialTheme.typography.bodySmall, color = state.textSecondary)
                                Text(
                                    text = sandboxPass,
                                    style = MonoTelemetryStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    color = state.textPrimary
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = state.glassSubtleFillColor,
                        border = BorderStroke(1.dp, state.glassBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No active rule matches \"${testSsid.ifBlank { "<empty>" }}\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = state.textSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    if (isAddModalOpen) {
        AddRuleBottomSheet(
            onDismiss = onCloseAddModal,
            onAddRule = { newRule ->
                onAddRule(newRule)
                onCloseAddModal()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRuleBottomSheet(
    onDismiss: () -> Unit,
    onAddRule: (KnownSmellRule) -> Unit
) {
    val state = LocalSnortyThemeState.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var ssidModifier by remember { mutableStateOf("") }
    var matchType by remember { mutableStateOf(MatchType.EXACT) }
    var passwordAction by remember { mutableStateOf(PasswordAction.STATIC) }
    var staticPassword by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add Known Smell Rule", style = MaterialTheme.typography.titleLarge, color = state.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = state.textSecondary)
                }
            }

            Column {
                Text("SSID Pattern", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = ssidModifier,
                    onValueChange = {
                        ssidModifier = it
                        formError = null
                    },
                    placeholder = { Text("e.g. OFFICE or GNXS") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column {
                Text("Match Type", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(state.glassSubtleFillColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(MatchType.EXACT to "Exact Match", MatchType.STARTS_WITH to "Starts With").forEach { (type, label) ->
                        val active = matchType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable { matchType = type }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) state.textPrimary else state.textSecondary)
                        }
                    }
                }
            }

            Column {
                Text("Password Action", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(state.glassSubtleFillColor)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        PasswordAction.STATIC to "Static",
                        PasswordAction.MAC_SSID_HYBRID to "MAC Hybrid",
                        PasswordAction.SEQUENCE_123 to "123 Seq"
                    ).forEach { (act, label) ->
                        val active = passwordAction == act
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) {
                                        if (state.isDark) Color.White.copy(alpha = 0.15f) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable {
                                    passwordAction = act
                                    formError = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) state.textPrimary else state.textSecondary, maxLines = 1)
                        }
                    }
                }
            }

            if (passwordAction == PasswordAction.STATIC) {
                Column {
                    Text("Static Password", style = MaterialTheme.typography.labelLarge, color = state.textSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = staticPassword,
                        onValueChange = {
                            staticPassword = it
                            formError = null
                        },
                        placeholder = { Text("Enter passphrase") },
                        textStyle = MonoTelemetryStyle.copy(fontSize = 13.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (formError != null) {
                Text(formError!!, style = MaterialTheme.typography.bodySmall, color = SemanticRose)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = state.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val err = SnortyLogic.validateRuleInput(ssidModifier, matchType, passwordAction, staticPassword)
                        if (err != null) {
                            formError = err
                        } else {
                            onAddRule(
                                KnownSmellRule(
                                    id = "rule-${System.currentTimeMillis()}",
                                    matchType = matchType,
                                    ssidModifier = ssidModifier.trim(),
                                    passwordAction = passwordAction,
                                    staticPassword = if (passwordAction == PasswordAction.STATIC) staticPassword.trim() else ""
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = state.accent.solid, contentColor = state.accent.onSolid),
                    modifier = Modifier.bounceClick()
                ) {
                    Text("Save Rule", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

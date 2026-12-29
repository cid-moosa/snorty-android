package com.example.snorty

import android.Manifest
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.NavTab
import com.example.snorty.ui.animation.SnortyMotion
import com.example.snorty.ui.components.SaveNetworkBottomSheet
import com.example.snorty.ui.components.SnortyAgentBottomSheet
import com.example.snorty.ui.components.SnortyLoadingScreen
import com.example.snorty.ui.screens.ScannerScreen
import com.example.snorty.ui.screens.SettingsScreen
import com.example.snorty.ui.screens.VaultScreen
import com.example.snorty.ui.screens.WardriveScreen
import com.example.snorty.ui.screens.WorkshopScreen
import com.example.snorty.ui.theme.LiquidGlassBackdrop
import com.example.snorty.ui.theme.LocalSnortyThemeState
import com.example.snorty.ui.theme.SnortyBottomGlassDock
import com.example.snorty.ui.theme.SnortyTheme
import com.example.snorty.ui.theme.SnortyTopGlassBar
import com.example.snorty.wifi.SnortyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: SnortyViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        viewModel.refreshEnvironmentState()

        if (!viewModel.preferences.value.autoLocationLifecycle) return

        // Auto Turn On Wi-Fi and Location on App Launch
        try {
            val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wifiManager.isWifiEnabled = true
        } catch (_: Exception) {
        }

        runRootCommandAsync("svc wifi enable", "settings put secure location_mode 3")
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        if (!viewModel.preferences.value.autoLocationLifecycle) return
        if (viewModel.uiState.value.isWardriving) return

        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val isWifiConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val commands = mutableListOf("settings put secure location_mode 0")
        if (!isWifiConnected) {
            try {
                val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                wifiManager.isWifiEnabled = false
            } catch (_: Exception) {
            }
            commands.add("svc wifi disable")
        }
        runRootCommandAsync(*commands.toTypedArray())
    }

    private fun runRootCommandAsync(vararg commands: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            for (cmd in commands) {
                try {
                    val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                    process.waitFor()
                } catch (_: Exception) {
                    // Non-rooted devices or denied su — ignore silently off the main thread.
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val networks by viewModel.networks.collectAsStateWithLifecycle()
            val rules by viewModel.rules.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            val permissionArray = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(
                        Manifest.permission.NEARBY_WIFI_DEVICES,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                } else {
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.onPermissionsResult()
            }

            val exportBundleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    try {
                        val content = viewModel.buildExportBundleJson()
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                        viewModel.postStatus("Exported .snorty backup.")
                    } catch (e: Exception) {
                        viewModel.postStatus("Export failed: ${e.message ?: "unable to write file"}")
                    }
                }
            }

            val importBundleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                try {
                    val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (raw != null) {
                        viewModel.importBundleText(raw)
                    } else {
                        viewModel.postStatus("Selected file could not be read.")
                    }
                } catch (e: Exception) {
                    viewModel.postStatus("Import failed: ${e.message ?: "unable to read file"}")
                }
            }

            val exportCsvLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/csv")
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                try {
                    val csv = viewModel.buildWardriveCsv()
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.postStatus("Exported Wardrive CSV.")
                } catch (e: Exception) {
                    viewModel.postStatus("CSV export failed: ${e.message ?: "unable to write file"}")
                }
            }

            val googleSignInLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                viewModel.handleGoogleSignInResult(result.data)
            }

            var showSplash by remember { mutableStateOf(true) }
            var splashProgress by remember { mutableFloatStateOf(0.18f) }
            var splashStatus by remember { mutableStateOf("Initializing encrypted vault...") }

            LaunchedEffect(uiState.isBootReady) {
                if (!showSplash) return@LaunchedEffect
                if (preferences.reducedMotion) {
                    if (uiState.isBootReady) {
                        splashProgress = 1f
                        splashStatus = "Ready"
                        delay(180)
                        showSplash = false
                    }
                    return@LaunchedEffect
                }
                splashProgress = 0.35f
                splashStatus = "Loading rules & preferences..."
                delay(380)
                splashProgress = 0.68f
                splashStatus = "Preparing OpenStreetMap tiles..."
                delay(420)
                splashProgress = 0.90f
                splashStatus = "Checking Wi-Fi & location state..."
                while (!uiState.isBootReady) {
                    delay(80)
                }
                delay(280)
                splashProgress = 1f
                splashStatus = "Ready"
                delay(240)
                showSplash = false
            }

            LaunchedEffect(showSplash) {
                if (!showSplash && !viewModel.locationTracker.hasWifiScanPermissions()) {
                    permissionLauncher.launch(permissionArray)
                }
            }

            fun launchBundleExport() {
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                exportBundleLauncher.launch("snorty-vault-$dateStr.snorty")
            }

            fun launchCsvExport() {
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                exportCsvLauncher.launch("snorty-wardrive-$dateStr.csv")
            }

            fun launchGoogleSignIn() {
                if (!viewModel.accountSyncManager.isPlayServicesAvailable()) {
                    viewModel.postStatus("Google Play Services unavailable. Use a local Operator Alias and .snorty backups.")
                    return
                }
                viewModel.setAuthLoading(true)
                try {
                    googleSignInLauncher.launch(viewModel.accountSyncManager.buildSignInIntent())
                } catch (e: Exception) {
                    viewModel.setAuthLoading(false)
                    viewModel.postStatus("Google Sign-In could not launch: ${e.message ?: "unavailable"}")
                }
            }

            SnortyTheme(preferences = preferences) {
                val themeState = LocalSnortyThemeState.current

                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        fadeIn(tween(if (preferences.reducedMotion) 0 else 320)) togetherWith
                            fadeOut(tween(if (preferences.reducedMotion) 0 else 360))
                    },
                    label = "appBootSplash"
                ) { isSplashing ->
                    if (isSplashing) {
                        SnortyLoadingScreen(
                            progress = splashProgress,
                            statusText = splashStatus
                        )
                    } else {
                LiquidGlassBackdrop {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            Column(modifier = Modifier.statusBarsPadding()) {
                                SnortyTopGlassBar(
                                    activeTab = uiState.activeTab,
                                    isScanning = uiState.isScanning,
                                    isWardriving = uiState.isWardriving,
                                    onNavigateToScanner = { viewModel.selectTab(NavTab.SCANNER) },
                                    onTriggerScan = {
                                        if (!uiState.hasWifiPermissions) {
                                            permissionLauncher.launch(permissionArray)
                                        } else {
                                            viewModel.triggerScan()
                                        }
                                    },
                                    onToggleWardrive = {
                                        if (!uiState.hasWifiPermissions) {
                                            permissionLauncher.launch(permissionArray)
                                        } else {
                                            viewModel.toggleWardrive()
                                        }
                                    },
                                    onExportBundle = ::launchBundleExport,
                                    onOpenNewRule = { viewModel.setAddRuleModalOpen(true) },
                                    onResetSettings = { viewModel.resetPreferences() }
                                )

                                if (uiState.statusBanner != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = themeState.glassStrongFillColor,
                                        border = BorderStroke(1.dp, themeState.accent.border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = uiState.statusBanner!!,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = themeState.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { viewModel.clearStatusBanner() },
                                                modifier = Modifier.padding(start = 4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = themeState.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            Box(modifier = Modifier.navigationBarsPadding()) {
                                SnortyBottomGlassDock(
                                    activeTab = uiState.activeTab,
                                    isWardriving = uiState.isWardriving,
                                    onSelectTab = { viewModel.selectTab(it) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = uiState.activeTab,
                                transitionSpec = {
                                    val spec = SnortyMotion.standardSpring<Float>(preferences.reducedMotion)
                                    fadeIn(animationSpec = spec) togetherWith fadeOut(animationSpec = spec)
                                },
                                label = "tabTransition"
                            ) { tab ->
                                when (tab) {
                                    NavTab.SCANNER -> ScannerScreen(
                                        networks = networks,
                                        rules = rules,
                                        isScanning = uiState.isScanning,
                                        searchQuery = uiState.searchQuery,
                                        bandFilter = uiState.bandFilter,
                                        expandedBssid = uiState.expandedScannerBssid,
                                        hasPermissions = uiState.hasWifiPermissions,
                                        isLocationEnabled = uiState.isSystemLocationEnabled,
                                        onRequestPermissions = { permissionLauncher.launch(permissionArray) },
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onBandFilterChange = { viewModel.setBandFilter(it) },
                                        onToggleExpand = { viewModel.toggleExpandedScannerNetwork(it) },
                                        onOpenAgent = { net, rule -> viewModel.openAgent(net, rule) },
                                        onOpenSaveModal = { viewModel.openSaveModal(it) },
                                        onLocateOnMap = { viewModel.locateOnMap(it) },
                                        onTriggerScan = { viewModel.triggerScan() }
                                    )
                                    NavTab.WARDRIVE -> WardriveScreen(
                                        networks = networks,
                                        rules = rules,
                                        isWardriving = uiState.isWardriving,
                                        totalScans = uiState.totalScans,
                                        logs = uiState.wardriveLogs,
                                        focusedBssid = uiState.focusedMapBssid,
                                        hasLocationPermission = uiState.hasWifiPermissions,
                                        onSelectBssid = { viewModel.selectMapBssid(it) },
                                        onToggleWardrive = {
                                            if (!uiState.hasWifiPermissions) {
                                                permissionLauncher.launch(permissionArray)
                                            } else {
                                                viewModel.toggleWardrive()
                                            }
                                        },
                                        onClearLogs = { viewModel.clearWardriveLogs() },
                                        onExportBundle = ::launchBundleExport,
                                        onExportCsv = ::launchCsvExport,
                                        onOpenSaveModal = { viewModel.openSaveModal(it) },
                                        onOpenAgent = { net, rule -> viewModel.openAgent(net, rule) },
                                        onQuickConnectSmell = { net, rule ->
                                            val pass = SnortyLogic.generateRulePassword(rule, net)
                                            viewModel.connectWithSnortyAgent(net, pass)
                                        },
                                        onConnectOrStage = { viewModel.connectOrStageNetwork(it) }
                                    )
                                    NavTab.VAULT -> VaultScreen(
                                        networks = networks,
                                        rules = rules,
                                        importOutcome = uiState.importOutcome,
                                        authUser = uiState.authUser,
                                        authLoading = uiState.authLoading,
                                        isSyncingCloud = uiState.isSyncingCloud,
                                        lastCloudSyncMessage = uiState.lastCloudSyncMessage,
                                        operatorAlias = preferences.operatorAlias,
                                        onSetOperatorAlias = { viewModel.setOperatorAlias(it) },
                                        onSyncCloud = { viewModel.syncCloudVault() },
                                        onSignIn = ::launchGoogleSignIn,
                                        onSignOut = { viewModel.signOutGoogle() },
                                        onImportBundle = {
                                            viewModel.clearImportNotice()
                                            importBundleLauncher.launch(arrayOf("application/octet-stream", "application/json", "*/*"))
                                        },
                                        onExportBundle = ::launchBundleExport,
                                        onConnectOrStage = { viewModel.connectOrStageNetwork(it) },
                                        onEditCredentials = { viewModel.openSaveModal(it) },
                                        onLocateOnMap = { viewModel.locateOnMap(it) },
                                        onDeleteNetwork = { viewModel.deleteNetwork(it) }
                                    )
                                    NavTab.WORKSHOP -> WorkshopScreen(
                                        rules = rules,
                                        isAddModalOpen = uiState.isAddRuleModalOpen,
                                        onOpenAddModal = { viewModel.setAddRuleModalOpen(true) },
                                        onCloseAddModal = { viewModel.setAddRuleModalOpen(false) },
                                        onAddRule = { viewModel.addRule(it) },
                                        onDeleteRule = { viewModel.deleteRule(it) },
                                        onResetDefaultRules = { viewModel.resetDefaultRules() }
                                    )
                                    NavTab.SETTINGS -> SettingsScreen(
                                        ruleCount = rules.size,
                                        authUser = uiState.authUser,
                                        authLoading = uiState.authLoading,
                                        onSignIn = ::launchGoogleSignIn,
                                        onSignOut = { viewModel.signOutGoogle() },
                                        onUpdatePreferences = { viewModel.updatePreferences(it) },
                                        onNavigateToWorkshop = { viewModel.selectTab(NavTab.WORKSHOP) }
                                    )
                                }
                            }
                        }
                    }

                    // Snorty Agent Instant Connect Modal Bottom Sheet
                    uiState.agentTarget?.let { (net, rule) ->
                        SnortyAgentBottomSheet(
                            network = net,
                            rule = rule,
                            isLocationEnabled = uiState.isSystemLocationEnabled,
                            onRefreshLocation = { viewModel.refreshEnvironmentState() },
                            onConnect = { pass -> viewModel.connectWithSnortyAgent(net, pass) },
                            onDismiss = { viewModel.closeAgent() }
                        )
                    }

                    // Save Network Profile Modal Bottom Sheet
                    uiState.saveModalTarget?.let { target ->
                        val matchedRule = SnortyLogic.matchNetworkToRule(target, rules)
                        SaveNetworkBottomSheet(
                            network = target,
                            matchedRule = matchedRule,
                            onSave = { updated -> viewModel.saveNetworkProfile(updated) },
                            onDismiss = { viewModel.closeSaveModal() }
                        )
                    }
                }
                    }
                }
            }
        }
    }
}

package com.example.snorty.wifi

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.snorty.data.ImportBundleOutcome
import com.example.snorty.data.PreferencesRepository
import com.example.snorty.data.SnortyRepository
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.AuthUserSummary
import com.example.snorty.model.BandFilter
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.NavTab
import com.example.snorty.model.SnortyPreferences
import com.example.snorty.model.WardriveLog
import com.example.snorty.model.WifiNetwork
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SnortyUiState(
    val activeTab: NavTab = NavTab.SCANNER,
    val isScanning: Boolean = false,
    val searchQuery: String = "",
    val bandFilter: BandFilter = BandFilter.ALL,
    val expandedScannerBssid: String? = null,
    val isWardriving: Boolean = false,
    val totalScans: Int = 0,
    val wardriveLogs: List<WardriveLog> = emptyList(),
    val focusedMapBssid: String? = null,
    val hasWifiPermissions: Boolean = false,
    val isSystemLocationEnabled: Boolean = true,
    val statusBanner: String? = null,
    val importOutcome: ImportBundleOutcome? = null,
    val agentTarget: Pair<WifiNetwork, KnownSmellRule>? = null,
    val saveModalTarget: WifiNetwork? = null,
    val isAddRuleModalOpen: Boolean = false,
    val authUser: AuthUserSummary? = null,
    val authLoading: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val lastCloudSyncMessage: String? = null,
    val isBootReady: Boolean = false
)

class SnortyViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val preferencesRepo = PreferencesRepository(appContext)
    private val repository = SnortyRepository(appContext)
    val locationTracker = LocationTracker(appContext)
    val connectionManager = WifiConnectionManager(appContext)
    val accountSyncManager = AccountSyncManager(appContext)
    val firebaseSyncManager = FirebaseSyncManager(appContext)

    val preferences: StateFlow<SnortyPreferences> = preferencesRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SnortyPreferences())

    val networks: StateFlow<List<WifiNetwork>> = repository.networksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val rules: StateFlow<List<KnownSmellRule>> = repository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SnortyLogic.DEFAULT_KNOWN_SMELL_RULES)

    private val _uiState = MutableStateFlow(
        SnortyUiState(
            hasWifiPermissions = locationTracker.hasWifiScanPermissions(),
            isSystemLocationEnabled = LocationTracker.isSystemLocationEnabled(appContext),
            authUser = accountSyncManager.getCurrentUser()
        )
    )
    val uiState: StateFlow<SnortyUiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var wardriveJob: Job? = null
    private var receiverRegistered = false

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                viewModelScope.launch {
                    handleAvailableScanResults(fromWardrive = _uiState.value.isWardriving)
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshEnvironmentState()
            registerScanReceiver()
            _uiState.value = _uiState.value.copy(isBootReady = true)
            if (locationTracker.hasWifiScanPermissions()) {
                locationTracker.refreshLastLocation()
                triggerScan()
            }
        }
    }

    private fun registerScanReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(scanReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(scanReceiver, filter)
        }
        receiverRegistered = true
    }

    fun refreshEnvironmentState() {
        val hasPerms = locationTracker.hasWifiScanPermissions()
        val locOn = LocationTracker.isSystemLocationEnabled(appContext)
        _uiState.value = _uiState.value.copy(
            hasWifiPermissions = hasPerms,
            isSystemLocationEnabled = locOn
        )
        if (hasPerms) {
            locationTracker.refreshLastLocation()
        }
    }

    fun onPermissionsResult() {
        refreshEnvironmentState()
        if (locationTracker.hasWifiScanPermissions()) {
            triggerScan()
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setBandFilter(filter: BandFilter) {
        _uiState.value = _uiState.value.copy(bandFilter = filter)
    }

    fun toggleExpandedScannerNetwork(bssid: String?) {
        _uiState.value = _uiState.value.copy(expandedScannerBssid = bssid)
    }

    fun selectMapBssid(bssid: String?) {
        _uiState.value = _uiState.value.copy(focusedMapBssid = bssid)
    }

    fun locateOnMap(bssid: String) {
        _uiState.value = _uiState.value.copy(
            focusedMapBssid = bssid.uppercase(Locale.US),
            activeTab = NavTab.WARDRIVE
        )
    }

    fun openAgent(network: WifiNetwork, rule: KnownSmellRule) {
        _uiState.value = _uiState.value.copy(agentTarget = network to rule)
    }

    fun closeAgent() {
        _uiState.value = _uiState.value.copy(agentTarget = null)
    }

    fun openSaveModal(network: WifiNetwork) {
        _uiState.value = _uiState.value.copy(saveModalTarget = network)
    }

    fun closeSaveModal() {
        _uiState.value = _uiState.value.copy(saveModalTarget = null)
    }

    fun setAddRuleModalOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isAddRuleModalOpen = open)
    }

    fun clearStatusBanner() {
        _uiState.value = _uiState.value.copy(statusBanner = null)
    }

    fun clearImportNotice() {
        _uiState.value = _uiState.value.copy(importOutcome = null)
    }

    fun triggerScan() {
        refreshEnvironmentState()
        if (!locationTracker.hasWifiScanPermissions()) return

        _uiState.value = _uiState.value.copy(isScanning = true)
        viewModelScope.launch {
            try {
                @Suppress("DEPRECATION")
                if (!wifiManager.isWifiEnabled) {
                    wifiManager.isWifiEnabled = true
                }
                @Suppress("DEPRECATION")
                wifiManager.startScan()
            } catch (_: SecurityException) {
            }
            // Read current cache right away if OS throttles active scan broadcast
            delay(550)
            handleAvailableScanResults(fromWardrive = _uiState.value.isWardriving)
        }
    }

    /**
     * Toggles continuous background Wardriving across all tabs using preferences.wardriveIntervalMs.
     */
    fun toggleWardrive() {
        if (_uiState.value.isWardriving) {
            stopWardrive()
        } else {
            startWardrive()
        }
    }

    private fun startWardrive() {
        refreshEnvironmentState()
        if (!locationTracker.hasWifiScanPermissions()) {
            _uiState.value = _uiState.value.copy(
                statusBanner = "Grant Location & Nearby Wi-Fi permissions before Wardriving."
            )
            return
        }
        val interval = preferences.value.wardriveIntervalMs.coerceAtLeast(2000L)
        locationTracker.startUpdates(interval)
        _uiState.value = _uiState.value.copy(isWardriving = true)

        wardriveJob?.cancel()
        wardriveJob = viewModelScope.launch {
            while (isActive && _uiState.value.isWardriving) {
                try {
                    @Suppress("DEPRECATION")
                    if (!wifiManager.isWifiEnabled) {
                        wifiManager.isWifiEnabled = true
                    }
                    @Suppress("DEPRECATION")
                    wifiManager.startScan()
                } catch (_: SecurityException) {
                }
                handleAvailableScanResults(fromWardrive = true)
                val cycleMs = preferences.value.wardriveIntervalMs.coerceAtLeast(2000L)
                delay(cycleMs)
            }
        }
    }

    fun stopWardrive() {
        wardriveJob?.cancel()
        wardriveJob = null
        locationTracker.stopUpdates()
        _uiState.value = _uiState.value.copy(isWardriving = false)
    }

    fun clearWardriveLogs() {
        _uiState.value = _uiState.value.copy(
            wardriveLogs = emptyList(),
            totalScans = 0
        )
    }

    private suspend fun handleAvailableScanResults(fromWardrive: Boolean) {
        if (!locationTracker.hasWifiScanPermissions()) {
            _uiState.value = _uiState.value.copy(isScanning = false)
            return
        }
        val rawResults: List<ScanResult> = try {
            wifiManager.scanResults ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }

        val gps = locationTracker.coordinate.value
        val now = System.currentTimeMillis()
        val currentRules = rules.value

        val mapped = rawResults.mapNotNull { sr ->
            val bssid = sr.BSSID?.trim()?.uppercase(Locale.US).orEmpty()
            if (bssid.isEmpty()) return@mapNotNull null

            val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                sr.wifiSsid?.toString()?.removeSurrounding("\"") ?: ""
            } else {
                @Suppress("DEPRECATION")
                sr.SSID ?: ""
            }

            WifiNetwork(
                ssid = ssid,
                bssid = bssid,
                capabilities = sr.capabilities ?: "[ESS]",
                level = sr.level,
                frequency = sr.frequency,
                channelWidth = SnortyLogic.channelWidthEnumToMhz(sr.channelWidth),
                vendor = SnortyLogic.lookupVendorByBssid(bssid),
                timestamp = now,
                lat = gps.lat,
                lng = gps.lng,
                inRange = true
            )
        }

        val merged = repository.ingestScanResults(mapped, currentRules)

        // Ensure any in-range staged profile gets OS suggestion refreshed
        merged.filter { it.inRange && it.isSavedProfile && it.autoConnect }
            .forEach { connectionManager.stageOfflineProfile(it) }

        if (fromWardrive && mapped.isNotEmpty()) {
            val timestamp = timeFormatter.format(Date(now))
            val coordsText = SnortyLogic.formatCoordinates(gps.lat, gps.lng)
            val batch = mapped.mapIndexed { idx, net ->
                val matched = SnortyLogic.matchNetworkToRule(net, currentRules)
                WardriveLog(
                    id = "wd-$now-$idx-${net.bssid}",
                    ssid = net.ssid.ifBlank { "<Hidden SSID>" },
                    bssid = net.bssid,
                    level = net.level,
                    frequency = net.frequency,
                    capabilities = net.capabilities,
                    timestamp = timestamp,
                    coords = coordsText,
                    lat = net.lat,
                    lng = net.lng,
                    matchedRuleName = matched?.ssidModifier
                )
            }
            val nextLogs = SnortyLogic.appendWardriveLogs(
                existing = _uiState.value.wardriveLogs,
                newBatch = batch,
                maxCap = SnortyLogic.MAX_WARDRIVE_LOG_BUFFER
            )
            _uiState.value = _uiState.value.copy(
                isScanning = false,
                totalScans = _uiState.value.totalScans + 1,
                wardriveLogs = nextLogs
            )
        } else {
            _uiState.value = _uiState.value.copy(isScanning = false)
        }
    }

    fun connectWithSnortyAgent(network: WifiNetwork, passphrase: String) {
        val outcome = connectionManager.connectInstant(
            ssid = network.ssid,
            passphrase = passphrase,
            capabilities = network.capabilities,
            launchSystemSheet = true
        )
        if (outcome.ok) {
            val savedNetwork = network.copy(
                savedPassphrase = passphrase.ifBlank { network.savedPassphrase },
                isSavedProfile = true,
                connectionStatus = ConnectionStatus.CONNECTED,
                timestamp = System.currentTimeMillis()
            )
            viewModelScope.launch {
                val saveResult = repository.saveNetworkProfile(savedNetwork)
                if (saveResult.isSuccess) {
                    repository.markConnected(savedNetwork.bssid)
                    if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                        firebaseSyncManager.pushNetwork(savedNetwork)
                    }
                }
            }
        }
        _uiState.value = _uiState.value.copy(statusBanner = outcome.message)
    }

    fun connectOrStageNetwork(network: WifiNetwork) {
        val currentRules = rules.value
        val matched = SnortyLogic.matchNetworkToRule(network, currentRules)
        val isOpen = SnortyLogic.parseSecurityProtocol(network.capabilities) == "Open"

        if (network.inRange) {
            if (matched != null && network.savedPassphrase.isNullOrBlank()) {
                openAgent(network, matched)
                return
            }
            if (!isOpen && network.savedPassphrase.isNullOrBlank()) {
                openSaveModal(network)
                return
            }
            val outcome = connectionManager.connectInstant(
                ssid = network.ssid,
                passphrase = network.savedPassphrase,
                capabilities = network.capabilities,
                launchSystemSheet = true
            )
            if (outcome.ok) {
                val savedNetwork = network.copy(
                    isSavedProfile = true,
                    connectionStatus = ConnectionStatus.CONNECTED,
                    timestamp = System.currentTimeMillis()
                )
                viewModelScope.launch {
                    val saveResult = repository.saveNetworkProfile(savedNetwork)
                    if (saveResult.isSuccess) {
                        repository.markConnected(savedNetwork.bssid)
                        if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                            firebaseSyncManager.pushNetwork(savedNetwork)
                        }
                    }
                }
            }
            _uiState.value = _uiState.value.copy(statusBanner = outcome.message)
            return
        }

        // Out of range: pre-stage offline profile via WifiNetworkSuggestion
        if (!isOpen && network.savedPassphrase.isNullOrBlank()) {
            openSaveModal(network)
            return
        }
        val nextStatus = if (network.connectionStatus == ConnectionStatus.STAGED_OFFLINE) {
            ConnectionStatus.DISCOVERED
        } else {
            ConnectionStatus.STAGED_OFFLINE
        }
        val updated = network.copy(
            isSavedProfile = true,
            autoConnect = nextStatus == ConnectionStatus.STAGED_OFFLINE,
            connectionStatus = nextStatus
        )
        viewModelScope.launch {
            val saveResult = repository.saveNetworkProfile(updated)
            if (saveResult.isFailure) {
                _uiState.value = _uiState.value.copy(
                    statusBanner = "Could not save profile securely: ${saveResult.exceptionOrNull()?.message ?: "Keystore error."}"
                )
                return@launch
            }
            if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                firebaseSyncManager.pushNetwork(updated)
            }
            if (nextStatus == ConnectionStatus.STAGED_OFFLINE) {
                val res = connectionManager.stageOfflineProfile(updated)
                _uiState.value = _uiState.value.copy(statusBanner = res.message)
            } else {
                connectionManager.removeOfflineSuggestion(updated)
                _uiState.value = _uiState.value.copy(statusBanner = "Removed ${updated.ssid} from offline pre-stage queue.")
            }
        }
    }

    fun saveNetworkProfile(updated: WifiNetwork) {
        viewModelScope.launch {
            val saveResult = repository.saveNetworkProfile(updated)
            if (saveResult.isFailure) {
                _uiState.value = _uiState.value.copy(
                    statusBanner = "Could not save profile securely: ${saveResult.exceptionOrNull()?.message ?: "Keystore error."}"
                )
                return@launch
            }
            if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                firebaseSyncManager.pushNetwork(updated)
            }
            if (updated.connectionStatus == ConnectionStatus.STAGED_OFFLINE ||
                (updated.autoConnect && !updated.savedPassphrase.isNullOrBlank())
            ) {
                val res = connectionManager.stageOfflineProfile(updated)
                _uiState.value = _uiState.value.copy(statusBanner = res.message)
            } else {
                _uiState.value = _uiState.value.copy(statusBanner = "Saved ${updated.ssid.ifBlank { updated.bssid }} to Vault.")
            }
        }
    }

    fun deleteNetwork(network: WifiNetwork) {
        viewModelScope.launch {
            connectionManager.removeOfflineSuggestion(network)
            repository.deleteNetwork(network.bssid)
            if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                firebaseSyncManager.deleteNetwork(network.bssid)
            }
        }
    }

    fun addRule(rule: KnownSmellRule) {
        viewModelScope.launch {
            repository.addRule(rule)
            if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                firebaseSyncManager.pushRule(rule)
            }
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            repository.deleteRule(ruleId)
            if (firebaseSyncManager.isFirebaseConfigured() && _uiState.value.authUser != null) {
                firebaseSyncManager.deleteRule(ruleId)
            }
        }
    }

    fun resetDefaultRules() {
        viewModelScope.launch {
            repository.resetDefaultRules()
            _uiState.value = _uiState.value.copy(statusBanner = "Restored default GNXS & KFON rules.")
        }
    }

    fun updatePreferences(transform: (SnortyPreferences) -> SnortyPreferences) {
        viewModelScope.launch {
            preferencesRepo.updatePreferences(transform)
        }
    }

    fun resetPreferences() {
        viewModelScope.launch {
            preferencesRepo.resetDefaults()
            _uiState.value = _uiState.value.copy(statusBanner = "Reset UI customization to defaults.")
        }
    }

    suspend fun buildExportBundleJson(): String = repository.exportSnortyBundleJson()

    fun importBundleText(rawText: String) {
        viewModelScope.launch {
            val outcome = repository.importSnortyBundleJson(rawText)
            _uiState.value = _uiState.value.copy(importOutcome = outcome)
        }
    }

    fun buildWardriveCsv(): String = SnortyLogic.exportWardriveLogsCsv(_uiState.value.wardriveLogs)

    fun setOperatorAlias(alias: String) {
        updatePreferences { it.copy(operatorAlias = alias.trim().take(40)) }
    }

    fun setAuthLoading(loading: Boolean) {
        _uiState.value = _uiState.value.copy(authLoading = loading)
    }

    fun handleGoogleSignInResult(data: Intent?) {
        viewModelScope.launch {
            val result = accountSyncManager.handleSignInResult(data)
            result.onSuccess { user ->
                _uiState.value = _uiState.value.copy(
                    authUser = user,
                    authLoading = false,
                    statusBanner = "Signed in as ${user.email ?: user.displayName}"
                )
                if (firebaseSyncManager.isFirebaseConfigured()) {
                    syncCloudVault()
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    authLoading = false,
                    statusBanner = err.message ?: "Google Sign-In unavailable for this build."
                )
            }
        }
    }

    /**
     * Pulls saved Wi-Fi profiles and rules from Firestore, merges them into Room,
     * and pushes local saved profiles & rules back so all devices stay in sync.
     */
    fun syncCloudVault() {
        if (!firebaseSyncManager.isFirebaseConfigured()) {
            _uiState.value = _uiState.value.copy(
                statusBanner = "Cloud sync isn't configured in this build (missing google-services.json). Use .snorty export/import."
            )
            return
        }
        val user = _uiState.value.authUser ?: return
        if (_uiState.value.isSyncingCloud) return

        _uiState.value = _uiState.value.copy(isSyncingCloud = true)
        viewModelScope.launch {
            firebaseSyncManager.upsertUserProfile(user.displayName, preferences.value.operatorAlias)
            val pullRes = firebaseSyncManager.pullSnapshot()
            if (pullRes.isFailure) {
                val errMsg = pullRes.exceptionOrNull()?.message ?: "Cloud read failed"
                _uiState.value = _uiState.value.copy(
                    isSyncingCloud = false,
                    lastCloudSyncMessage = "Sync failed: $errMsg",
                    statusBanner = "Cloud sync failed: $errMsg"
                )
                return@launch
            }

            val snapshot = pullRes.getOrThrow()
            val mergeRes = repository.mergeCloudSnapshot(snapshot.networks, snapshot.rules)
            if (mergeRes.isFailure) {
                val errMsg = mergeRes.exceptionOrNull()?.message ?: "Encryption failed"
                _uiState.value = _uiState.value.copy(
                    isSyncingCloud = false,
                    statusBanner = "Cloud merge aborted: $errMsg"
                )
                return@launch
            }

            val (addedNets, addedRules) = mergeRes.getOrThrow()
            val allLocalSaved = repository.getAllNetworksOnce().filter { it.isSavedProfile }
            val allLocalRules = repository.getAllRulesOnce()
            val pushRes = firebaseSyncManager.pushAll(allLocalSaved, allLocalRules)

            if (pushRes.isSuccess) {
                val summary = "Synced: +$addedNets networks, +$addedRules rules pulled; ${pushRes.getOrThrow()} saved profiles pushed."
                _uiState.value = _uiState.value.copy(
                    isSyncingCloud = false,
                    lastCloudSyncMessage = summary,
                    statusBanner = summary
                )
            } else {
                val errMsg = pushRes.exceptionOrNull()?.message ?: "Upload failed"
                _uiState.value = _uiState.value.copy(
                    isSyncingCloud = false,
                    lastCloudSyncMessage = "Pulled +$addedNets, push failed: $errMsg",
                    statusBanner = "Cloud push failed: $errMsg"
                )
            }
        }
    }

    fun postStatus(message: String) {
        _uiState.value = _uiState.value.copy(statusBanner = message)
    }

    fun signOutGoogle() {
        accountSyncManager.signOut {
            _uiState.value = _uiState.value.copy(
                authUser = null,
                statusBanner = "Signed out from Account Sync."
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        wardriveJob?.cancel()
        locationTracker.stopUpdates()
        if (receiverRegistered) {
            try {
                appContext.unregisterReceiver(scanReceiver)
            } catch (_: Throwable) {
            }
            receiverRegistered = false
        }
    }
}

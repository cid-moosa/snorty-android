package com.example.snorty.wifi

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.Settings
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.WifiNetwork

data class ConnectionAttemptOutcome(
    val ok: Boolean,
    val message: String,
    val launchedSystemSheet: Boolean = false
)

/**
 * Manages real Android Wi-Fi connection suggestions:
 * - Instant Connect via WifiNetworkSuggestion + Android 11+ ACTION_WIFI_ADD_NETWORKS sheet.
 * - Offline Pre-Staging via persistent WifiManager.addNetworkSuggestions() (app interaction not required).
 */
class WifiConnectionManager(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun connectInstant(
        ssid: String,
        passphrase: String?,
        capabilities: String,
        launchSystemSheet: Boolean = true
    ): ConnectionAttemptOutcome {
        if (ssid.isBlank()) {
            return ConnectionAttemptOutcome(
                ok = false,
                message = "Cannot connect to an AP with a hidden or empty SSID."
            )
        }

        val suggestion = buildSuggestion(ssid, passphrase, capabilities)
        val suggestions = arrayListOf(suggestion)

        // Register persistent OS suggestion for hands-free auto-connect
        val addStatus = try {
            wifiManager.addNetworkSuggestions(suggestions)
        } catch (_: SecurityException) {
            WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_APP_DISALLOWED
        }

        // Launch Android 11+ system Wi-Fi sheet when requested for immediate connection prompt
        var sheetLaunched = false
        if (launchSystemSheet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
                    putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, suggestions)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                sheetLaunched = true
            } catch (_: Exception) {
                sheetLaunched = false
            }
        }

        val statusSuccess = addStatus == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS ||
            addStatus == WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE

        return if (sheetLaunched || statusSuccess) {
            ConnectionAttemptOutcome(
                ok = true,
                message = if (sheetLaunched) {
                    "System Wi-Fi connect sheet opened for $ssid."
                } else {
                    "Wi-Fi network suggestion queued for $ssid."
                },
                launchedSystemSheet = sheetLaunched
            )
        } else {
            ConnectionAttemptOutcome(
                ok = false,
                message = "Unable to queue network suggestion (code $addStatus)."
            )
        }
    }

    /**
     * Pre-stages an out-of-range network via WifiManager.addNetworkSuggestions() so Android
     * connects hands-free when returning within RF coverage.
     */
    fun stageOfflineProfile(network: WifiNetwork): ConnectionAttemptOutcome {
        if (network.ssid.isBlank()) {
            return ConnectionAttemptOutcome(ok = false, message = "Hidden SSID cannot be pre-staged.")
        }
        val protocol = SnortyLogic.parseSecurityProtocol(network.capabilities)
        if (protocol != "Open" && network.savedPassphrase.isNullOrBlank()) {
            return ConnectionAttemptOutcome(ok = false, message = "Save a passphrase before pre-staging.")
        }

        val suggestion = buildSuggestion(network.ssid, network.savedPassphrase, network.capabilities)
        val status = try {
            wifiManager.addNetworkSuggestions(listOf(suggestion))
        } catch (_: SecurityException) {
            WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_APP_DISALLOWED
        }

        val ok = status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS ||
            status == WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE
        return ConnectionAttemptOutcome(
            ok = ok,
            message = if (ok) {
                "Pre-staged ${network.ssid} with Android Wi-Fi Suggestions for auto-connect."
            } else {
                "Pre-stage suggestion returned status $status."
            }
        )
    }

    fun removeOfflineSuggestion(network: WifiNetwork) {
        if (network.ssid.isBlank()) return
        try {
            val suggestion = buildSuggestion(network.ssid, network.savedPassphrase, network.capabilities)
            wifiManager.removeNetworkSuggestions(listOf(suggestion))
        } catch (_: Throwable) {
            // Ignore when suggestion wasn't registered
        }
    }

    private fun buildSuggestion(
        ssid: String,
        passphrase: String?,
        capabilities: String
    ): WifiNetworkSuggestion {
        val builder = WifiNetworkSuggestion.Builder()
            .setSsid(ssid)
            .setIsAppInteractionRequired(false)

        val protocol = SnortyLogic.parseSecurityProtocol(capabilities)
        val key = passphrase?.trim().orEmpty()
        if (key.isNotEmpty()) {
            if (protocol == "WPA3-SAE") {
                builder.setWpa3Passphrase(key)
            } else {
                builder.setWpa2Passphrase(key)
            }
        }
        return builder.build()
    }
}

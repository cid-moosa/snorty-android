package com.example.snorty.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MatchType {
    EXACT,
    STARTS_WITH
}

@Serializable
enum class PasswordAction {
    STATIC,
    MAC_SSID_HYBRID,
    SEQUENCE_123
}

enum class SnortyThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AccentColor(val label: String) {
    NEON_GREEN("Emerald Signal"),
    NEON_CYAN("Arctic Cyan"),
    DEFAULT_GREY("Titanium Mist"),
    NEON_PINK("Magenta Pulse"),
    SUNSET_ORANGE("Solar Amber")
}

enum class GlassIntensity(val label: String) {
    CRYSTAL("Crystal"),
    BALANCED("Balanced"),
    FROSTED("Frosted")
}

enum class CornerStyle(val label: String) {
    SHARP("Sharp"),
    SOFT("Soft"),
    LIQUID("Liquid")
}

enum class UiDensity(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact")
}

enum class MapTypeOption(val label: String) {
    ROADMAP("Street"),
    HYBRID("Dark"),
    SATELLITE("Topo"),
    TERRAIN("Humanitarian")
}

@Serializable
enum class ConnectionStatus {
    @SerialName("discovered")
    DISCOVERED,

    @SerialName("staged_offline")
    STAGED_OFFLINE,

    @SerialName("connected")
    CONNECTED
}

enum class NavTab(val label: String) {
    SCANNER("Scanner"),
    WARDRIVE("Wardrive"),
    VAULT("Vault"),
    WORKSHOP("Workshop"),
    SETTINGS("Settings")
}

enum class BandFilter(val label: String) {
    ALL("All Bands"),
    BAND_2_4("2.4 GHz"),
    BAND_5("5 GHz"),
    MATCHED("Known Smells")
}

enum class VaultFilter(val label: String) {
    ALL("All Stored"),
    SAVED("Saved Credentials"),
    OUT_OF_RANGE("Out of Range"),
    STAGED("Pre-Staged")
}

@Serializable
data class KnownSmellRule(
    val id: String,
    val matchType: MatchType,
    val ssidModifier: String,
    val passwordAction: PasswordAction,
    val staticPassword: String = ""
)

@Serializable
data class WifiNetwork(
    val dbId: Long? = null,
    val ssid: String,
    val bssid: String,
    val capabilities: String,
    val level: Int,
    val frequency: Int,
    val channelWidth: Int,
    val vendor: String,
    val timestamp: Long,
    val lat: Double,
    val lng: Double,
    val inRange: Boolean,
    val savedPassphrase: String? = null,
    val isSavedProfile: Boolean = false,
    val autoConnect: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCOVERED,
    val notes: String = ""
)

data class WardriveLog(
    val id: String,
    val ssid: String,
    val bssid: String,
    val level: Int,
    val frequency: Int,
    val capabilities: String,
    val timestamp: String,
    val coords: String,
    val lat: Double,
    val lng: Double,
    val matchedRuleName: String? = null,
    val seenCount: Int = 1,
    val peakLevel: Int = level
)

data class SnortyPreferences(
    val themeMode: SnortyThemeMode = SnortyThemeMode.DARK,
    val accentColor: AccentColor = AccentColor.NEON_GREEN,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val cornerStyle: CornerStyle = CornerStyle.LIQUID,
    val density: UiDensity = UiDensity.COMFORTABLE,
    val reducedMotion: Boolean = false,
    val showSpectrum: Boolean = true,
    val showMapTelemetry: Boolean = true,
    val showBssidInList: Boolean = false,
    val defaultMapType: MapTypeOption = MapTypeOption.ROADMAP,
    val autoLocationLifecycle: Boolean = true,
    val locationEnabled: Boolean = true,
    val wardriveIntervalMs: Long = 3000L,
    val operatorAlias: String = ""
)

data class PasswordCandidate(
    val password: String,
    val category: String,
    val confidence: Int
)

data class AuthUserSummary(
    val uid: String,
    val email: String?,
    val displayName: String?
)

package com.example.snorty.logic

import com.example.snorty.model.BandFilter
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.PasswordCandidate
import com.example.snorty.model.WardriveLog
import com.example.snorty.model.WifiNetwork
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object SnortyLogic {

    const val MAX_WARDRIVE_LOG_BUFFER = 200
    const val DEFAULT_LAT = 9.9816
    const val DEFAULT_LNG = 76.2999

    val DEFAULT_KNOWN_SMELL_RULES: List<KnownSmellRule> = listOf(
        KnownSmellRule(
            id = "default-gnxs",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "GNXS",
            passwordAction = PasswordAction.MAC_SSID_HYBRID,
            staticPassword = ""
        ),
        KnownSmellRule(
            id = "default-kfon",
            matchType = MatchType.EXACT,
            ssidModifier = "KFON",
            passwordAction = PasswordAction.STATIC,
            staticPassword = "KFON@123"
        )
    )

    val EXTENDED_PRESET_RULES: List<KnownSmellRule> = listOf(
        KnownSmellRule(
            id = "preset-gnxs",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "GNXS",
            passwordAction = PasswordAction.MAC_SSID_HYBRID
        ),
        KnownSmellRule(
            id = "preset-kfon",
            matchType = MatchType.EXACT,
            ssidModifier = "KFON",
            passwordAction = PasswordAction.STATIC,
            staticPassword = "KFON@123"
        ),
        KnownSmellRule(
            id = "preset-tplink",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "TP-LINK",
            passwordAction = PasswordAction.MAC_SSID_HYBRID
        ),
        KnownSmellRule(
            id = "preset-zte",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "ZTE_H201L",
            passwordAction = PasswordAction.MAC_SSID_HYBRID
        ),
        KnownSmellRule(
            id = "preset-excitel",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "EXCITEL_ONT",
            passwordAction = PasswordAction.MAC_SSID_HYBRID
        )
    )

    /**
     * Exact hybrid credential algorithm:
     * Strips colons from BSSID, takes first 6 uppercase hex characters, and
     * appends the last 6 uppercase characters of the trimmed SSID.
     */
    fun buildHybridPassword(mac: String, ssid: String): String {
        val cleanedMac = mac.replace(":", "").trim().uppercase(Locale.US)
        val first6Mac = if (cleanedMac.length >= 6) cleanedMac.take(6) else cleanedMac
        val trimmedSsid = ssid.trim()
        val last6Ssid = if (trimmedSsid.length >= 6) {
            trimmedSsid.takeLast(6).uppercase(Locale.US)
        } else {
            trimmedSsid.uppercase(Locale.US)
        }
        return first6Mac + last6Ssid
    }

    /**
     * Generates the instant-connect passphrase for a matched KnownSmellRule.
     */
    fun generateRulePassword(rule: KnownSmellRule, ssid: String, bssid: String): String {
        return when (rule.passwordAction) {
            PasswordAction.STATIC -> rule.staticPassword
            PasswordAction.MAC_SSID_HYBRID -> buildHybridPassword(bssid, ssid)
            PasswordAction.SEQUENCE_123 -> {
                val compact = ssid.replace(Regex("\\s+"), "")
                if (compact.isNotEmpty()) "$compact@123" else "12345678"
            }
        }
    }

    fun generateRulePassword(rule: KnownSmellRule, network: WifiNetwork): String =
        generateRulePassword(rule, network.ssid, network.bssid)

    /**
     * Matches a Wi-Fi network SSID against Known Smell rules evaluated top-to-bottom.
     */
    fun matchNetworkToRule(ssid: String, rules: List<KnownSmellRule>): KnownSmellRule? {
        val normalized = ssid.trim()
        if (normalized.isEmpty()) return null

        for (rule in rules) {
            val pattern = rule.ssidModifier.trim()
            if (pattern.isEmpty()) continue
            if (rule.matchType == MatchType.EXACT && normalized == pattern) {
                return rule
            }
            if (rule.matchType == MatchType.STARTS_WITH && normalized.startsWith(pattern)) {
                return rule
            }
        }
        return null
    }

    fun matchNetworkToRule(network: WifiNetwork, rules: List<KnownSmellRule>): KnownSmellRule? =
        matchNetworkToRule(network.ssid, rules)

    /**
     * Signal level 0..4 mirroring Android WifiManager.calculateSignalLevel(rssi, 5).
     */
    fun calculateSignalLevel(levelDbm: Int): Int {
        return when {
            levelDbm >= -55 -> 4
            levelDbm >= -67 -> 3
            levelDbm >= -77 -> 2
            levelDbm >= -87 -> 1
            else -> 0
        }
    }

    fun signalToPercent(levelDbm: Int): Int {
        val clamped = max(-100, min(-35, levelDbm))
        return (((clamped + 100) / 65.0) * 100.0).roundToInt()
    }

    fun getSignalQualityLabel(levelDbm: Int): String {
        return when (calculateSignalLevel(levelDbm)) {
            4 -> "Excellent"
            3 -> "Strong"
            2 -> "Fair"
            1 -> "Weak"
            else -> "Marginal"
        }
    }

    fun getFrequencyBand(frequencyMHz: Int): String {
        return when {
            frequencyMHz >= 5925 -> "6 GHz"
            frequencyMHz >= 5000 -> "5 GHz"
            else -> "2.4 GHz"
        }
    }

    fun frequencyToChannel(frequencyMHz: Int): Int {
        return when {
            frequencyMHz == 2484 -> 14
            frequencyMHz in 2412..2472 -> ((frequencyMHz - 2407) / 5.0).roundToInt()
            frequencyMHz in 5180..5885 -> ((frequencyMHz - 5000) / 5.0).roundToInt()
            frequencyMHz in 5955..7115 -> ((frequencyMHz - 5950) / 5.0).roundToInt()
            else -> 0
        }
    }

    /**
     * Converts Android ScanResult.channelWidth enum constants (0..5) to MHz.
     */
    fun channelWidthEnumToMhz(channelWidth: Int): Int {
        return when (channelWidth) {
            0 -> 20
            1 -> 40
            2 -> 80
            3, 4 -> 160
            5 -> 320
            else -> if (channelWidth >= 20) channelWidth else 20
        }
    }

    fun parseSecurityProtocol(capabilities: String): String {
        val upper = capabilities.uppercase(Locale.US)
        return when {
            upper.contains("SAE") || upper.contains("WPA3") -> "WPA3-SAE"
            upper.contains("WPA2") || upper.contains("RSN") -> "WPA2-PSK"
            upper.contains("WPA") -> "WPA-PSK"
            upper.contains("WEP") -> "WEP"
            else -> "Open"
        }
    }

    /**
     * Escapes special characters per the Wi-Fi QR Code specification (\ ; , " :).
     */
    fun escapeWifiQrField(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                '\\', ';', ',', '"', ':' -> {
                    sb.append('\\')
                    sb.append(ch)
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Builds a standard offline Wi-Fi QR payload compatible with Android & iOS cameras.
     * Example: WIFI:T:WPA;S:MyNet;P:secret;;
     */
    fun buildWifiQrPayload(
        ssid: String,
        passphrase: String?,
        capabilities: String,
        isHidden: Boolean = false
    ): String {
        val protocol = parseSecurityProtocol(capabilities)
        val qrType = when {
            protocol == "Open" -> "nopass"
            protocol == "WEP" -> "WEP"
            else -> "WPA"
        }
        val escapedSsid = escapeWifiQrField(ssid)
        val sb = StringBuilder("WIFI:T:").append(qrType).append(";S:").append(escapedSsid).append(';')
        if (qrType != "nopass" && !passphrase.isNullOrEmpty()) {
            sb.append("P:").append(escapeWifiQrField(passphrase)).append(';')
        }
        if (isHidden) {
            sb.append("H:true;")
        }
        sb.append(';')
        return sb.toString()
    }

    fun getCleanMac(mac: String): String =
        mac.replace(":", "").replace("-", "").trim().uppercase(Locale.US)

    fun estimateDistanceMeters(rssi: Int): Pair<Double, String> {
        val p0 = -40.0
        val n = 2.0
        val dist = 10.0.pow((p0 - rssi) / (10.0 * n))
        val roundedDist = (dist * 10.0).roundToInt() / 10.0
        val quality = when {
            dist < 1.0 -> "Very Close (<1m)"
            dist < 3.0 -> "Close (1-3m)"
            dist < 10.0 -> "Moderate (3-10m)"
            dist < 30.0 -> "Far (10-30m)"
            else -> "Very Far (>30m)"
        }
        return roundedDist to quality
    }

    /**
     * Realistic smartphone Wi-Fi scan range model (mixed indoor/residential path loss n=2.8).
     * Clamped to typical phone discovery limits: 3m (same room) .. 40m (edge of scan).
     * Accounts for faster wall attenuation on 5 GHz and 6 GHz compared to 2.4 GHz.
     */
    const val PHONE_MAX_SCAN_RANGE_METERS = 40.0

    fun estimatePhoneRangeMeters(rssiDbm: Int, frequencyMHz: Int = 2437): Double {
        val txAt1m = when {
            frequencyMHz >= 5925 -> -44.0
            frequencyMHz >= 5000 -> -42.0
            else -> -38.0
        }
        val pathLossExponent = 2.8
        val raw = 10.0.pow((txAt1m - rssiDbm) / (10.0 * pathLossExponent))
        val clamped = raw.coerceIn(3.0, PHONE_MAX_SCAN_RANGE_METERS)
        return (clamped * 10.0).roundToInt() / 10.0
    }

    /**
     * Visual RF coverage bubble radius around a placed AP (meters) scaled by RSSI & band.
     */
    fun estimateApCoverageRadiusMeters(rssiDbm: Int, frequencyMHz: Int = 2437): Double {
        val bandFactor = when {
            frequencyMHz >= 5925 -> 0.72
            frequencyMHz >= 5000 -> 0.85
            else -> 1.0
        }
        val strengthNorm = ((rssiDbm + 95).coerceIn(8, 60)) / 60.0
        return ((7.0 + strengthNorm * 13.0) * bandFactor).coerceIn(6.0, 20.0)
    }

    fun formatCoordinates(lat: Double, lng: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        return String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(lat), latDir, abs(lng), lngDir)
    }

    private val ouiVendorMap: Map<String, String> = mapOf(
        "D80D17" to "Genexis Fiber",
        "A42B8C" to "Genexis Fiber",
        "C05627" to "Syrotech ONT",
        "74ACB9" to "Ubiquiti UniFi",
        "AC84C6" to "Ubiquiti UniFi",
        "F492BF" to "Ubiquiti UniFi",
        "24A43C" to "Ubiquiti UniFi",
        "3C846A" to "Aruba Networks",
        "909A4A" to "TP-Link / Nokia",
        "E848B8" to "TP-Link Omada",
        "50C7BF" to "TP-Link",
        "B0BE76" to "TP-Link",
        "98DAC4" to "TP-Link",
        "B09575" to "Sercomm / Jio",
        "5CE931" to "ASUS ZenWiFi",
        "18D6C7" to "TP-Link / MikroTik",
        "488F5A" to "MikroTik / Netlink",
        "001A2B" to "Cisco Meraki",
        "001E58" to "D-Link",
        "C83A35" to "Tenda",
        "00E04C" to "Realtek",
        "246F28" to "Espressif",
        "30AEA4" to "Espressif",
        "7C9EBD" to "Espressif",
        "E45F01" to "Raspberry Pi",
        "B827EB" to "Raspberry Pi",
        "001788" to "Philips Hue",
        "F8E43B" to "ASUSTeK",
        "D84732" to "TP-Link",
        "14CC20" to "TP-Link",
        "EC086B" to "TP-Link",
        "00259C" to "Cisco-Linksys",
        "DC9FDB" to "Ubiquiti",
        "FC4DD4" to "ZTE Corp",
        "84742A" to "ZTE Corp",
        "789684" to "Huawei",
        "E0247F" to "Huawei",
        "88CEFA" to "Huawei"
    )

    fun lookupVendorByBssid(bssid: String): String {
        val clean = getCleanMac(bssid)
        if (clean.length < 6) return "Unknown"
        val prefix = clean.take(6)
        return ouiVendorMap[prefix] ?: "OUI ${prefix.chunked(2).joinToString(":")}"
    }

    fun filterNetworks(
        networks: List<WifiNetwork>,
        rules: List<KnownSmellRule>,
        query: String,
        bandFilter: BandFilter
    ): List<WifiNetwork> {
        val q = query.trim().lowercase(Locale.US)
        val qCleanMac = q.replace(":", "")

        return networks
            .filter { net ->
                val band = getFrequencyBand(net.frequency)
                val bandMatch = when (bandFilter) {
                    BandFilter.ALL -> true
                    BandFilter.BAND_2_4 -> band == "2.4 GHz"
                    BandFilter.BAND_5 -> band == "5 GHz"
                    BandFilter.MATCHED -> matchNetworkToRule(net, rules) != null
                }
                if (!bandMatch) return@filter false

                if (q.isEmpty()) return@filter true
                val displaySsid = (net.ssid.ifBlank { "<Hidden SSID>" }).lowercase(Locale.US)
                displaySsid.contains(q) ||
                    net.bssid.lowercase(Locale.US).contains(q) ||
                    getCleanMac(net.bssid).lowercase(Locale.US).contains(qCleanMac) ||
                    net.vendor.lowercase(Locale.US).contains(q) ||
                    net.capabilities.lowercase(Locale.US).contains(q)
            }
            .sortedWith { a, b ->
                val aMatched = if (matchNetworkToRule(a, rules) != null) 1 else 0
                val bMatched = if (matchNetworkToRule(b, rules) != null) 1 else 0
                if (aMatched != bMatched) {
                    bMatched.compareTo(aMatched)
                } else {
                    b.level.compareTo(a.level)
                }
            }
    }

    /**
     * Merges a new Wardrive scan batch into [existing] without stacking duplicate BSSIDs.
     * Existing entries are updated in place with the latest timestamp/signal/GPS fix,
     * an incremented [WardriveLog.seenCount], and the strongest [WardriveLog.peakLevel].
     */
    fun appendWardriveLogs(
        existing: List<WardriveLog>,
        newBatch: List<WardriveLog>,
        maxCap: Int = MAX_WARDRIVE_LOG_BUFFER
    ): List<WardriveLog> {
        val byBssid = LinkedHashMap<String, WardriveLog>()

        // Process incoming items first so the freshest sightings stay at the top.
        val existingByBssid = existing.associateBy { it.bssid.trim().uppercase(Locale.US) }

        for (incoming in newBatch) {
            val key = incoming.bssid.trim().uppercase(Locale.US)
            if (key.isEmpty()) continue
            val current = byBssid[key] ?: existingByBssid[key]
            byBssid[key] = if (current == null) {
                incoming.copy(
                    bssid = key,
                    seenCount = incoming.seenCount.coerceAtLeast(1),
                    peakLevel = incoming.peakLevel
                )
            } else {
                val hasBetterFix = incoming.lat != 0.0 && incoming.lng != 0.0 &&
                    (incoming.lat != DEFAULT_LAT || incoming.lng != DEFAULT_LNG ||
                        (current.lat == DEFAULT_LAT && current.lng == DEFAULT_LNG))
                current.copy(
                    id = current.id,
                    ssid = incoming.ssid.ifBlank { current.ssid },
                    bssid = key,
                    level = incoming.level,
                    frequency = incoming.frequency,
                    capabilities = incoming.capabilities.ifBlank { current.capabilities },
                    timestamp = incoming.timestamp,
                    coords = if (hasBetterFix) incoming.coords else current.coords,
                    lat = if (hasBetterFix) incoming.lat else current.lat,
                    lng = if (hasBetterFix) incoming.lng else current.lng,
                    matchedRuleName = incoming.matchedRuleName ?: current.matchedRuleName,
                    seenCount = current.seenCount + 1,
                    peakLevel = max(current.peakLevel, max(current.level, incoming.level))
                )
            }
        }

        // Preserve previously seen APs that were not part of this sweep.
        for (old in existing) {
            val key = old.bssid.trim().uppercase(Locale.US)
            if (key.isNotEmpty() && !byBssid.containsKey(key)) {
                byBssid[key] = old.copy(bssid = key)
            }
        }

        return byBssid.values.take(maxCap)
    }

    fun countUniqueBssids(logs: List<WardriveLog>): Int =
        logs.map { it.bssid.uppercase(Locale.US) }.toSet().size

    fun validateRuleInput(
        ssidModifier: String,
        matchType: MatchType,
        passwordAction: PasswordAction,
        staticPassword: String
    ): String? {
        if (ssidModifier.trim().isEmpty()) {
            return "Enter an SSID pattern to match."
        }
        if (passwordAction == PasswordAction.STATIC && staticPassword.trim().isEmpty()) {
            return "Enter a static passphrase for Static rules."
        }
        return null
    }

    fun exportWardriveLogsCsv(logs: List<WardriveLog>): String {
        val header = "Timestamp,SSID,BSSID,Signal_dBm,Peak_dBm,Seen_Count,Frequency_MHz,Security,Coordinates,Matched_Rule"
        val rows = logs.map { log ->
            val safeSsid = "\"${log.ssid.replace("\"", "\"\"")}\""
            val safeCap = "\"${log.capabilities.replace("\"", "\"\"")}\""
            val safeRule = "\"${(log.matchedRuleName ?: "").replace("\"", "\"\"")}\""
            listOf(
                log.timestamp,
                safeSsid,
                log.bssid,
                log.level.toString(),
                log.peakLevel.toString(),
                log.seenCount.toString(),
                log.frequency.toString(),
                safeCap,
                "\"${log.coords}\"",
                safeRule
            ).joinToString(",")
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    /**
     * Synthesizes ranked heuristic password candidates for inspection inside Snorty Agent / details.
     */
    fun generateHeuristicCandidates(
        bssid: String,
        ssid: String,
        matchedRule: KnownSmellRule? = null
    ): List<PasswordCandidate> {
        val list = mutableListOf<PasswordCandidate>()
        val cleanMac = getCleanMac(bssid)
        val cleanSsid = ssid.trim()

        if (matchedRule != null) {
            val rulePass = generateRulePassword(matchedRule, ssid, bssid)
            if (rulePass.isNotBlank()) {
                list.add(PasswordCandidate(rulePass, "Matched Rule (${matchedRule.ssidModifier})", 98))
            }
        }

        val upperSsid = cleanSsid.uppercase(Locale.US)
        when {
            upperSsid.startsWith("GNXS") -> {
                list.add(PasswordCandidate(buildHybridPassword(bssid, ssid), "GNXS Hybrid", 95))
            }
            upperSsid.startsWith("TP-LINK") || upperSsid.startsWith("TPLINK") -> {
                if (cleanMac.length >= 8) {
                    list.add(PasswordCandidate(cleanMac.takeLast(8), "TP-Link Last 8 MAC", 90))
                }
            }
            upperSsid.startsWith("ZTE") -> {
                if (cleanMac.length >= 8) {
                    list.add(PasswordCandidate(cleanMac.takeLast(8), "ZTE Last 8 MAC", 88))
                }
                list.add(PasswordCandidate("ZTE@123", "ZTE Default", 80))
            }
            upperSsid.startsWith("KFON") -> {
                list.add(PasswordCandidate("KFON@123", "KFON Default", 94))
            }
            upperSsid.startsWith("AIRTEL") -> {
                list.add(PasswordCandidate("airtel@123", "Airtel Standard", 78))
            }
            upperSsid.startsWith("JIO") -> {
                list.add(PasswordCandidate("jiowifi123", "Jio Default", 76))
            }
        }

        if (cleanMac.length == 12) {
            list.add(PasswordCandidate(cleanMac, "Clean MAC (Upper)", 82))
            list.add(PasswordCandidate(cleanMac.lowercase(Locale.US), "Clean MAC (Lower)", 80))
            list.add(PasswordCandidate(cleanMac.takeLast(8), "Last 8 MAC", 76))
        }

        if (cleanSsid.isNotBlank() && cleanSsid != "<Hidden SSID>") {
            list.add(PasswordCandidate("${cleanSsid.replace(" ", "")}@123", "SSID + @123", 74))
            list.add(PasswordCandidate("${cleanSsid.replace(" ", "")}123", "SSID + 123", 70))
        }

        return list
            .groupBy { it.password }
            .map { (_, group) -> group.maxBy { it.confidence } }
            .sortedByDescending { it.confidence }
    }

    fun mutateCustomSeed(seed: String, bssid: String): List<PasswordCandidate> {
        val trimmed = seed.trim()
        if (trimmed.isBlank()) return emptyList()

        val cleanMac = getCleanMac(bssid)
        val last4 = if (cleanMac.length >= 4) cleanMac.takeLast(4) else ""
        val cap = trimmed.replaceFirstChar { it.uppercaseChar() }

        return buildList {
            add(PasswordCandidate("${trimmed}@123", "Clue + @123", 89))
            add(PasswordCandidate("${trimmed}123", "Clue + 123", 87))
            add(PasswordCandidate("${trimmed}1234", "Clue + 1234", 84))
            add(PasswordCandidate("${trimmed}@2026", "Clue + @2026", 82))
            if (last4.isNotEmpty()) {
                add(PasswordCandidate("${trimmed}$last4", "Clue + MAC Last 4", 86))
                add(PasswordCandidate("${trimmed}@$last4", "Clue + @ + Last 4", 84))
            }
            if (cap != trimmed) {
                add(PasswordCandidate("${cap}@123", "Capitalized + @123", 88))
            }
        }.distinctBy { it.password }
    }
}

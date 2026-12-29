package com.example.snorty.data

import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.WifiNetwork
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.Locale

const val SNORTY_BUNDLE_MAGIC = "SNORTY_NET_BUNDLE"
const val SNORTY_BUNDLE_VERSION = 1

@Serializable
data class SnortyBundleNetwork(
    val ssid: String,
    val bssid: String,
    val capabilities: String = "[ESS]",
    val level: Int = -75,
    val frequency: Int = 2437,
    val channelWidth: Int = 20,
    val vendor: String = "Unknown",
    val timestamp: Long = 0L,
    val lat: Double = SnortyLogic.DEFAULT_LAT,
    val lng: Double = SnortyLogic.DEFAULT_LNG,
    val inRange: Boolean = false,
    val savedPassphrase: String? = null,
    val isSavedProfile: Boolean = false,
    val autoConnect: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCOVERED,
    val notes: String = ""
)

@Serializable
data class SnortyBundlePayload(
    val networks: List<SnortyBundleNetwork>,
    val rules: List<KnownSmellRule>
)

@Serializable
data class SnortyBundleStats(
    val networkCount: Int,
    val savedProfileCount: Int,
    val ruleCount: Int
)

@Serializable
data class SnortyBundleFile(
    val magic: String = SNORTY_BUNDLE_MAGIC,
    val version: Int = SNORTY_BUNDLE_VERSION,
    val exportedAt: String,
    val checksum: String,
    val stats: SnortyBundleStats,
    val payload: SnortyBundlePayload
)

data class ParsedSnortyBundle(
    val magic: String,
    val version: Int,
    val exportedAt: String,
    val checksum: String,
    val stats: SnortyBundleStats,
    val networks: List<WifiNetwork>,
    val rules: List<KnownSmellRule>
)

sealed class ParseBundleResult {
    data class Ok(val bundle: ParsedSnortyBundle) : ParseBundleResult()
    data class Error(val error: String) : ParseBundleResult()
}

data class NetworkMergeResult(
    val merged: List<WifiNetwork>,
    val addedCount: Int,
    val updatedCount: Int
)

data class RuleMergeResult(
    val merged: List<KnownSmellRule>,
    val addedCount: Int
)

object SnortyBundleCodec {

    @OptIn(ExperimentalSerializationApi::class)
    private val compactJson = Json {
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    @OptIn(ExperimentalSerializationApi::class)
    private val prettyJson = Json {
        encodeDefaults = true
        explicitNulls = true
        prettyPrint = true
        prettyPrintIndent = "  "
        ignoreUnknownKeys = true
    }

    /**
     * Deterministic FNV-1a 32-bit lowercase hex checksum matching web `computeBundleChecksum`.
     */
    fun computeBundleChecksum(serializedPayload: String): String {
        var hash: Int = 0x811c9dc5.toInt()
        for (i in serializedPayload.indices) {
            hash = hash xor serializedPayload[i].code
            hash *= 0x01000193
        }
        val unsigned = hash.toLong() and 0xFFFFFFFFL
        return unsigned.toString(16).padStart(8, '0')
    }

    fun serializeSnortyBundle(
        networks: List<WifiNetwork>,
        rules: List<KnownSmellRule>,
        exportedAtIso: String = Instant.now().toString()
    ): String {
        val payload = SnortyBundlePayload(
            networks = networks.map { n ->
                SnortyBundleNetwork(
                    ssid = n.ssid,
                    bssid = n.bssid.trim().uppercase(Locale.US),
                    capabilities = n.capabilities,
                    level = n.level,
                    frequency = n.frequency,
                    channelWidth = n.channelWidth,
                    vendor = n.vendor,
                    timestamp = n.timestamp,
                    lat = n.lat,
                    lng = n.lng,
                    inRange = n.inRange,
                    savedPassphrase = n.savedPassphrase,
                    isSavedProfile = n.isSavedProfile,
                    autoConnect = n.autoConnect,
                    connectionStatus = n.connectionStatus,
                    notes = n.notes
                )
            },
            rules = rules.map { r ->
                KnownSmellRule(
                    id = r.id,
                    matchType = r.matchType,
                    ssidModifier = r.ssidModifier,
                    passwordAction = r.passwordAction,
                    staticPassword = r.staticPassword
                )
            }
        )

        val canonicalPayload = compactJson.encodeToString(payload)
        val checksum = computeBundleChecksum(canonicalPayload)

        val bundle = SnortyBundleFile(
            magic = SNORTY_BUNDLE_MAGIC,
            version = SNORTY_BUNDLE_VERSION,
            exportedAt = exportedAtIso,
            checksum = checksum,
            stats = SnortyBundleStats(
                networkCount = payload.networks.size,
                savedProfileCount = payload.networks.count { it.isSavedProfile },
                ruleCount = payload.rules.size
            ),
            payload = payload
        )

        return prettyJson.encodeToString(bundle)
    }

    fun parseSnortyBundle(rawText: String): ParseBundleResult {
        if (rawText.isBlank()) {
            return ParseBundleResult.Error("Empty file content.")
        }

        val rootElement: JsonElement = try {
            compactJson.parseToJsonElement(rawText)
        } catch (_: Exception) {
            return ParseBundleResult.Error("File is not valid .snorty JSON format.")
        }

        val rootObj: JsonObject = try {
            rootElement.jsonObject
        } catch (_: Exception) {
            return ParseBundleResult.Error("Invalid .snorty bundle structure.")
        }

        val magic = rootObj["magic"]?.jsonPrimitive?.content
        if (magic != SNORTY_BUNDLE_MAGIC) {
            return ParseBundleResult.Error("Unsupported file header. Expected $SNORTY_BUNDLE_MAGIC.")
        }

        val version = rootObj["version"]?.jsonPrimitive?.intOrNull
        if (version != SNORTY_BUNDLE_VERSION) {
            return ParseBundleResult.Error("Unsupported .snorty bundle version (${rootObj["version"]}).")
        }

        val payloadEl = rootObj["payload"]
            ?: return ParseBundleResult.Error("Missing payload in .snorty bundle.")

        val payloadObj = try {
            payloadEl.jsonObject
        } catch (_: Exception) {
            return ParseBundleResult.Error("Missing payload in .snorty bundle.")
        }

        if (payloadObj["networks"] == null || payloadObj["rules"] == null) {
            return ParseBundleResult.Error("Bundle payload must contain networks and rules arrays.")
        }

        // Verify FNV-1a checksum against canonical JSON.stringify(payload)
        val canonicalPayload = compactJson.encodeToString(JsonElement.serializer(), payloadEl)
        val expectedChecksum = computeBundleChecksum(canonicalPayload)
        val checksum = rootObj["checksum"]?.jsonPrimitive?.content
        if (checksum == null || checksum != expectedChecksum) {
            return ParseBundleResult.Error(
                "Integrity check failed — this .snorty file appears modified or corrupted."
            )
        }

        val parsedPayload = try {
            compactJson.decodeFromJsonElement(SnortyBundlePayload.serializer(), payloadEl)
        } catch (_: Exception) {
            return ParseBundleResult.Error("Bundle payload contains malformed entries.")
        }

        val validNetworks = parsedPayload.networks.mapNotNull { item ->
            val bssid = item.bssid.trim().uppercase(Locale.US)
            if (bssid.isEmpty()) return@mapNotNull null
            WifiNetwork(
                ssid = item.ssid.take(128),
                bssid = bssid,
                capabilities = item.capabilities.ifBlank { "[ESS]" },
                level = item.level,
                frequency = if (item.frequency > 0) item.frequency else 2437,
                channelWidth = if (item.channelWidth > 0) item.channelWidth else 20,
                vendor = item.vendor.ifBlank { SnortyLogic.lookupVendorByBssid(bssid) },
                timestamp = if (item.timestamp > 0L) item.timestamp else System.currentTimeMillis(),
                lat = if (item.lat.isFinite()) item.lat else SnortyLogic.DEFAULT_LAT,
                lng = if (item.lng.isFinite()) item.lng else SnortyLogic.DEFAULT_LNG,
                inRange = item.inRange,
                savedPassphrase = item.savedPassphrase,
                isSavedProfile = item.isSavedProfile,
                autoConnect = item.autoConnect,
                connectionStatus = item.connectionStatus,
                notes = item.notes
            )
        }

        val validRules = parsedPayload.rules.mapIndexedNotNull { idx, r ->
            val modifier = r.ssidModifier.trim()
            if (modifier.isEmpty()) return@mapIndexedNotNull null
            KnownSmellRule(
                id = r.id.ifBlank { "imported-${idx + 1}" },
                matchType = r.matchType,
                ssidModifier = modifier,
                passwordAction = r.passwordAction,
                staticPassword = r.staticPassword
            )
        }

        val exportedAt = rootObj["exportedAt"]?.jsonPrimitive?.content ?: Instant.now().toString()

        return ParseBundleResult.Ok(
            ParsedSnortyBundle(
                magic = SNORTY_BUNDLE_MAGIC,
                version = SNORTY_BUNDLE_VERSION,
                exportedAt = exportedAt,
                checksum = checksum,
                stats = SnortyBundleStats(
                    networkCount = validNetworks.size,
                    savedProfileCount = validNetworks.count { it.isSavedProfile },
                    ruleCount = validRules.size
                ),
                networks = validNetworks,
                rules = validRules
            )
        )
    }

    /**
     * Merges imported `.snorty` networks with existing networks by normalized uppercase BSSID,
     * preferring saved credentials and preserving existing local notes when incoming notes are empty.
     */
    fun mergeImportedNetworks(
        existing: List<WifiNetwork>,
        incoming: List<WifiNetwork>
    ): NetworkMergeResult {
        val byBssid = LinkedHashMap<String, WifiNetwork>()
        for (net in existing) {
            byBssid[net.bssid.trim().uppercase(Locale.US)] = net
        }

        var addedCount = 0
        var updatedCount = 0

        for (imp in incoming) {
            val key = imp.bssid.trim().uppercase(Locale.US)
            if (key.isEmpty()) continue
            val prev = byBssid[key]
            if (prev == null) {
                byBssid[key] = imp.copy(bssid = key)
                addedCount += 1
            } else {
                byBssid[key] = prev.copy(
                    ssid = imp.ssid.ifBlank { prev.ssid },
                    bssid = key,
                    dbId = prev.dbId ?: imp.dbId,
                    capabilities = imp.capabilities.ifBlank { prev.capabilities },
                    level = imp.level,
                    frequency = imp.frequency,
                    channelWidth = imp.channelWidth,
                    vendor = imp.vendor.ifBlank { prev.vendor },
                    timestamp = maxOf(prev.timestamp, imp.timestamp),
                    lat = imp.lat,
                    lng = imp.lng,
                    savedPassphrase = imp.savedPassphrase ?: prev.savedPassphrase,
                    isSavedProfile = imp.isSavedProfile || prev.isSavedProfile,
                    autoConnect = imp.autoConnect || prev.autoConnect,
                    connectionStatus = if (imp.connectionStatus != ConnectionStatus.DISCOVERED) {
                        imp.connectionStatus
                    } else {
                        prev.connectionStatus
                    },
                    notes = imp.notes.ifBlank { prev.notes },
                    inRange = prev.inRange || imp.inRange
                )
                updatedCount += 1
            }
        }

        return NetworkMergeResult(
            merged = byBssid.values.toList(),
            addedCount = addedCount,
            updatedCount = updatedCount
        )
    }

    /**
     * Merges imported Known Smell rules without duplicating identical rule definitions.
     */
    fun mergeImportedRules(
        existing: List<KnownSmellRule>,
        incoming: List<KnownSmellRule>
    ): RuleMergeResult {
        fun sig(r: KnownSmellRule): String =
            "${r.matchType}|${r.ssidModifier.trim().lowercase(Locale.US)}|${r.passwordAction}"

        val seen = existing.map(::sig).toMutableSet()
        val merged = existing.toMutableList()
        var addedCount = 0

        for (rule in incoming) {
            val s = sig(rule)
            if (seen.add(s)) {
                merged.add(rule)
                addedCount += 1
            }
        }

        return RuleMergeResult(merged = merged, addedCount = addedCount)
    }
}

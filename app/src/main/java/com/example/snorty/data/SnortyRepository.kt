package com.example.snorty.data

import android.content.Context
import com.example.snorty.data.crypto.KeystoreCipher
import com.example.snorty.data.db.KnownSmellRuleEntity
import com.example.snorty.data.db.ScannedNetworkEntity
import com.example.snorty.data.db.SnortyDatabase
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.WifiNetwork
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

class SnortyRepository(private val context: Context) {

    private val db = SnortyDatabase.getInstance(context)
    private val networkDao = db.scannedNetworkDao()
    private val ruleDao = db.knownSmellRuleDao()

    val networksFlow: Flow<List<WifiNetwork>> = networkDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val rulesFlow: Flow<List<KnownSmellRule>> = ruleDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        val prefs = context.getSharedPreferences("snorty_migration_v3", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("rules_seeded", false)) {
            val existing = ruleDao.getAll()
            if (existing.isEmpty()) {
                val migrated = readLegacyRules() ?: SnortyLogic.DEFAULT_KNOWN_SMELL_RULES
                ruleDao.insertAll(migrated.map { it.toEntity() })
            }
            prefs.edit().putBoolean("rules_seeded", true).apply()
        }
    }

    private val legacyJson = Json { ignoreUnknownKeys = true }

    private fun readLegacyRules(): List<KnownSmellRule>? {
        return try {
            val legacyPrefs = context.getSharedPreferences("known_smells_v2", Context.MODE_PRIVATE)
            val json = legacyPrefs.getString("rules", null) ?: return null
            val list = legacyJson.decodeFromString<List<LegacyRule>>(json)
            list.map {
                KnownSmellRule(
                    id = it.id,
                    matchType = MatchType.valueOf(it.matchType),
                    ssidModifier = it.ssidModifier,
                    passwordAction = PasswordAction.valueOf(it.passwordAction),
                    staticPassword = it.staticPassword
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    @Serializable
    private data class LegacyRule(
        val id: String,
        val matchType: String,
        val ssidModifier: String,
        val passwordAction: String,
        val staticPassword: String
    )

    suspend fun getAllNetworksOnce(): List<WifiNetwork> =
        networkDao.getAll().map { it.toDomain() }

    suspend fun getAllRulesOnce(): List<KnownSmellRule> =
        ruleDao.getAll().map { it.toDomain() }

    /**
     * Merges a live Wi-Fi scan batch into Room, preserving saved passphrases,
     * pre-staged offline flags, and location notes, while marking unseen APs out of range.
     */
    suspend fun ingestScanResults(
        scanned: List<WifiNetwork>,
        rules: List<KnownSmellRule>
    ): List<WifiNetwork> {
        val existingByBssid = networkDao.getAll().associateBy { it.bssid.uppercase(Locale.US) }
        val activeBssids = mutableListOf<String>()
        val toUpsert = mutableListOf<ScannedNetworkEntity>()

        for (item in scanned) {
            val bssid = item.bssid.trim().uppercase(Locale.US)
            if (bssid.isEmpty()) continue
            activeBssids.add(bssid)
            val prev = existingByBssid[bssid]
            val matched = SnortyLogic.matchNetworkToRule(item.ssid, rules)

            val resolvedStatus = when {
                prev?.connectionStatus == ConnectionStatus.CONNECTED.name.lowercase(Locale.US) ->
                    ConnectionStatus.CONNECTED.name.lowercase(Locale.US)
                prev?.connectionStatus == ConnectionStatus.STAGED_OFFLINE.name.lowercase(Locale.US) &&
                    prev.autoConnect ->
                    ConnectionStatus.DISCOVERED.name.lowercase(Locale.US)
                else -> prev?.connectionStatus ?: ConnectionStatus.DISCOVERED.name.lowercase(Locale.US)
            }

            toUpsert.add(
                ScannedNetworkEntity(
                    id = prev?.id ?: 0L,
                    ssid = item.ssid.ifBlank { prev?.ssid ?: "" },
                    bssid = bssid,
                    capabilities = item.capabilities,
                    level = item.level,
                    frequency = item.frequency,
                    channelWidth = item.channelWidth,
                    vendor = item.vendor.ifBlank { prev?.vendor ?: SnortyLogic.lookupVendorByBssid(bssid) },
                    lat = if (item.lat != 0.0) item.lat else prev?.lat ?: SnortyLogic.DEFAULT_LAT,
                    lng = if (item.lng != 0.0) item.lng else prev?.lng ?: SnortyLogic.DEFAULT_LNG,
                    matchedRuleName = matched?.ssidModifier,
                    savedPassphrase = prev?.savedPassphrase,
                    isSavedProfile = prev?.isSavedProfile ?: false,
                    autoConnect = prev?.autoConnect ?: false,
                    inRange = true,
                    connectionStatus = resolvedStatus,
                    notes = prev?.notes ?: "",
                    lastSeenAt = item.timestamp
                )
            )
        }

        if (activeBssids.isEmpty()) {
            networkDao.markAllOutOfRange()
        } else {
            networkDao.markOthersOutOfRange(activeBssids)
        }
        if (toUpsert.isNotEmpty()) {
            networkDao.upsertAll(toUpsert)
        }

        return getAllNetworksOnce()
    }

    suspend fun saveNetworkProfile(network: WifiNetwork): Result<Unit> {
        val bssid = network.bssid.trim().uppercase(Locale.US)
        val existing = networkDao.getByBssid(bssid)
        val rules = getAllRulesOnce()
        val matched = SnortyLogic.matchNetworkToRule(network.ssid, rules)
        val encryptedPass = try {
            KeystoreCipher.encrypt(network.savedPassphrase)
        } catch (e: IllegalStateException) {
            return Result.failure(e)
        }

        networkDao.upsert(
            ScannedNetworkEntity(
                id = existing?.id ?: network.dbId ?: 0L,
                ssid = network.ssid,
                bssid = bssid,
                capabilities = network.capabilities,
                level = network.level,
                frequency = network.frequency,
                channelWidth = network.channelWidth,
                vendor = network.vendor.ifBlank { SnortyLogic.lookupVendorByBssid(bssid) },
                lat = network.lat,
                lng = network.lng,
                matchedRuleName = matched?.ssidModifier,
                savedPassphrase = encryptedPass,
                isSavedProfile = network.isSavedProfile,
                autoConnect = network.autoConnect,
                inRange = network.inRange,
                connectionStatus = network.connectionStatus.toDbString(),
                notes = network.notes,
                lastSeenAt = network.timestamp
            )
        )
        return Result.success(Unit)
    }

    suspend fun markConnected(bssid: String) {
        val norm = bssid.trim().uppercase(Locale.US)
        val target = networkDao.getByBssid(norm) ?: return
        networkDao.clearOtherConnectedStatuses(norm)
        networkDao.upsert(
            target.copy(connectionStatus = ConnectionStatus.CONNECTED.toDbString())
        )
    }

    suspend fun deleteNetwork(bssid: String) {
        networkDao.deleteByBssid(bssid.trim().uppercase(Locale.US))
    }

    suspend fun addRule(rule: KnownSmellRule) {
        ruleDao.insert(rule.toEntity())
    }

    suspend fun deleteRule(ruleId: String) {
        ruleDao.deleteByRuleKey(ruleId)
    }

    suspend fun resetDefaultRules() {
        ruleDao.replaceAll(SnortyLogic.DEFAULT_KNOWN_SMELL_RULES.map { it.toEntity() })
    }

    suspend fun exportSnortyBundleJson(): String {
        val networks = getAllNetworksOnce()
        val rules = getAllRulesOnce()
        return SnortyBundleCodec.serializeSnortyBundle(networks, rules)
    }

    /**
     * Merges cloud-synced networks and rules into Room, encrypting pulled passphrases
     * via AndroidKeyStore (fail-closed) and preserving existing local notes when incoming is blank.
     */
    suspend fun mergeCloudSnapshot(
        incomingNetworks: List<WifiNetwork>,
        incomingRules: List<KnownSmellRule>
    ): Result<Pair<Int, Int>> {
        val existingNets = getAllNetworksOnce()
        val netMerge = SnortyBundleCodec.mergeImportedNetworks(existingNets, incomingNetworks)
        val existingRules = getAllRulesOnce()
        val ruleMerge = SnortyBundleCodec.mergeImportedRules(existingRules, incomingRules)

        val rulesForMatch = ruleMerge.merged
        val entities = try {
            netMerge.merged.map { net ->
                val bssid = net.bssid.trim().uppercase(Locale.US)
                val existing = networkDao.getByBssid(bssid)
                val matched = SnortyLogic.matchNetworkToRule(net.ssid, rulesForMatch)
                ScannedNetworkEntity(
                    id = existing?.id ?: net.dbId ?: 0L,
                    ssid = net.ssid,
                    bssid = bssid,
                    capabilities = net.capabilities,
                    level = net.level,
                    frequency = net.frequency,
                    channelWidth = net.channelWidth,
                    vendor = net.vendor,
                    lat = net.lat,
                    lng = net.lng,
                    matchedRuleName = matched?.ssidModifier,
                    savedPassphrase = KeystoreCipher.encrypt(net.savedPassphrase),
                    isSavedProfile = net.isSavedProfile,
                    autoConnect = net.autoConnect,
                    inRange = net.inRange,
                    connectionStatus = net.connectionStatus.toDbString(),
                    notes = net.notes,
                    lastSeenAt = net.timestamp
                )
            }
        } catch (e: IllegalStateException) {
            return Result.failure(e)
        }

        if (entities.isNotEmpty()) {
            networkDao.upsertAll(entities)
        }
        if (ruleMerge.merged.isNotEmpty()) {
            ruleDao.replaceAll(ruleMerge.merged.map { it.toEntity() })
        }
        return Result.success(netMerge.addedCount to ruleMerge.addedCount)
    }

    suspend fun importSnortyBundleJson(rawText: String): ImportBundleOutcome {
        return when (val parsed = SnortyBundleCodec.parseSnortyBundle(rawText)) {
            is ParseBundleResult.Error -> ImportBundleOutcome(ok = false, message = parsed.error)
            is ParseBundleResult.Ok -> {
                val existingNets = getAllNetworksOnce()
                val netMerge = SnortyBundleCodec.mergeImportedNetworks(
                    existingNets,
                    parsed.bundle.networks
                )
                val existingRules = getAllRulesOnce()
                val ruleMerge = SnortyBundleCodec.mergeImportedRules(
                    existingRules,
                    parsed.bundle.rules
                )

                val rulesForMatch = ruleMerge.merged
                val entities = try {
                    netMerge.merged.map { net ->
                        val bssid = net.bssid.trim().uppercase(Locale.US)
                        val existing = networkDao.getByBssid(bssid)
                        val matched = SnortyLogic.matchNetworkToRule(net.ssid, rulesForMatch)
                        ScannedNetworkEntity(
                            id = existing?.id ?: net.dbId ?: 0L,
                            ssid = net.ssid,
                            bssid = bssid,
                            capabilities = net.capabilities,
                            level = net.level,
                            frequency = net.frequency,
                            channelWidth = net.channelWidth,
                            vendor = net.vendor,
                            lat = net.lat,
                            lng = net.lng,
                            matchedRuleName = matched?.ssidModifier,
                            savedPassphrase = KeystoreCipher.encrypt(net.savedPassphrase),
                            isSavedProfile = net.isSavedProfile,
                            autoConnect = net.autoConnect,
                            inRange = net.inRange,
                            connectionStatus = net.connectionStatus.toDbString(),
                            notes = net.notes,
                            lastSeenAt = net.timestamp
                        )
                    }
                } catch (e: IllegalStateException) {
                    return ImportBundleOutcome(
                        ok = false,
                        message = "Import aborted: ${e.message ?: "Keystore encryption unavailable."}"
                    )
                }
                if (entities.isNotEmpty()) {
                    networkDao.upsertAll(entities)
                }
                ruleDao.replaceAll(ruleMerge.merged.map { it.toEntity() })

                ImportBundleOutcome(
                    ok = true,
                    message = "Imported .snorty bundle (checksum ${parsed.bundle.checksum}): " +
                        "${netMerge.addedCount} new APs, ${netMerge.updatedCount} updated, " +
                        "${ruleMerge.addedCount} new rules."
                )
            }
        }
    }

    private fun ScannedNetworkEntity.toDomain(): WifiNetwork {
        val status = when (connectionStatus) {
            "staged_offline" -> ConnectionStatus.STAGED_OFFLINE
            "connected" -> ConnectionStatus.CONNECTED
            else -> ConnectionStatus.DISCOVERED
        }
        return WifiNetwork(
            dbId = id,
            ssid = ssid,
            bssid = bssid,
            capabilities = capabilities,
            level = level,
            frequency = frequency,
            channelWidth = channelWidth,
            vendor = vendor,
            timestamp = lastSeenAt,
            lat = lat,
            lng = lng,
            inRange = inRange,
            savedPassphrase = KeystoreCipher.decrypt(savedPassphrase),
            isSavedProfile = isSavedProfile,
            autoConnect = autoConnect,
            connectionStatus = status,
            notes = notes
        )
    }

    private fun KnownSmellRuleEntity.toDomain(): KnownSmellRule {
        val mt = try {
            MatchType.valueOf(matchType)
        } catch (_: Exception) {
            MatchType.STARTS_WITH
        }
        val pa = try {
            PasswordAction.valueOf(passwordAction)
        } catch (_: Exception) {
            PasswordAction.STATIC
        }
        return KnownSmellRule(
            id = ruleKey,
            matchType = mt,
            ssidModifier = ssidModifier,
            passwordAction = pa,
            staticPassword = staticPassword
        )
    }

    private fun KnownSmellRule.toEntity(): KnownSmellRuleEntity =
        KnownSmellRuleEntity(
            ruleKey = id,
            matchType = matchType.name,
            ssidModifier = ssidModifier,
            passwordAction = passwordAction.name,
            staticPassword = staticPassword
        )

    private fun ConnectionStatus.toDbString(): String = when (this) {
        ConnectionStatus.DISCOVERED -> "discovered"
        ConnectionStatus.STAGED_OFFLINE -> "staged_offline"
        ConnectionStatus.CONNECTED -> "connected"
    }
}

data class ImportBundleOutcome(
    val ok: Boolean,
    val message: String
)

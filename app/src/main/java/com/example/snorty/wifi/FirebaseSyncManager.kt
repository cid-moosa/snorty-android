package com.example.snorty.wifi

import android.content.Context
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.WifiNetwork
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class CloudSyncSnapshot(
    val networks: List<WifiNetwork>,
    val rules: List<KnownSmellRule>
)

/**
 * Real cross-device sync backed by Cloud Firestore, strictly scoped under `users/{uid}/...`
 * (matching `firestore.rules`). Automatically no-ops when `google-services.json` is not present.
 */
class FirebaseSyncManager(private val context: Context) {

    fun isFirebaseConfigured(): Boolean {
        return try {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun currentUidOrNull(): String? {
        if (!isFirebaseConfigured()) return null
        return try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (_: Throwable) {
            null
        }
    }

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!isFirebaseConfigured()) return null
        return try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private fun bssidDocId(bssid: String): String =
        SnortyLogic.getCleanMac(bssid).ifBlank { bssid.replace(Regex("[^A-Za-z0-9_-]"), "") }

    private fun safeRuleDocId(ruleId: String): String =
        ruleId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80).ifBlank { "rule" }

    suspend fun upsertUserProfile(displayName: String?, operatorAlias: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Not signed in to Firebase."))
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            val payload = hashMapOf<String, Any?>(
                "uid" to uid,
                "displayName" to displayName?.take(80),
                "operatorAlias" to operatorAlias.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushNetwork(network: WifiNetwork): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val db = firestoreOrNull() ?: return Result.success(Unit)
        val docId = bssidDocId(network.bssid)
        if (docId.length < 6) return Result.success(Unit)
        return try {
            db.collection("users").document(uid)
                .collection("networks").document(docId)
                .set(network.toFirestoreMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteNetwork(bssid: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val db = firestoreOrNull() ?: return Result.success(Unit)
        val docId = bssidDocId(bssid)
        if (docId.length < 6) return Result.success(Unit)
        return try {
            db.collection("users").document(uid)
                .collection("networks").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushRule(rule: KnownSmellRule): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val db = firestoreOrNull() ?: return Result.success(Unit)
        return try {
            db.collection("users").document(uid)
                .collection("rules").document(safeRuleDocId(rule.id))
                .set(rule.toFirestoreMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRule(ruleId: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.success(Unit)
        val db = firestoreOrNull() ?: return Result.success(Unit)
        return try {
            db.collection("users").document(uid)
                .collection("rules").document(safeRuleDocId(ruleId))
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullSnapshot(): Result<CloudSyncSnapshot> {
        val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Not signed in to Firebase."))
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            val userRef = db.collection("users").document(uid)
            val netSnap = userRef.collection("networks").get().await()
            val ruleSnap = userRef.collection("rules").get().await()

            val networks = netSnap.documents.mapNotNull { doc ->
                val bssid = (doc.getString("bssid") ?: return@mapNotNull null).trim().uppercase(Locale.US)
                val statusStr = doc.getString("connectionStatus") ?: "discovered"
                val status = when (statusStr) {
                    "staged_offline" -> ConnectionStatus.STAGED_OFFLINE
                    "connected" -> ConnectionStatus.CONNECTED
                    else -> ConnectionStatus.DISCOVERED
                }
                WifiNetwork(
                    ssid = doc.getString("ssid").orEmpty().take(128),
                    bssid = bssid,
                    capabilities = doc.getString("capabilities").orEmpty().ifBlank { "[ESS]" },
                    level = (doc.getLong("level") ?: -75L).toInt().coerceIn(-130, 0),
                    frequency = (doc.getLong("frequency") ?: 2437L).toInt().coerceIn(2000, 7200),
                    channelWidth = (doc.getLong("channelWidth") ?: 20L).toInt().coerceIn(20, 320),
                    vendor = doc.getString("vendor").orEmpty().ifBlank { SnortyLogic.lookupVendorByBssid(bssid) },
                    timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                    lat = (doc.getDouble("lat") ?: SnortyLogic.DEFAULT_LAT).coerceIn(-90.0, 90.0),
                    lng = (doc.getDouble("lng") ?: SnortyLogic.DEFAULT_LNG).coerceIn(-180.0, 180.0),
                    inRange = false,
                    savedPassphrase = doc.getString("savedPassphrase"),
                    isSavedProfile = doc.getBoolean("isSavedProfile") ?: false,
                    autoConnect = doc.getBoolean("autoConnect") ?: false,
                    connectionStatus = status,
                    notes = doc.getString("notes").orEmpty().take(500)
                )
            }

            val rules = ruleSnap.documents.mapNotNull { doc ->
                val modifier = doc.getString("ssidModifier")?.trim().orEmpty()
                if (modifier.isEmpty()) return@mapNotNull null
                val matchType = try {
                    MatchType.valueOf(doc.getString("matchType") ?: MatchType.STARTS_WITH.name)
                } catch (_: IllegalArgumentException) {
                    MatchType.STARTS_WITH
                }
                val action = try {
                    PasswordAction.valueOf(doc.getString("passwordAction") ?: PasswordAction.STATIC.name)
                } catch (_: IllegalArgumentException) {
                    PasswordAction.STATIC
                }
                KnownSmellRule(
                    id = doc.getString("id")?.take(80).orEmpty().ifBlank { doc.id },
                    matchType = matchType,
                    ssidModifier = modifier.take(80),
                    passwordAction = action,
                    staticPassword = doc.getString("staticPassword").orEmpty().take(128)
                )
            }

            Result.success(CloudSyncSnapshot(networks = networks, rules = rules))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushAll(
        savedNetworks: List<WifiNetwork>,
        rules: List<KnownSmellRule>
    ): Result<Int> {
        val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Not signed in to Firebase."))
        val db = firestoreOrNull() ?: return Result.failure(IllegalStateException("Firebase not configured."))
        return try {
            val userRef = db.collection("users").document(uid)
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any?>>>()
            savedNetworks.forEach { net ->
                val docId = bssidDocId(net.bssid)
                if (docId.length >= 6) {
                    ops.add(userRef.collection("networks").document(docId) to net.toFirestoreMap(uid))
                }
            }
            rules.forEach { rule ->
                ops.add(userRef.collection("rules").document(safeRuleDocId(rule.id)) to rule.toFirestoreMap(uid))
            }
            // Commit in chunks safely below Firestore's 500-op batch limit
            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit().await()
            }
            Result.success(savedNetworks.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun WifiNetwork.toFirestoreMap(uid: String): Map<String, Any?> {
        val statusStr = when (connectionStatus) {
            ConnectionStatus.DISCOVERED -> "discovered"
            ConnectionStatus.STAGED_OFFLINE -> "staged_offline"
            ConnectionStatus.CONNECTED -> "connected"
        }
        return hashMapOf(
            "uid" to uid,
            "ssid" to ssid.take(128),
            "bssid" to bssid.trim().uppercase(Locale.US).take(32),
            "capabilities" to capabilities.take(256),
            "level" to level.coerceIn(-130, 0),
            "frequency" to frequency.coerceIn(2000, 7200),
            "channelWidth" to channelWidth.coerceIn(20, 320),
            "vendor" to vendor.take(120),
            "timestamp" to timestamp.coerceAtLeast(0L),
            "lat" to lat.coerceIn(-90.0, 90.0),
            "lng" to lng.coerceIn(-180.0, 180.0),
            "savedPassphrase" to savedPassphrase?.take(256),
            "isSavedProfile" to isSavedProfile,
            "autoConnect" to autoConnect,
            "connectionStatus" to statusStr,
            "notes" to notes.take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun KnownSmellRule.toFirestoreMap(uid: String): Map<String, Any?> = hashMapOf(
        "uid" to uid,
        "id" to id.take(80),
        "matchType" to matchType.name,
        "ssidModifier" to ssidModifier.trim().take(80),
        "passwordAction" to passwordAction.name,
        "staticPassword" to staticPassword.take(128),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

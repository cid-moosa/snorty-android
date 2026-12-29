package com.example.snorty.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "scanned_networks",
    indices = [Index(value = ["bssid"], unique = true)]
)
data class ScannedNetworkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ssid: String,
    val bssid: String,
    val capabilities: String,
    val level: Int,
    val frequency: Int,
    val channelWidth: Int,
    val vendor: String,
    val lat: Double,
    val lng: Double,
    val matchedRuleName: String?,
    val savedPassphrase: String?,
    val isSavedProfile: Boolean,
    val autoConnect: Boolean,
    val inRange: Boolean,
    val connectionStatus: String,
    val notes: String,
    val lastSeenAt: Long
)

@Entity(
    tableName = "known_smell_rules",
    indices = [Index(value = ["ruleKey"], unique = true)]
)
data class KnownSmellRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ruleKey: String,
    val matchType: String,
    val ssidModifier: String,
    val passwordAction: String,
    val staticPassword: String
)

@Dao
interface ScannedNetworkDao {
    @Query("SELECT * FROM scanned_networks ORDER BY isSavedProfile DESC, lastSeenAt DESC")
    fun observeAll(): Flow<List<ScannedNetworkEntity>>

    @Query("SELECT * FROM scanned_networks")
    suspend fun getAll(): List<ScannedNetworkEntity>

    @Query("SELECT * FROM scanned_networks WHERE bssid = :bssid LIMIT 1")
    suspend fun getByBssid(bssid: String): ScannedNetworkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(network: ScannedNetworkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(networks: List<ScannedNetworkEntity>)

    @Query("DELETE FROM scanned_networks WHERE bssid = :bssid")
    suspend fun deleteByBssid(bssid: String)

    @Query("UPDATE scanned_networks SET inRange = 0 WHERE bssid NOT IN (:activeBssids)")
    suspend fun markOthersOutOfRange(activeBssids: List<String>)

    @Query("UPDATE scanned_networks SET inRange = 0")
    suspend fun markAllOutOfRange()

    @Query("UPDATE scanned_networks SET connectionStatus = 'discovered' WHERE connectionStatus = 'connected' AND bssid != :connectedBssid")
    suspend fun clearOtherConnectedStatuses(connectedBssid: String)
}

@Dao
interface KnownSmellRuleDao {
    @Query("SELECT * FROM known_smell_rules ORDER BY id ASC")
    fun observeAll(): Flow<List<KnownSmellRuleEntity>>

    @Query("SELECT * FROM known_smell_rules ORDER BY id ASC")
    suspend fun getAll(): List<KnownSmellRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: KnownSmellRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<KnownSmellRuleEntity>)

    @Query("DELETE FROM known_smell_rules WHERE ruleKey = :ruleKey")
    suspend fun deleteByRuleKey(ruleKey: String)

    @Query("DELETE FROM known_smell_rules")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(rules: List<KnownSmellRuleEntity>) {
        deleteAll()
        if (rules.isNotEmpty()) {
            insertAll(rules)
        }
    }
}

@Database(
    entities = [ScannedNetworkEntity::class, KnownSmellRuleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SnortyDatabase : RoomDatabase() {
    abstract fun scannedNetworkDao(): ScannedNetworkDao
    abstract fun knownSmellRuleDao(): KnownSmellRuleDao

    companion object {
        @Volatile
        private var INSTANCE: SnortyDatabase? = null

        fun getInstance(context: Context): SnortyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnortyDatabase::class.java,
                    "snorty_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

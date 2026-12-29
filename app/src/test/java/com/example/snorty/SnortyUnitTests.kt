package com.example.snorty

import com.example.snorty.data.ParseBundleResult
import com.example.snorty.data.SnortyBundleCodec
import com.example.snorty.data.crypto.KeystoreCipher
import com.example.snorty.logic.SnortyLogic
import com.example.snorty.model.BandFilter
import com.example.snorty.model.ConnectionStatus
import com.example.snorty.model.KnownSmellRule
import com.example.snorty.model.MatchType
import com.example.snorty.model.PasswordAction
import com.example.snorty.model.WardriveLog
import com.example.snorty.model.WifiNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnortyUnitTests {

    @Test
    fun buildHybridPassword_matchesExactMacSsidHybridFormula() {
        assertEquals("A42B8C48A2F1", SnortyLogic.buildHybridPassword("a4:2b:8c:10:ff:99", "GNXS-48A2F1"))
        assertEquals("112233SHORT", SnortyLogic.buildHybridPassword("11:22:33:44:55:66", "SHORT"))
        assertEquals("AABB991022", SnortyLogic.buildHybridPassword("AA:BB", "GNXS-991022"))
        assertEquals("D80D1748A2F1", SnortyLogic.buildHybridPassword("d8:0d:17:44:91:bc", "GNXS-48A2F1"))
    }

    @Test
    fun matchNetworkToRule_matchesExactAndStartsWithAccurately() {
        val rules = SnortyLogic.DEFAULT_KNOWN_SMELL_RULES

        val gnxsMatch = SnortyLogic.matchNetworkToRule("GNXS-Fiber-9920", rules)
        assertNotNull(gnxsMatch)
        assertEquals("default-gnxs", gnxsMatch?.id)

        val kfonMatch = SnortyLogic.matchNetworkToRule("KFON", rules)
        assertNotNull(kfonMatch)
        assertEquals("default-kfon", kfonMatch?.id)

        val kfonPartial = SnortyLogic.matchNetworkToRule("KFON-Guest", rules)
        assertNull(kfonPartial)

        val hidden = SnortyLogic.matchNetworkToRule("", rules)
        assertNull(hidden)
    }

    @Test
    fun generateRulePassword_computesStaticHybridAndSequence() {
        val staticRule = SnortyLogic.DEFAULT_KNOWN_SMELL_RULES[1]
        assertEquals(
            "KFON@123",
            SnortyLogic.generateRulePassword(staticRule, "KFON", "C0:56:27:AA:11:22")
        )

        val hybridRule = SnortyLogic.DEFAULT_KNOWN_SMELL_RULES[0]
        assertEquals(
            "D80D1748A2F1",
            SnortyLogic.generateRulePassword(hybridRule, "GNXS-48A2F1", "d8:0d:17:44:91:bc")
        )

        val seqRule = KnownSmellRule(
            id = "seq-1",
            matchType = MatchType.STARTS_WITH,
            ssidModifier = "Lab",
            passwordAction = PasswordAction.SEQUENCE_123,
            staticPassword = ""
        )
        assertEquals(
            "LabMesh@123",
            SnortyLogic.generateRulePassword(seqRule, "Lab Mesh", "00:11:22:33:44:55")
        )
    }

    @Test
    fun rfParsersAndFilters_workCorrectly() {
        assertEquals("2.4 GHz", SnortyLogic.getFrequencyBand(2437))
        assertEquals("5 GHz", SnortyLogic.getFrequencyBand(5180))
        assertEquals("6 GHz", SnortyLogic.getFrequencyBand(6115))

        assertEquals(1, SnortyLogic.frequencyToChannel(2412))
        assertEquals(6, SnortyLogic.frequencyToChannel(2437))
        assertEquals(11, SnortyLogic.frequencyToChannel(2462))
        assertEquals(36, SnortyLogic.frequencyToChannel(5180))
        assertEquals(149, SnortyLogic.frequencyToChannel(5745))

        assertEquals(4, SnortyLogic.calculateSignalLevel(-42))
        assertEquals(3, SnortyLogic.calculateSignalLevel(-62))
        assertEquals(2, SnortyLogic.calculateSignalLevel(-72))
        assertEquals(1, SnortyLogic.calculateSignalLevel(-84))
        assertEquals(0, SnortyLogic.calculateSignalLevel(-93))

        assertEquals("WPA3-SAE", SnortyLogic.parseSecurityProtocol("[WPA2-PSK-CCMP][RSN-SAE-CCMP][ESS]"))
        assertEquals("WPA2-PSK", SnortyLogic.parseSecurityProtocol("[WPA2-PSK-CCMP][ESS]"))
        assertEquals("Open", SnortyLogic.parseSecurityProtocol("[ESS]"))

        val sample = listOf(
            WifiNetwork(
                ssid = "CoffeeShop",
                bssid = "00:11:22:33:44:01",
                capabilities = "[WPA2-PSK-CCMP][ESS]",
                level = -45,
                frequency = 2412,
                channelWidth = 20,
                vendor = "Ubiquiti",
                timestamp = 1L,
                lat = 9.9816,
                lng = 76.2999,
                inRange = true
            ),
            WifiNetwork(
                ssid = "GNXS-48A2F1",
                bssid = "D8:0D:17:44:91:BC",
                capabilities = "[WPA2-PSK-CCMP][ESS]",
                level = -64,
                frequency = 5180,
                channelWidth = 80,
                vendor = "Genexis",
                timestamp = 2L,
                lat = 9.982,
                lng = 76.301,
                inRange = true
            )
        )

        val sortedAll = SnortyLogic.filterNetworks(sample, SnortyLogic.DEFAULT_KNOWN_SMELL_RULES, "", BandFilter.ALL)
        assertEquals("GNXS-48A2F1", sortedAll[0].ssid)

        val only5 = SnortyLogic.filterNetworks(sample, SnortyLogic.DEFAULT_KNOWN_SMELL_RULES, "", BandFilter.BAND_5)
        assertEquals(1, only5.size)
        assertEquals("GNXS-48A2F1", only5[0].ssid)

        val onlyMatched = SnortyLogic.filterNetworks(sample, SnortyLogic.DEFAULT_KNOWN_SMELL_RULES, "", BandFilter.MATCHED)
        assertEquals(1, onlyMatched.size)

        val byVendor = SnortyLogic.filterNetworks(sample, SnortyLogic.DEFAULT_KNOWN_SMELL_RULES, "ubiquiti", BandFilter.ALL)
        assertEquals(1, byVendor.size)
        assertEquals("CoffeeShop", byVendor[0].ssid)
    }

    @Test
    fun snortyBundle_serializesVerifiesChecksumRejectsTamperingAndMergesByBssid() {
        val sampleNetworks = listOf(
            WifiNetwork(
                ssid = "RemoteVault-5G",
                bssid = "aa:bb:cc:11:22:33",
                capabilities = "[WPA3-SAE-CCMP][ESS]",
                level = -89,
                frequency = 5745,
                channelWidth = 80,
                vendor = "Ubiquiti",
                timestamp = 1700000000000L,
                lat = 9.9862,
                lng = 76.2752,
                inRange = false,
                savedPassphrase = "OfflinePassword!99",
                isSavedProfile = true,
                autoConnect = true,
                connectionStatus = ConnectionStatus.STAGED_OFFLINE,
                notes = "Remote cafe router"
            )
        )

        val serialized = SnortyBundleCodec.serializeSnortyBundle(
            networks = sampleNetworks,
            rules = SnortyLogic.DEFAULT_KNOWN_SMELL_RULES,
            exportedAtIso = "2026-12-04T00:00:00.000Z"
        )

        val parsed = SnortyBundleCodec.parseSnortyBundle(serialized)
        assertTrue(parsed is ParseBundleResult.Ok)
        val okBundle = (parsed as ParseBundleResult.Ok).bundle
        assertEquals(1, okBundle.stats.networkCount)
        assertEquals(1, okBundle.stats.savedProfileCount)
        assertEquals("AA:BB:CC:11:22:33", okBundle.networks[0].bssid)
        assertEquals("OfflinePassword!99", okBundle.networks[0].savedPassphrase)
        assertEquals(ConnectionStatus.STAGED_OFFLINE, okBundle.networks[0].connectionStatus)

        // Tampering with payload must fail FNV-1a integrity checksum
        val tampered = serialized.replace("OfflinePassword!99", "TamperedPass!")
        val tamperedResult = SnortyBundleCodec.parseSnortyBundle(tampered)
        assertTrue(tamperedResult is ParseBundleResult.Error)

        // Invalid magic header must fail
        val badMagic = serialized.replace("SNORTY_NET_BUNDLE", "WRONG_MAGIC")
        assertTrue(SnortyBundleCodec.parseSnortyBundle(badMagic) is ParseBundleResult.Error)

        // Merging by normalized uppercase BSSID preserves existing notes and adds/updates cleanly
        val existing = listOf(
            WifiNetwork(
                ssid = "Existing-AP",
                bssid = "00:00:11:22:33:44",
                capabilities = "[ESS]",
                level = -60,
                frequency = 2412,
                channelWidth = 20,
                vendor = "TP-Link",
                timestamp = 1690000000000L,
                lat = 9.981,
                lng = 76.299,
                inRange = true,
                notes = "Original local note"
            ),
            WifiNetwork(
                ssid = "RemoteVault-5G",
                bssid = "AA:BB:CC:11:22:33",
                capabilities = "[WPA3-SAE-CCMP][ESS]",
                level = -90,
                frequency = 5745,
                channelWidth = 80,
                vendor = "Ubiquiti",
                timestamp = 1690000000000L,
                lat = 9.9862,
                lng = 76.2752,
                inRange = false,
                savedPassphrase = "OldPassword",
                isSavedProfile = true,
                notes = "Keep me if empty"
            )
        )

        val netMerge = SnortyBundleCodec.mergeImportedNetworks(existing, okBundle.networks)
        assertEquals(0, netMerge.addedCount)
        assertEquals(1, netMerge.updatedCount)
        assertEquals(2, netMerge.merged.size)
        val mergedRemote = netMerge.merged.first { it.bssid == "AA:BB:CC:11:22:33" }
        assertEquals("OfflinePassword!99", mergedRemote.savedPassphrase)
        assertEquals("Remote cafe router", mergedRemote.notes)

        // Merging rules avoids duplicate signatures
        val ruleMerge = SnortyBundleCodec.mergeImportedRules(
            SnortyLogic.DEFAULT_KNOWN_SMELL_RULES,
            SnortyLogic.DEFAULT_KNOWN_SMELL_RULES + KnownSmellRule(
                id = "custom-1",
                matchType = MatchType.EXACT,
                ssidModifier = "HarborHub",
                passwordAction = PasswordAction.STATIC,
                staticPassword = "Harbor@2026"
            )
        )
        assertEquals(1, ruleMerge.addedCount)
        assertEquals(SnortyLogic.DEFAULT_KNOWN_SMELL_RULES.size + 1, ruleMerge.merged.size)
    }

    @Test
    fun wardriveLogs_enforce200CapAndUniqueBssids() {
        fun makeLog(idx: Int, bssid: String) = WardriveLog(
            id = "log-$idx",
            ssid = "AP-$idx",
            bssid = bssid,
            level = -60,
            frequency = 2437,
            capabilities = "[WPA2-PSK-CCMP][ESS]",
            timestamp = "10:00:00",
            coords = "10.0159° N, 76.3419° E",
            lat = 10.0159,
            lng = 76.3419,
            matchedRuleName = null
        )

        val existing = (0 until 198).map { i ->
            makeLog(i, "AA:BB:CC:DD:EE:${i.toString(16).padStart(2, '0')}")
        }
        val incoming = listOf(
            makeLog(201, "11:22:33:44:55:66"),
            makeLog(202, "11:22:33:44:55:66"),
            makeLog(203, "77:88:99:AA:BB:CC")
        )

        val next = SnortyLogic.appendWardriveLogs(existing, incoming, 200)
        // Must NOT stack duplicate BSSIDs: 198 existing + 2 unique incoming = 200 unique APs
        assertEquals(200, next.size)
        assertEquals("log-201", next[0].id)
        assertEquals(2, next[0].seenCount)
        assertEquals(2, SnortyLogic.countUniqueBssids(incoming))

        // Re-scanning an already logged AP updates in place and keeps strongest peak signal
        val repeatSweep = listOf(
            makeLog(999, "11:22:33:44:55:66").copy(level = -48, timestamp = "10:05:00")
        )
        val afterRepeat = SnortyLogic.appendWardriveLogs(next, repeatSweep, 200)
        assertEquals(200, afterRepeat.size)
        val updated = afterRepeat.first { it.bssid == "11:22:33:44:55:66" }
        assertEquals(3, updated.seenCount)
        assertEquals(-48, updated.level)
        assertEquals(-48, updated.peakLevel)
        assertEquals("10:05:00", updated.timestamp)

        val csv = SnortyLogic.exportWardriveLogsCsv(listOf(updated))
        assertTrue(csv.contains("Timestamp,SSID,BSSID,Signal_dBm,Peak_dBm,Seen_Count"))
        assertTrue(csv.contains("11:22:33:44:55:66"))
        assertTrue(csv.contains(",-48,-48,3,"))
        assertFalse(SnortyLogic.validateRuleInput("OFFICE", MatchType.STARTS_WITH, PasswordAction.STATIC, "Pass123") != null)
        assertNotNull(SnortyLogic.validateRuleInput(" ", MatchType.EXACT, PasswordAction.MAC_SSID_HYBRID, ""))
    }

    @Test
    fun keystoreCipher_failsClosedOnJvmAndDetectsPrefix() {
        assertFalse(KeystoreCipher.isEncrypted(null))
        assertFalse(KeystoreCipher.isEncrypted(""))
        assertFalse(KeystoreCipher.isEncrypted("legacy-plaintext"))
        assertTrue(KeystoreCipher.isEncrypted("enc:v1:iv:ct"))
        assertEquals("legacy-plaintext", KeystoreCipher.decrypt("legacy-plaintext"))
        assertEquals("enc:v1:iv:ct", KeystoreCipher.encrypt("enc:v1:iv:ct"))

        val threw = try {
            KeystoreCipher.encrypt("should-not-persist-plaintext")
            false
        } catch (_: IllegalStateException) {
            true
        }
        assertTrue("Expected KeystoreCipher.encrypt to fail closed without AndroidKeyStore", threw)
    }

    @Test
    fun buildWifiQrPayload_escapesSpecialCharsAndFormatsSecurityTypes() {
        assertEquals(
            "WIFI:T:WPA;S:My\\;Net\\:1;P:p\\,a\\\\s\\\"s;;",
            SnortyLogic.buildWifiQrPayload("My;Net:1", "p,a\\s\"s", "[WPA2-PSK-CCMP][ESS]")
        )
        assertEquals(
            "WIFI:T:nopass;S:CafeFree;;",
            SnortyLogic.buildWifiQrPayload("CafeFree", null, "[ESS]")
        )
        assertEquals(
            "WIFI:T:WEP;S:Legacy;P:abc123;;",
            SnortyLogic.buildWifiQrPayload("Legacy", "abc123", "[WEP][ESS]")
        )
        assertEquals(
            "WIFI:T:WPA;S:;P:hiddenkey;H:true;;",
            SnortyLogic.buildWifiQrPayload("", "hiddenkey", "[WPA3-SAE]", isHidden = true)
        )
    }

    @Test
    fun estimatePhoneRangeMeters_scalesWithRssiAndBandWithinPhoneLimits() {
        val strong24 = SnortyLogic.estimatePhoneRangeMeters(-42, 2437)
        val medium24 = SnortyLogic.estimatePhoneRangeMeters(-65, 2437)
        val weak24 = SnortyLogic.estimatePhoneRangeMeters(-92, 2437)
        val medium5 = SnortyLogic.estimatePhoneRangeMeters(-65, 5180)

        assertTrue("Expected strong AP close to phone", strong24 <= 5.0 && strong24 >= 3.0)
        assertTrue("Expected medium AP farther than strong", medium24 > strong24)
        assertTrue("Expected weak AP clamped at 40m max phone horizon", weak24 == SnortyLogic.PHONE_MAX_SCAN_RANGE_METERS)
        assertTrue("Expected 5 GHz closer than 2.4 GHz at equal RSSI", medium5 < medium24)
    }
}

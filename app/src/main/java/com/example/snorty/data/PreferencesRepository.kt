package com.example.snorty.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.snorty.model.AccentColor
import com.example.snorty.model.CornerStyle
import com.example.snorty.model.GlassIntensity
import com.example.snorty.model.MapTypeOption
import com.example.snorty.model.SnortyPreferences
import com.example.snorty.model.SnortyThemeMode
import com.example.snorty.model.UiDensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snortyPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "snorty_ui_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val GLASS_INTENSITY = stringPreferencesKey("glass_intensity")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val DENSITY = stringPreferencesKey("density")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val SHOW_SPECTRUM = booleanPreferencesKey("show_spectrum")
        val SHOW_MAP_TELEMETRY = booleanPreferencesKey("show_map_telemetry")
        val SHOW_BSSID_IN_LIST = booleanPreferencesKey("show_bssid_in_list")
        val DEFAULT_MAP_TYPE = stringPreferencesKey("default_map_type")
        val AUTO_LOCATION_LIFECYCLE = booleanPreferencesKey("auto_location_lifecycle")
        val LOCATION_ENABLED = booleanPreferencesKey("location_enabled")
        val WARDRIVE_INTERVAL_MS = longPreferencesKey("wardrive_interval_ms")
        val OPERATOR_ALIAS = stringPreferencesKey("operator_alias")
    }

    val preferencesFlow: Flow<SnortyPreferences> = context.snortyPreferencesStore.data.map { prefs ->
        val legacyPrefs = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
        val defaultTheme = legacyPrefs.getString("theme_mode", null)
        val defaultAccent = legacyPrefs.getString("accent_color", null)

        SnortyPreferences(
            themeMode = enumOrDefault(
                prefs[Keys.THEME_MODE] ?: defaultTheme,
                SnortyThemeMode.DARK
            ),
            accentColor = enumOrDefault(
                prefs[Keys.ACCENT_COLOR] ?: defaultAccent,
                AccentColor.NEON_GREEN
            ),
            glassIntensity = enumOrDefault(prefs[Keys.GLASS_INTENSITY], GlassIntensity.BALANCED),
            cornerStyle = enumOrDefault(prefs[Keys.CORNER_STYLE], CornerStyle.LIQUID),
            density = enumOrDefault(prefs[Keys.DENSITY], UiDensity.COMFORTABLE),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            showSpectrum = prefs[Keys.SHOW_SPECTRUM] ?: true,
            showMapTelemetry = prefs[Keys.SHOW_MAP_TELEMETRY] ?: true,
            showBssidInList = prefs[Keys.SHOW_BSSID_IN_LIST] ?: false,
            defaultMapType = enumOrDefault(prefs[Keys.DEFAULT_MAP_TYPE], MapTypeOption.SATELLITE),
            autoLocationLifecycle = prefs[Keys.AUTO_LOCATION_LIFECYCLE] ?: true,
            locationEnabled = prefs[Keys.LOCATION_ENABLED] ?: true,
            wardriveIntervalMs = prefs[Keys.WARDRIVE_INTERVAL_MS] ?: 3000L,
            operatorAlias = prefs[Keys.OPERATOR_ALIAS] ?: ""
        )
    }

    suspend fun updatePreferences(transform: (SnortyPreferences) -> SnortyPreferences) {
        context.snortyPreferencesStore.edit { mutable ->
            val current = SnortyPreferences(
                themeMode = enumOrDefault(mutable[Keys.THEME_MODE], SnortyThemeMode.DARK),
                accentColor = enumOrDefault(mutable[Keys.ACCENT_COLOR], AccentColor.NEON_GREEN),
                glassIntensity = enumOrDefault(mutable[Keys.GLASS_INTENSITY], GlassIntensity.BALANCED),
                cornerStyle = enumOrDefault(mutable[Keys.CORNER_STYLE], CornerStyle.LIQUID),
                density = enumOrDefault(mutable[Keys.DENSITY], UiDensity.COMFORTABLE),
                reducedMotion = mutable[Keys.REDUCED_MOTION] ?: false,
                showSpectrum = mutable[Keys.SHOW_SPECTRUM] ?: true,
                showMapTelemetry = mutable[Keys.SHOW_MAP_TELEMETRY] ?: true,
                showBssidInList = mutable[Keys.SHOW_BSSID_IN_LIST] ?: false,
                defaultMapType = enumOrDefault(mutable[Keys.DEFAULT_MAP_TYPE], MapTypeOption.SATELLITE),
                autoLocationLifecycle = mutable[Keys.AUTO_LOCATION_LIFECYCLE] ?: true,
                locationEnabled = mutable[Keys.LOCATION_ENABLED] ?: true,
                wardriveIntervalMs = mutable[Keys.WARDRIVE_INTERVAL_MS] ?: 3000L,
                operatorAlias = mutable[Keys.OPERATOR_ALIAS] ?: ""
            )
            val next = transform(current)
            mutable[Keys.THEME_MODE] = next.themeMode.name
            mutable[Keys.ACCENT_COLOR] = next.accentColor.name
            mutable[Keys.GLASS_INTENSITY] = next.glassIntensity.name
            mutable[Keys.CORNER_STYLE] = next.cornerStyle.name
            mutable[Keys.DENSITY] = next.density.name
            mutable[Keys.REDUCED_MOTION] = next.reducedMotion
            mutable[Keys.SHOW_SPECTRUM] = next.showSpectrum
            mutable[Keys.SHOW_MAP_TELEMETRY] = next.showMapTelemetry
            mutable[Keys.SHOW_BSSID_IN_LIST] = next.showBssidInList
            mutable[Keys.DEFAULT_MAP_TYPE] = next.defaultMapType.name
            mutable[Keys.AUTO_LOCATION_LIFECYCLE] = next.autoLocationLifecycle
            mutable[Keys.LOCATION_ENABLED] = next.locationEnabled
            mutable[Keys.WARDRIVE_INTERVAL_MS] = next.wardriveIntervalMs
            mutable[Keys.OPERATOR_ALIAS] = next.operatorAlias
        }
    }

    suspend fun resetDefaults() {
        updatePreferences { SnortyPreferences() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return try {
            enumValueOf<T>(raw)
        } catch (_: IllegalArgumentException) {
            default
        }
    }
}

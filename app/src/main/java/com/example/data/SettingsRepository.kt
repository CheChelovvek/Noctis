package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AccentTone
import com.example.domain.AppLanguage
import com.example.domain.BackgroundBehavior
import com.example.domain.LaunchBehavior
import com.example.domain.NoctisSettings
import com.example.domain.ScreenLightPreset
import com.example.domain.TorchMode
import com.example.domain.UiScale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.noctisDataStore: DataStore<Preferences> by preferencesDataStore(name = "noctis_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUND = booleanPreferencesKey("sound")
        val LAUNCH_BEHAVIOR = stringPreferencesKey("launch_behavior")
        val REMEMBER_MODE = booleanPreferencesKey("remember_mode")
        val LAST_MODE = stringPreferencesKey("last_mode")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_TONE = stringPreferencesKey("accent_tone")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val SURFACE_OPACITY = floatPreferencesKey("surface_opacity")
        val UI_SCALE = stringPreferencesKey("ui_scale")
        val DEFAULT_TIMER_MIN = intPreferencesKey("default_timer_min")
        val BG_BEHAVIOR = stringPreferencesKey("bg_behavior")
        val SAVED_STRENGTH = intPreferencesKey("saved_strength")
        val BEACON_INTERVAL_MS = longPreferencesKey("beacon_interval_ms")
        val SCREEN_PRESET = stringPreferencesKey("screen_preset")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val SCREEN_KELVIN = intPreferencesKey("screen_kelvin")
        val SCREEN_HUE = floatPreferencesKey("screen_hue")
        val SCREEN_SATURATION = floatPreferencesKey("screen_saturation")
    }

    val settingsFlow: Flow<NoctisSettings> = context.noctisDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            NoctisSettings(
                language = AppLanguage.fromTag(prefs[Keys.LANGUAGE] ?: AppLanguage.SYSTEM.tag),
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                soundEnabled = prefs[Keys.SOUND] ?: false,
                launchBehavior = LaunchBehavior.fromKey(prefs[Keys.LAUNCH_BEHAVIOR] ?: LaunchBehavior.STANDBY.key),
                rememberLastMode = prefs[Keys.REMEMBER_MODE] ?: true,
                lastSelectedMode = when (prefs[Keys.LAST_MODE]) {
                    TorchMode.STEADY.name -> TorchMode.STEADY
                    else -> TorchMode.STEADY // Safety: never auto-restore flashing modes
                },
                darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
                accentTone = AccentTone.fromKey(prefs[Keys.ACCENT_TONE] ?: AccentTone.SILVER.key),
                glowIntensity = (prefs[Keys.GLOW_INTENSITY] ?: 0.72f).coerceIn(0f, 1f),
                animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
                surfaceOpacity = (prefs[Keys.SURFACE_OPACITY] ?: 0.86f).coerceIn(0.45f, 1f),
                uiScale = UiScale.fromKey(prefs[Keys.UI_SCALE] ?: UiScale.STANDARD.key),
                defaultTimerMinutes = (prefs[Keys.DEFAULT_TIMER_MIN] ?: 5).coerceIn(1, 180),
                backgroundBehavior = BackgroundBehavior.fromKey(prefs[Keys.BG_BEHAVIOR] ?: BackgroundBehavior.KEEP_ON.key),
                savedStrengthLevel = (prefs[Keys.SAVED_STRENGTH] ?: 1).coerceAtLeast(1),
                beaconIntervalMs = (prefs[Keys.BEACON_INTERVAL_MS] ?: 1500L).coerceIn(600L, 4000L),
                screenLightPreset = ScreenLightPreset.fromKey(prefs[Keys.SCREEN_PRESET] ?: ScreenLightPreset.WHITE.key),
                screenLightBrightness = (prefs[Keys.SCREEN_BRIGHTNESS] ?: 0.92f).coerceIn(0.08f, 1f),
                screenLightKelvin = (prefs[Keys.SCREEN_KELVIN] ?: 5500).coerceIn(2200, 9000),
                screenLightHue = (prefs[Keys.SCREEN_HUE] ?: 32f).coerceIn(0f, 360f),
                screenLightSaturation = (prefs[Keys.SCREEN_SATURATION] ?: 0.35f).coerceIn(0f, 1f)
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        context.noctisDataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.noctisDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.noctisDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setLaunchBehavior(behavior: LaunchBehavior) {
        context.noctisDataStore.edit { it[Keys.LAUNCH_BEHAVIOR] = behavior.key }
    }

    suspend fun setRememberLastMode(enabled: Boolean) {
        context.noctisDataStore.edit { it[Keys.REMEMBER_MODE] = enabled }
    }

    suspend fun setLastSelectedMode(mode: TorchMode) {
        // Safety rule: flashing modes are never restored automatically
        val safeMode = if (mode == TorchMode.STEADY) mode else TorchMode.STEADY
        context.noctisDataStore.edit { it[Keys.LAST_MODE] = safeMode.name }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.noctisDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setAccentTone(tone: AccentTone) {
        context.noctisDataStore.edit { it[Keys.ACCENT_TONE] = tone.key }
    }

    suspend fun setGlowIntensity(intensity: Float) {
        context.noctisDataStore.edit { it[Keys.GLOW_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.noctisDataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setSurfaceOpacity(opacity: Float) {
        context.noctisDataStore.edit { it[Keys.SURFACE_OPACITY] = opacity.coerceIn(0.45f, 1f) }
    }

    suspend fun setUiScale(scale: UiScale) {
        context.noctisDataStore.edit { it[Keys.UI_SCALE] = scale.key }
    }

    suspend fun setDefaultTimerMinutes(minutes: Int) {
        context.noctisDataStore.edit { it[Keys.DEFAULT_TIMER_MIN] = minutes.coerceIn(1, 180) }
    }

    suspend fun setBackgroundBehavior(behavior: BackgroundBehavior) {
        context.noctisDataStore.edit { it[Keys.BG_BEHAVIOR] = behavior.key }
    }

    suspend fun setSavedStrengthLevel(level: Int) {
        context.noctisDataStore.edit { it[Keys.SAVED_STRENGTH] = level.coerceAtLeast(1) }
    }

    suspend fun setBeaconIntervalMs(intervalMs: Long) {
        context.noctisDataStore.edit { it[Keys.BEACON_INTERVAL_MS] = intervalMs.coerceIn(600L, 4000L) }
    }

    suspend fun updateScreenLight(
        preset: ScreenLightPreset? = null,
        brightness: Float? = null,
        kelvin: Int? = null,
        hue: Float? = null,
        saturation: Float? = null
    ) {
        context.noctisDataStore.edit { prefs ->
            preset?.let { prefs[Keys.SCREEN_PRESET] = it.key }
            brightness?.let { prefs[Keys.SCREEN_BRIGHTNESS] = it.coerceIn(0.08f, 1f) }
            kelvin?.let { prefs[Keys.SCREEN_KELVIN] = it.coerceIn(2200, 9000) }
            hue?.let { prefs[Keys.SCREEN_HUE] = it.coerceIn(0f, 360f) }
            saturation?.let { prefs[Keys.SCREEN_SATURATION] = it.coerceIn(0f, 1f) }
        }
    }
}

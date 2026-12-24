package com.example.domain

enum class TorchMode {
    STEADY,
    SOS,
    BEACON
}

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("system", "System"),
    RUSSIAN("ru", "Русский"),
    ENGLISH("en", "English"),
    POLISH("pl", "Polski"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français"),
    SPANISH("es", "Español"),
    UKRAINIAN("uk", "Українська");

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AccentTone(val key: String) {
    SILVER("silver"),
    TITANIUM("titanium"),
    WARM_PLATINUM("warm_platinum");

    companion object {
        fun fromKey(key: String): AccentTone =
            entries.firstOrNull { it.key == key } ?: SILVER
    }
}

enum class UiScale(val key: String, val factor: Float) {
    COMPACT("compact", 0.92f),
    STANDARD("standard", 1.0f),
    COMFORTABLE("comfortable", 1.08f);

    companion object {
        fun fromKey(key: String): UiScale =
            entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

enum class LaunchBehavior(val key: String) {
    STANDBY("standby"),
    STEADY_ON("steady_on");

    companion object {
        fun fromKey(key: String): LaunchBehavior =
            entries.firstOrNull { it.key == key } ?: STANDBY
    }
}

enum class BackgroundBehavior(val key: String) {
    KEEP_ON("keep_on"),
    TURN_OFF("turn_off");

    companion object {
        fun fromKey(key: String): BackgroundBehavior =
            entries.firstOrNull { it.key == key } ?: KEEP_ON
    }
}

enum class ScreenLightPreset(val key: String, val defaultKelvin: Int) {
    WHITE("white", 5500),
    WARM("warm", 2900),
    COOL("cool", 7500),
    CUSTOM("custom", 5500);

    companion object {
        fun fromKey(key: String): ScreenLightPreset =
            entries.firstOrNull { it.key == key } ?: WHITE
    }
}

sealed class TorchError {
    data object NoFlash : TorchError()
    data object CameraBusy : TorchError()
    data object Unavailable : TorchError()
    data object Generic : TorchError()
    data object ThermalGuard : TorchError()
}

data class TorchState(
    val isFlashAvailable: Boolean = false,
    val isCameraUnavailable: Boolean = false,
    val isTorchOn: Boolean = false,
    val isPatternRunning: Boolean = false,
    val activeMode: TorchMode = TorchMode.STEADY,
    val supportsStrengthControl: Boolean = false,
    val maxStrengthLevel: Int = 1,
    val currentStrengthLevel: Int = 1,
    val beaconIntervalMs: Long = 1500L,
    val timerEndTimeMillis: Long? = null,
    val timerRemainingMillis: Long = 0L,
    val lastError: TorchError? = null,
    val timerCompletedEvent: Long = 0L,
    val continuousActiveSinceMillis: Long? = null
) {
    val isLightEngaged: Boolean
        get() = isTorchOn || isPatternRunning

    val hasActiveTimer: Boolean
        get() = timerEndTimeMillis != null && timerRemainingMillis > 0L
}

data class NoctisSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val launchBehavior: LaunchBehavior = LaunchBehavior.STANDBY,
    val rememberLastMode: Boolean = true,
    val lastSelectedMode: TorchMode = TorchMode.STEADY,
    val darkThemeEnabled: Boolean = true,
    val accentTone: AccentTone = AccentTone.SILVER,
    val glowIntensity: Float = 0.72f,
    val animationsEnabled: Boolean = true,
    val surfaceOpacity: Float = 0.86f,
    val uiScale: UiScale = UiScale.STANDARD,
    val defaultTimerMinutes: Int = 5,
    val backgroundBehavior: BackgroundBehavior = BackgroundBehavior.KEEP_ON,
    val savedStrengthLevel: Int = 1,
    val beaconIntervalMs: Long = 1500L,
    val screenLightPreset: ScreenLightPreset = ScreenLightPreset.WHITE,
    val screenLightBrightness: Float = 0.92f,
    val screenLightKelvin: Int = 5500,
    val screenLightHue: Float = 32f,
    val screenLightSaturation: Float = 0.35f
)

data class ScreenLightUiState(
    val isLocked: Boolean = false,
    val isFullscreen: Boolean = true,
    val showControls: Boolean = true
)

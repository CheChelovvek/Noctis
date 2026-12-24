package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.domain.AccentTone
import com.example.domain.AppLanguage
import com.example.domain.BackgroundBehavior
import com.example.domain.LaunchBehavior
import com.example.domain.NoctisSettings
import com.example.domain.ScreenLightPreset
import com.example.domain.ScreenLightUiState
import com.example.domain.TorchMode
import com.example.domain.TorchState
import com.example.domain.UiScale
import com.example.services.FeedbackManager
import com.example.services.TorchController
import com.example.widgets.NoctisWidgetUpdater
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NoctisViewModel(
    private val appContext: Context,
    private val torchController: TorchController,
    private val settingsRepository: SettingsRepository,
    private val feedbackManager: FeedbackManager
) : ViewModel() {

    val torchState: StateFlow<TorchState> = torchController.state

    val settings: StateFlow<NoctisSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = NoctisSettings()
        )

    private val _screenLightUi = MutableStateFlow(ScreenLightUiState())
    val screenLightUi: StateFlow<ScreenLightUiState> = _screenLightUi.asStateFlow()

    private val _pendingStrobeMode = MutableStateFlow<TorchMode?>(null)
    val pendingStrobeMode: StateFlow<TorchMode?> = _pendingStrobeMode.asStateFlow()

    private var hasHandledInitialLaunch = false

    init {
        viewModelScope.launch {
            val loaded = settingsRepository.settingsFlow.first()
            torchController.applySavedStrength(loaded.savedStrengthLevel)
            torchController.setBeaconInterval(loaded.beaconIntervalMs)

            if (loaded.rememberLastMode && loaded.lastSelectedMode == TorchMode.STEADY) {
                torchController.selectMode(TorchMode.STEADY, autoStartIfActive = false)
            }

            if (!hasHandledInitialLaunch) {
                hasHandledInitialLaunch = true
                // Safety: ONLY steady mode may auto-start on launch if user explicitly enabled it.
                if (loaded.launchBehavior == LaunchBehavior.STEADY_ON &&
                    torchController.state.value.isFlashAvailable
                ) {
                    torchController.startMode(TorchMode.STEADY)
                }
            }
        }
    }

    fun onAppResumed() {
        torchController.inspectHardware()
        torchController.syncTimerAfterResume()
    }

    fun onAppStopped() {
        val currentSettings = settings.value
        if (currentSettings.backgroundBehavior == BackgroundBehavior.TURN_OFF) {
            if (torchState.value.isLightEngaged) {
                torchController.turnOff()
            }
        }
    }

    fun toggleMainTorch() {
        val currentSettings = settings.value
        val turningOn = !torchState.value.isLightEngaged
        val activeMode = torchState.value.activeMode
        if (turningOn && (activeMode == TorchMode.SOS || activeMode == TorchMode.BEACON)) {
            // Safety: require explicit strobe warning confirmation before flashing
            _pendingStrobeMode.value = activeMode
            return
        }
        val result = torchController.toggleCurrentMode()
        feedbackManager.performToggleFeedback(
            isTurningOn = result,
            haptics = currentSettings.hapticsEnabled,
            sound = currentSettings.soundEnabled
        )
    }

    fun stopAllLight() {
        val currentSettings = settings.value
        torchController.turnOff()
        feedbackManager.performToggleFeedback(
            isTurningOn = false,
            haptics = currentSettings.hapticsEnabled,
            sound = currentSettings.soundEnabled
        )
    }

    fun requestModeActivation(mode: TorchMode) {
        val currentSettings = settings.value
        when (mode) {
            TorchMode.STEADY -> {
                torchController.startMode(TorchMode.STEADY)
                viewModelScope.launch {
                    if (currentSettings.rememberLastMode) {
                        settingsRepository.setLastSelectedMode(TorchMode.STEADY)
                    }
                }
                feedbackManager.performToggleFeedback(
                    isTurningOn = true,
                    haptics = currentSettings.hapticsEnabled,
                    sound = currentSettings.soundEnabled
                )
            }

            TorchMode.SOS, TorchMode.BEACON -> {
                if (torchState.value.isPatternRunning && torchState.value.activeMode == mode) {
                    stopAllLight()
                } else {
                    _pendingStrobeMode.value = mode
                }
            }
        }
    }

    fun confirmStrobeWarning() {
        val mode = _pendingStrobeMode.value ?: return
        _pendingStrobeMode.value = null
        val currentSettings = settings.value
        val ok = torchController.startMode(mode)
        feedbackManager.performToggleFeedback(
            isTurningOn = ok,
            haptics = currentSettings.hapticsEnabled,
            sound = currentSettings.soundEnabled
        )
    }

    fun dismissStrobeWarning() {
        _pendingStrobeMode.value = null
    }

    fun setStrengthLevel(level: Int) {
        torchController.setStrengthLevel(level)
        viewModelScope.launch {
            settingsRepository.setSavedStrengthLevel(level)
        }
    }

    fun setBeaconInterval(intervalMs: Long) {
        torchController.setBeaconInterval(intervalMs)
        viewModelScope.launch {
            settingsRepository.setBeaconIntervalMs(intervalMs)
        }
    }

    fun startTimer(minutes: Int) {
        val currentSettings = settings.value
        torchController.startTimer(minutes)
        feedbackManager.performSubtleTick(currentSettings.hapticsEnabled)
    }

    fun cancelTimer() {
        val currentSettings = settings.value
        torchController.cancelTimer()
        feedbackManager.performSubtleTick(currentSettings.hapticsEnabled)
    }

    fun clearError() {
        torchController.clearError()
    }

    // Screen light controls
    fun setScreenLightPreset(preset: ScreenLightPreset) {
        viewModelScope.launch {
            settingsRepository.updateScreenLight(
                preset = preset,
                kelvin = if (preset == ScreenLightPreset.CUSTOM) null else preset.defaultKelvin
            )
        }
        feedbackManager.performSubtleTick(settings.value.hapticsEnabled)
    }

    fun setScreenLightBrightness(brightness: Float) {
        viewModelScope.launch {
            settingsRepository.updateScreenLight(brightness = brightness)
        }
    }

    fun setScreenLightKelvin(kelvin: Int) {
        viewModelScope.launch {
            settingsRepository.updateScreenLight(
                preset = ScreenLightPreset.CUSTOM.takeIf { false } ?: run {
                    when {
                        kelvin <= 3500 -> ScreenLightPreset.WARM
                        kelvin >= 6800 -> ScreenLightPreset.COOL
                        else -> ScreenLightPreset.WHITE
                    }
                },
                kelvin = kelvin
            )
        }
    }

    fun setScreenLightHue(hue: Float) {
        viewModelScope.launch {
            settingsRepository.updateScreenLight(
                preset = ScreenLightPreset.CUSTOM,
                hue = hue
            )
        }
    }

    fun setScreenLightSaturation(saturation: Float) {
        viewModelScope.launch {
            settingsRepository.updateScreenLight(
                preset = ScreenLightPreset.CUSTOM,
                saturation = saturation
            )
        }
    }

    fun toggleScreenLightLock() {
        _screenLightUi.update {
            val nextLocked = !it.isLocked
            it.copy(isLocked = nextLocked, showControls = !nextLocked)
        }
        feedbackManager.performSubtleTick(settings.value.hapticsEnabled)
    }

    fun toggleScreenLightControlsVisibility() {
        _screenLightUi.update {
            if (it.isLocked) it else it.copy(showControls = !it.showControls)
        }
    }

    fun setScreenLightFullscreen(fullscreen: Boolean) {
        _screenLightUi.update { it.copy(isFullscreen = fullscreen) }
    }

    fun resetScreenLightUi() {
        _screenLightUi.value = ScreenLightUiState()
    }

    // Settings mutations
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            NoctisWidgetUpdater.updateAllWidgets(appContext, torchState.value)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
        if (enabled) feedbackManager.performSubtleTick(true)
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun setLaunchBehavior(behavior: LaunchBehavior) {
        viewModelScope.launch { settingsRepository.setLaunchBehavior(behavior) }
    }

    fun setRememberLastMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRememberLastMode(enabled) }
    }

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDarkThemeEnabled(enabled) }
    }

    fun setAccentTone(tone: AccentTone) {
        viewModelScope.launch { settingsRepository.setAccentTone(tone) }
    }

    fun setGlowIntensity(intensity: Float) {
        viewModelScope.launch { settingsRepository.setGlowIntensity(intensity) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAnimationsEnabled(enabled) }
    }

    fun setSurfaceOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepository.setSurfaceOpacity(opacity) }
    }

    fun setUiScale(scale: UiScale) {
        viewModelScope.launch { settingsRepository.setUiScale(scale) }
    }

    fun setDefaultTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultTimerMinutes(minutes)
            NoctisWidgetUpdater.updateAllWidgets(appContext, torchState.value)
        }
    }

    fun setBackgroundBehavior(behavior: BackgroundBehavior) {
        viewModelScope.launch { settingsRepository.setBackgroundBehavior(behavior) }
    }

    class Factory(
        private val context: Context,
        private val torchController: TorchController,
        private val settingsRepository: SettingsRepository,
        private val feedbackManager: FeedbackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoctisViewModel(
                appContext = context.applicationContext,
                torchController = torchController,
                settingsRepository = settingsRepository,
                feedbackManager = feedbackManager
            ) as T
        }
    }
}

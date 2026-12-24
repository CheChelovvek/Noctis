package com.example.services

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.TileService
import com.example.domain.TorchError
import com.example.domain.TorchMode
import com.example.domain.TorchPatternEngine
import com.example.domain.TorchState
import com.example.widgets.NoctisWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Singleton hardware torch controller backed by Android CameraManager.
 * Does NOT require CAMERA permission or open any camera preview stream.
 */
class TorchController(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var torchCameraId: String? = null
    private var patternJob: Job? = null
    private var timerJob: Job? = null
    private var thermalGuardJob: Job? = null
    private var isInternalSwitchInFlight = false
    private var callbackRegistered = false

    private val _state = MutableStateFlow(TorchState())
    val state: StateFlow<TorchState> = _state.asStateFlow()

    // Conservative continuous steady-beam thermal safety limit (25 minutes)
    private val thermalSafetyLimitMs = 25L * 60L * 1000L

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != torchCameraId) return
            if (isInternalSwitchInFlight) return

            val current = _state.value
            // During active SOS/Beacon we expect torch toggles from our pattern engine
            if (current.isPatternRunning) {
                _state.update { it.copy(isTorchOn = enabled) }
                return
            }

            // External toggle (system QS shade, lockscreen, OEM shortcut)
            val now = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isTorchOn = enabled,
                    isCameraUnavailable = false,
                    lastError = if (enabled) null else it.lastError,
                    continuousActiveSinceMillis = if (enabled) it.continuousActiveSinceMillis ?: now else null
                )
            }
            if (!enabled) {
                cancelTimerInternal(triggerCompletedEvent = false)
                stopThermalGuard()
            } else {
                startThermalGuard()
            }
            notifyExternalSurfaces()
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId != torchCameraId) return
            stopPatternInternal(turnHardwareOff = false)
            cancelTimerInternal(triggerCompletedEvent = false)
            stopThermalGuard()
            _state.update {
                it.copy(
                    isTorchOn = false,
                    isCameraUnavailable = true,
                    lastError = TorchError.CameraBusy,
                    continuousActiveSinceMillis = null
                )
            }
            notifyExternalSurfaces()
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId != torchCameraId) return
            _state.update { it.copy(currentStrengthLevel = newStrengthLevel.coerceIn(1, it.maxStrengthLevel)) }
        }
    }

    init {
        inspectHardware()
        registerCallbackIfNeeded()
    }

    fun inspectHardware() {
        val manager = cameraManager
        if (manager == null) {
            _state.update {
                it.copy(
                    isFlashAvailable = false,
                    supportsStrengthControl = false,
                    maxStrengthLevel = 1,
                    currentStrengthLevel = 1,
                    lastError = TorchError.NoFlash
                )
            }
            return
        }

        try {
            var chosenId: String? = null
            var fallbackId: String? = null
            var maxStrength = 1
            var defaultStrength = 1

            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue

                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    chosenId = id
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        maxStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                        defaultStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                    }
                    break
                } else if (fallbackId == null) {
                    fallbackId = id
                }
            }

            if (chosenId == null && fallbackId != null) {
                chosenId = fallbackId
                val chars = manager.getCameraCharacteristics(fallbackId)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    maxStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    defaultStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                }
            }

            torchCameraId = chosenId
            val supportsStrength = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1
            _state.update { current ->
                current.copy(
                    isFlashAvailable = chosenId != null,
                    supportsStrengthControl = supportsStrength,
                    maxStrengthLevel = maxStrength.coerceAtLeast(1),
                    currentStrengthLevel = if (supportsStrength) {
                        current.currentStrengthLevel.coerceIn(1, maxStrength).takeIf { current.currentStrengthLevel > 1 }
                            ?: defaultStrength.coerceIn(1, maxStrength)
                    } else {
                        1
                    },
                    lastError = if (chosenId == null) TorchError.NoFlash else null
                )
            }
        } catch (e: CameraAccessException) {
            _state.update {
                it.copy(
                    isFlashAvailable = false,
                    isCameraUnavailable = true,
                    lastError = mapCameraException(e)
                )
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isFlashAvailable = false,
                    lastError = TorchError.Unavailable
                )
            }
        }
    }

    private fun registerCallbackIfNeeded() {
        if (callbackRegistered) return
        val manager = cameraManager ?: return
        try {
            manager.registerTorchCallback(torchCallback, mainHandler)
            callbackRegistered = true
        } catch (_: Exception) {
            // Device may refuse callback registration in restricted state
        }
    }

    fun applySavedStrength(level: Int) {
        val current = _state.value
        if (!current.supportsStrengthControl) return
        val clamped = level.coerceIn(1, current.maxStrengthLevel)
        _state.update { it.copy(currentStrengthLevel = clamped) }
    }

    fun setStrengthLevel(level: Int) {
        val current = _state.value
        if (!current.supportsStrengthControl) return
        val clamped = level.coerceIn(1, current.maxStrengthLevel)
        _state.update { it.copy(currentStrengthLevel = clamped) }
        if (current.isTorchOn && !current.isPatternRunning) {
            applyHardwareTorch(enabled = true, strengthLevel = clamped)
        }
    }

    fun setBeaconInterval(intervalMs: Long) {
        val safe = intervalMs.coerceIn(600L, 4000L)
        val wasRunningBeacon = _state.value.isPatternRunning && _state.value.activeMode == TorchMode.BEACON
        _state.update { it.copy(beaconIntervalMs = safe) }
        if (wasRunningBeacon) {
            startMode(TorchMode.BEACON)
        }
    }

    fun selectMode(mode: TorchMode, autoStartIfActive: Boolean = false) {
        val current = _state.value
        if (mode == TorchMode.STEADY) {
            val wasEngaged = current.isLightEngaged
            stopPatternInternal(turnHardwareOff = !wasEngaged && !autoStartIfActive)
            _state.update { it.copy(activeMode = TorchMode.STEADY, lastError = null) }
            if (wasEngaged || autoStartIfActive) {
                turnOnSteady()
            } else {
                notifyExternalSurfaces()
            }
        } else {
            // Flashing modes NEVER start automatically; just switch or require explicit start
            if (autoStartIfActive) {
                startMode(mode)
            } else {
                if (current.isPatternRunning && current.activeMode != mode) {
                    stopPatternInternal(turnHardwareOff = true)
                }
                _state.update { it.copy(activeMode = mode, lastError = null) }
                notifyExternalSurfaces()
            }
        }
    }

    fun toggle(): Boolean {
        val current = _state.value
        return if (current.isLightEngaged) {
            turnOff()
            false
        } else {
            startMode(TorchMode.STEADY)
        }
    }

    fun toggleCurrentMode(): Boolean {
        val current = _state.value
        return if (current.isLightEngaged) {
            turnOff()
            false
        } else {
            startMode(current.activeMode)
        }
    }

    fun startMode(mode: TorchMode): Boolean {
        val current = _state.value
        if (!current.isFlashAvailable || torchCameraId == null) {
            inspectHardware()
        }
        if (!_state.value.isFlashAvailable || torchCameraId == null) {
            _state.update { it.copy(lastError = TorchError.NoFlash, isTorchOn = false, isPatternRunning = false) }
            notifyExternalSurfaces()
            return false
        }

        return when (mode) {
            TorchMode.STEADY -> turnOnSteady()
            TorchMode.SOS -> startPattern(TorchMode.SOS, TorchPatternEngine.sosSequence)
            TorchMode.BEACON -> startPattern(
                TorchMode.BEACON,
                TorchPatternEngine.beaconSequence(_state.value.beaconIntervalMs)
            )
        }
    }

    private fun turnOnSteady(): Boolean {
        stopPatternInternal(turnHardwareOff = false)
        val ok = applyHardwareTorch(enabled = true, strengthLevel = _state.value.currentStrengthLevel)
        if (ok) {
            val now = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isTorchOn = true,
                    isPatternRunning = false,
                    isCameraUnavailable = false,
                    activeMode = TorchMode.STEADY,
                    lastError = null,
                    continuousActiveSinceMillis = it.continuousActiveSinceMillis ?: now
                )
            }
            startThermalGuard()
        }
        notifyExternalSurfaces()
        return ok
    }

    private fun startPattern(mode: TorchMode, steps: List<TorchPatternEngine.Step>): Boolean {
        stopPatternInternal(turnHardwareOff = false)
        // Quick verification that hardware is accessible right now
        val firstOk = applyHardwareTorch(enabled = true, strengthLevel = _state.value.currentStrengthLevel)
        if (!firstOk) {
            notifyExternalSurfaces()
            return false
        }

        _state.update {
            it.copy(
                activeMode = mode,
                isPatternRunning = true,
                isTorchOn = true,
                isCameraUnavailable = false,
                lastError = null,
                continuousActiveSinceMillis = System.currentTimeMillis()
            )
        }
        startThermalGuard()
        notifyExternalSurfaces()

        patternJob = scope.launch {
            try {
                while (isActive) {
                    for (step in steps) {
                        if (!isActive) break
                        val ok = applyHardwareTorch(
                            enabled = step.torchOn,
                            strengthLevel = _state.value.currentStrengthLevel
                        )
                        if (!ok) {
                            _state.update {
                                it.copy(
                                    isPatternRunning = false,
                                    isTorchOn = false,
                                    continuousActiveSinceMillis = null
                                )
                            }
                            notifyExternalSurfaces()
                            return@launch
                        }
                        _state.update { it.copy(isTorchOn = step.torchOn) }
                        delay(step.durationMs)
                    }
                }
            } finally {
                // Guarantee flash turns off immediately on cancellation
                if (torchCameraId != null) {
                    applyHardwareTorch(enabled = false, strengthLevel = _state.value.currentStrengthLevel)
                }
            }
        }
        return true
    }

    fun turnOff(errorToKeep: TorchError? = null) {
        stopPatternInternal(turnHardwareOff = false)
        cancelTimerInternal(triggerCompletedEvent = false)
        stopThermalGuard()
        if (_state.value.isFlashAvailable && torchCameraId != null) {
            applyHardwareTorch(enabled = false, strengthLevel = _state.value.currentStrengthLevel)
        }
        _state.update {
            it.copy(
                isTorchOn = false,
                isPatternRunning = false,
                lastError = errorToKeep,
                continuousActiveSinceMillis = null
            )
        }
        notifyExternalSurfaces()
    }

    fun startTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 180)
        val durationMs = safeMinutes * 60L * 1000L
        val endTime = System.currentTimeMillis() + durationMs

        // Ensure torch turns on if currently off
        if (!_state.value.isLightEngaged && _state.value.isFlashAvailable) {
            startMode(_state.value.activeMode)
        }

        scheduleTimerAlarm(endTime)
        _state.update {
            it.copy(
                timerEndTimeMillis = endTime,
                timerRemainingMillis = durationMs
            )
        }
        startTimerTicker(endTime)
        notifyExternalSurfaces()
    }

    fun cancelTimer() {
        cancelTimerInternal(triggerCompletedEvent = false)
        notifyExternalSurfaces()
    }

    fun onTimerExpiredFromReceiver() {
        stopPatternInternal(turnHardwareOff = false)
        stopThermalGuard()
        if (_state.value.isFlashAvailable && torchCameraId != null) {
            applyHardwareTorch(enabled = false, strengthLevel = _state.value.currentStrengthLevel)
        }
        timerJob?.cancel()
        timerJob = null
        _state.update {
            it.copy(
                isTorchOn = false,
                isPatternRunning = false,
                timerEndTimeMillis = null,
                timerRemainingMillis = 0L,
                timerCompletedEvent = System.currentTimeMillis(),
                continuousActiveSinceMillis = null
            )
        }
        notifyExternalSurfaces()
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    fun syncTimerAfterResume() {
        val endTime = _state.value.timerEndTimeMillis ?: return
        val remaining = endTime - System.currentTimeMillis()
        if (remaining <= 0L) {
            onTimerExpiredFromReceiver()
        } else {
            _state.update { it.copy(timerRemainingMillis = remaining) }
            if (timerJob?.isActive != true) {
                startTimerTicker(endTime)
            }
        }
    }

    private fun startTimerTicker(endTimeMillis: Long) {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                val remaining = endTimeMillis - System.currentTimeMillis()
                if (remaining <= 0L) {
                    onTimerExpiredFromReceiver()
                    break
                }
                _state.update { it.copy(timerRemainingMillis = remaining) }
                delay(250L)
            }
        }
    }

    private fun cancelTimerInternal(triggerCompletedEvent: Boolean) {
        timerJob?.cancel()
        timerJob = null
        cancelTimerAlarm()
        _state.update {
            it.copy(
                timerEndTimeMillis = null,
                timerRemainingMillis = 0L,
                timerCompletedEvent = if (triggerCompletedEvent) System.currentTimeMillis() else it.timerCompletedEvent
            )
        }
    }

    private fun scheduleTimerAlarm(triggerAtMillis: Long) {
        val manager = alarmManager ?: return
        val pending = timerPendingIntent() ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: Exception) {
            // In-process coroutine timer still works as fallback
        }
    }

    private fun cancelTimerAlarm() {
        val manager = alarmManager ?: return
        val pending = timerPendingIntent() ?: return
        try {
            manager.cancel(pending)
        } catch (_: Exception) {
            // Ignore
        }
    }

    private fun timerPendingIntent(): PendingIntent? {
        val intent = Intent(context, TorchActionReceiver::class.java).apply {
            action = TorchActionReceiver.ACTION_TIMER_EXPIRED
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, 1042, intent, flags)
    }

    private fun stopPatternInternal(turnHardwareOff: Boolean) {
        patternJob?.cancel()
        patternJob = null
        if (turnHardwareOff && _state.value.isFlashAvailable && torchCameraId != null) {
            applyHardwareTorch(enabled = false, strengthLevel = _state.value.currentStrengthLevel)
        }
        _state.update { it.copy(isPatternRunning = false) }
    }

    private fun startThermalGuard() {
        thermalGuardJob?.cancel()
        thermalGuardJob = scope.launch {
            delay(thermalSafetyLimitMs)
            if (_state.value.isLightEngaged) {
                turnOff(errorToKeep = TorchError.ThermalGuard)
            }
        }
    }

    private fun stopThermalGuard() {
        thermalGuardJob?.cancel()
        thermalGuardJob = null
    }

    private fun applyHardwareTorch(enabled: Boolean, strengthLevel: Int): Boolean {
        val manager = cameraManager ?: return false
        val id = torchCameraId ?: return false
        isInternalSwitchInFlight = true
        return try {
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && _state.value.supportsStrengthControl) {
                val safeLevel = strengthLevel.coerceIn(1, _state.value.maxStrengthLevel)
                manager.turnOnTorchWithStrengthLevel(id, safeLevel)
            } else {
                manager.setTorchMode(id, enabled)
            }
            true
        } catch (e: CameraAccessException) {
            _state.update {
                it.copy(
                    isCameraUnavailable = e.reason == CameraAccessException.CAMERA_IN_USE ||
                        e.reason == CameraAccessException.MAX_CAMERAS_IN_USE ||
                        e.reason == CameraAccessException.CAMERA_DISCONNECTED,
                    lastError = mapCameraException(e),
                    isTorchOn = false,
                    isPatternRunning = false
                )
            }
            false
        } catch (_: IllegalArgumentException) {
            _state.update { it.copy(lastError = TorchError.Unavailable, isTorchOn = false, isPatternRunning = false) }
            false
        } catch (_: SecurityException) {
            _state.update { it.copy(lastError = TorchError.CameraBusy, isTorchOn = false, isPatternRunning = false) }
            false
        } catch (_: Exception) {
            _state.update { it.copy(lastError = TorchError.Generic, isTorchOn = false, isPatternRunning = false) }
            false
        } finally {
            isInternalSwitchInFlight = false
        }
    }

    private fun mapCameraException(e: CameraAccessException): TorchError = when (e.reason) {
        CameraAccessException.CAMERA_IN_USE,
        CameraAccessException.MAX_CAMERAS_IN_USE -> TorchError.CameraBusy
        CameraAccessException.CAMERA_DISCONNECTED,
        CameraAccessException.CAMERA_DISABLED -> TorchError.Unavailable
        else -> TorchError.Generic
    }

    private fun notifyExternalSurfaces() {
        NoctisWidgetUpdater.updateAllWidgets(context, _state.value)
        try {
            TileService.requestListeningState(
                context,
                ComponentName(context, NoctisTileService::class.java)
            )
        } catch (_: Exception) {
            // Safe ignore on restricted ROMs
        }
    }
}

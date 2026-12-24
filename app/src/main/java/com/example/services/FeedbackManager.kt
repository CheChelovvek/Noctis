package com.example.services

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class FeedbackManager(private val context: Context) {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun performToggleFeedback(isTurningOn: Boolean, haptics: Boolean, sound: Boolean) {
        if (haptics) {
            val vib = vibrator
            if (vib?.hasVibrator() == true) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val effectId = if (isTurningOn) {
                            VibrationEffect.EFFECT_HEAVY_CLICK
                        } else {
                            VibrationEffect.EFFECT_CLICK
                        }
                        vib.vibrate(VibrationEffect.createPredefined(effectId))
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val duration = if (isTurningOn) 28L else 18L
                        val amplitude = if (isTurningOn) 180 else 110
                        vib.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(if (isTurningOn) 28L else 18L)
                    }
                } catch (_: Exception) {
                    // Ignore OEM vibration quirks
                }
            }
        }

        if (sound) {
            try {
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.45f)
            } catch (_: Exception) {
                // Ignore audio errors
            }
        }
    }

    fun performSubtleTick(haptics: Boolean) {
        if (!haptics) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(10L, 65))
            }
        } catch (_: Exception) {
            // Ignore OEM vibration quirks
        }
    }
}

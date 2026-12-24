package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.NoctisApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TorchActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? NoctisApplication ?: return
        val controller = app.container.torchController
        val settingsRepo = app.container.settingsRepository
        val feedback = app.container.feedbackManager

        when (intent.action) {
            ACTION_TOGGLE_TORCH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    try {
                        val settings = settingsRepo.settingsFlow.first()
                        controller.applySavedStrength(settings.savedStrengthLevel)
                        val turnedOn = controller.toggle()
                        feedback.performToggleFeedback(
                            isTurningOn = turnedOn,
                            haptics = settings.hapticsEnabled,
                            sound = settings.soundEnabled
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_TURN_OFF_TORCH -> {
                controller.turnOff()
            }

            ACTION_TIMER_EXPIRED -> {
                controller.onTimerExpiredFromReceiver()
            }

            ACTION_START_QUICK_TIMER -> {
                val pendingResult = goAsync()
                val minutes = intent.getIntExtra(EXTRA_TIMER_MINUTES, 5)
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    try {
                        val settings = settingsRepo.settingsFlow.first()
                        controller.applySavedStrength(settings.savedStrengthLevel)
                        val current = controller.state.value
                        if (current.hasActiveTimer) {
                            controller.cancelTimer()
                        } else {
                            controller.startTimer(minutes)
                        }
                        feedback.performSubtleTick(settings.hapticsEnabled)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TORCH = "com.aistudio.noctis.action.TOGGLE_TORCH"
        const val ACTION_TURN_OFF_TORCH = "com.aistudio.noctis.action.TURN_OFF_TORCH"
        const val ACTION_TIMER_EXPIRED = "com.aistudio.noctis.action.TIMER_EXPIRED"
        const val ACTION_START_QUICK_TIMER = "com.aistudio.noctis.action.START_QUICK_TIMER"
        const val EXTRA_TIMER_MINUTES = "extra_timer_minutes"
    }
}

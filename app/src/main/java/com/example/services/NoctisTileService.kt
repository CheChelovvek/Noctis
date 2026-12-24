package com.example.services

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.NoctisApplication
import com.example.R
import com.example.domain.AppLanguage
import com.example.localization.LocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoctisTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? NoctisApplication ?: return
        val controller = app.container.torchController
        val settingsRepo = app.container.settingsRepository
        val feedback = app.container.feedbackManager

        scope.launch {
            val settings = settingsRepo.settingsFlow.first()
            controller.applySavedStrength(settings.savedStrengthLevel)
            val turnedOn = controller.toggle()
            feedback.performToggleFeedback(
                isTurningOn = turnedOn,
                haptics = settings.hapticsEnabled,
                sound = settings.soundEnabled
            )
            refreshTile(settings.language)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshTile(overrideLanguage: AppLanguage? = null) {
        val tile = qsTile ?: return
        val app = applicationContext as? NoctisApplication ?: return
        val torchState = app.container.torchController.state.value

        scope.launch {
            val language = overrideLanguage ?: try {
                app.container.settingsRepository.settingsFlow.first().language
            } catch (_: Exception) {
                AppLanguage.SYSTEM
            }
            val localized = LocaleHelper.wrapContext(applicationContext, language)

            tile.label = localized.getString(R.string.app_name)
            when {
                !torchState.isFlashAvailable -> {
                    tile.state = Tile.STATE_UNAVAILABLE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = localized.getString(R.string.tile_subtitle_unavailable)
                    }
                }
                torchState.isLightEngaged -> {
                    tile.state = Tile.STATE_ACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = localized.getString(R.string.tile_subtitle_on)
                    }
                }
                else -> {
                    tile.state = Tile.STATE_INACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = localized.getString(R.string.tile_subtitle_off)
                    }
                }
            }
            tile.updateTile()
        }
    }
}

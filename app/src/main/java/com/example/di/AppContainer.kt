package com.example.di

import android.content.Context
import com.example.data.SettingsRepository
import com.example.services.FeedbackManager
import com.example.services.TorchController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settingsRepository = SettingsRepository(appContext)
    val torchController = TorchController(appContext)
    val feedbackManager = FeedbackManager(appContext)
}

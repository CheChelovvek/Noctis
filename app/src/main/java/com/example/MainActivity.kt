package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.localization.LocaleHelper
import com.example.ui.components.StrobeWarningDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModesScreen
import com.example.ui.screens.ScreenLightScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NoctisTheme
import com.example.viewmodel.NoctisViewModel
import com.example.widgets.NoctisWidgetUpdater

object NoctisRoutes {
    const val HOME = "home"
    const val SCREEN_LIGHT = "screen_light"
    const val MODES = "modes"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private var initialWidgetRoute: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        initialWidgetRoute = intent?.getStringExtra(NoctisWidgetUpdater.EXTRA_OPEN_ROUTE)

        val app = application as NoctisApplication
        val factory = NoctisViewModel.Factory(
            context = applicationContext,
            torchController = app.container.torchController,
            settingsRepository = app.container.settingsRepository,
            feedbackManager = app.container.feedbackManager
        )

        setContent {
            val vm: NoctisViewModel = viewModel(factory = factory)
            val settings by vm.settings.collectAsStateWithLifecycle()

            // Dynamically adapt system bar icon contrast when user toggles dark/light theme
            DisposableEffect(settings.darkThemeEnabled) {
                enableEdgeToEdge(
                    statusBarStyle = if (settings.darkThemeEnabled) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (settings.darkThemeEnabled) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }

            // Instant runtime localization across all 7 languages
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, settings.language) {
                LocaleHelper.wrapContext(baseContext, settings.language)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                androidx.compose.ui.platform.LocalConfiguration provides localizedContext.resources.configuration
            ) {
                NoctisTheme(settings = settings) {
                    NoctisAppRoot(
                        viewModel = vm,
                        initialRouteExtra = initialWidgetRoute
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialWidgetRoute = intent.getStringExtra(NoctisWidgetUpdater.EXTRA_OPEN_ROUTE)
    }
}

@Composable
private fun NoctisAppRoot(
    viewModel: NoctisViewModel,
    initialRouteExtra: String?
) {
    val navController = rememberNavController()
    val torchState by viewModel.torchState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val screenLightUi by viewModel.screenLightUi.collectAsStateWithLifecycle()
    val pendingStrobeMode by viewModel.pendingStrobeMode.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_STOP -> viewModel.onAppStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(initialRouteExtra) {
        if (initialRouteExtra == NoctisWidgetUpdater.ROUTE_SCREEN_LIGHT) {
            navController.navigate(NoctisRoutes.SCREEN_LIGHT) {
                launchSingleTop = true
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = NoctisRoutes.HOME,
            enterTransition = {
                if (settings.animationsEnabled) {
                    fadeIn() + slideInHorizontally { it / 14 }
                } else {
                    fadeIn()
                }
            },
            exitTransition = {
                if (settings.animationsEnabled) {
                    fadeOut() + slideOutHorizontally { -it / 18 }
                } else {
                    fadeOut()
                }
            },
            popEnterTransition = {
                if (settings.animationsEnabled) {
                    fadeIn() + slideInHorizontally { -it / 18 }
                } else {
                    fadeIn()
                }
            },
            popExitTransition = {
                if (settings.animationsEnabled) {
                    fadeOut() + slideOutHorizontally { it / 14 }
                } else {
                    fadeOut()
                }
            }
        ) {
            composable(NoctisRoutes.HOME) {
                HomeScreen(
                    torchState = torchState,
                    settings = settings,
                    onToggleTorch = viewModel::toggleMainTorch,
                    onStrengthChange = viewModel::setStrengthLevel,
                    onStartTimer = viewModel::startTimer,
                    onCancelTimer = viewModel::cancelTimer,
                    onDismissError = viewModel::clearError,
                    onOpenScreenLight = {
                        viewModel.resetScreenLightUi()
                        navController.navigate(NoctisRoutes.SCREEN_LIGHT)
                    },
                    onOpenModes = { navController.navigate(NoctisRoutes.MODES) },
                    onOpenSettings = { navController.navigate(NoctisRoutes.SETTINGS) }
                )
            }

            composable(NoctisRoutes.SCREEN_LIGHT) {
                ScreenLightScreen(
                    settings = settings,
                    uiState = screenLightUi,
                    onSelectPreset = viewModel::setScreenLightPreset,
                    onBrightnessChange = viewModel::setScreenLightBrightness,
                    onKelvinChange = viewModel::setScreenLightKelvin,
                    onHueChange = viewModel::setScreenLightHue,
                    onSaturationChange = viewModel::setScreenLightSaturation,
                    onToggleLock = viewModel::toggleScreenLightLock,
                    onToggleControls = viewModel::toggleScreenLightControlsVisibility,
                    onToggleFullscreen = viewModel::setScreenLightFullscreen,
                    onExit = { navController.popBackStack() }
                )
            }

            composable(NoctisRoutes.MODES) {
                ModesScreen(
                    torchState = torchState,
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onActivateMode = viewModel::requestModeActivation,
                    onStopAll = viewModel::stopAllLight,
                    onBeaconIntervalChange = viewModel::setBeaconInterval,
                    onOpenScreenLight = {
                        viewModel.resetScreenLightUi()
                        navController.navigate(NoctisRoutes.SCREEN_LIGHT)
                    },
                    onStartTimer = viewModel::startTimer,
                    onCancelTimer = viewModel::cancelTimer
                )
            }

            composable(NoctisRoutes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onLanguageChange = viewModel::setLanguage,
                    onHapticsChange = viewModel::setHapticsEnabled,
                    onSoundChange = viewModel::setSoundEnabled,
                    onLaunchBehaviorChange = viewModel::setLaunchBehavior,
                    onRememberModeChange = viewModel::setRememberLastMode,
                    onDarkThemeChange = viewModel::setDarkThemeEnabled,
                    onAccentToneChange = viewModel::setAccentTone,
                    onGlowIntensityChange = viewModel::setGlowIntensity,
                    onAnimationsChange = viewModel::setAnimationsEnabled,
                    onSurfaceOpacityChange = viewModel::setSurfaceOpacity,
                    onUiScaleChange = viewModel::setUiScale,
                    onDefaultTimerChange = viewModel::setDefaultTimerMinutes,
                    onBackgroundBehaviorChange = viewModel::setBackgroundBehavior
                )
            }
        }
    }

    if (pendingStrobeMode != null) {
        StrobeWarningDialog(
            onConfirm = viewModel::confirmStrobeWarning,
            onDismiss = viewModel::dismissStrobeWarning
        )
    }
}

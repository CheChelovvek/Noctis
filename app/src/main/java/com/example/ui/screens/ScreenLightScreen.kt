package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.domain.NoctisSettings
import com.example.domain.ScreenLightPreset
import com.example.domain.ScreenLightUiState
import com.example.domain.TorchPatternEngine
import kotlin.math.roundToInt

@Composable
fun ScreenLightScreen(
    settings: NoctisSettings,
    uiState: ScreenLightUiState,
    onSelectPreset: (ScreenLightPreset) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKelvinChange: (Int) -> Unit,
    onHueChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onToggleLock: () -> Unit,
    onToggleControls: () -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val view = LocalView.current
    val activity = view.context as? Activity

    // Manage per-window brightness ONLY (never alters system brightness!) and keep-screen-on
    DisposableEffect(activity, settings.screenLightBrightness, uiState.isFullscreen) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val lp = window.attributes
            lp.screenBrightness = settings.screenLightBrightness.coerceIn(0.08f, 1f)
            window.attributes = lp

            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (uiState.isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = window.attributes
                lp.screenBrightness = originalBrightness
                window.attributes = lp
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val lightColor = remember(
        settings.screenLightPreset,
        settings.screenLightKelvin,
        settings.screenLightHue,
        settings.screenLightSaturation
    ) {
        if (settings.screenLightPreset == ScreenLightPreset.CUSTOM) {
            val hsv = floatArrayOf(
                settings.screenLightHue.coerceIn(0f, 360f),
                settings.screenLightSaturation.coerceIn(0f, 1f),
                1f
            )
            Color(android.graphics.Color.HSVToColor(hsv))
        } else {
            Color(TorchPatternEngine.kelvinToArgb(settings.screenLightKelvin))
        }
    }

    val panelBg = Color(0xCC0D0F13)
    val panelBorder = Color(0x40FFFFFF)
    val panelTextPrimary = Color(0xFFF2F3F5)
    val panelTextSecondary = Color(0xFFB5BAC4)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(lightColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls
            )
            .testTag("screen_light_canvas")
    ) {
        // Top minimal exit & lock bar
        AnimatedVisibility(
            visible = uiState.showControls && !uiState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = panelBg,
                    border = BorderStroke(0.8.dp, panelBorder)
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("screen_light_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.screen_light_exit),
                            tint = panelTextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = panelBg,
                    border = BorderStroke(0.8.dp, panelBorder)
                ) {
                    Text(
                        text = stringResource(R.string.screen_light_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = panelTextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = panelBg,
                        border = BorderStroke(0.8.dp, panelBorder)
                    ) {
                        IconButton(
                            onClick = { onToggleFullscreen(!uiState.isFullscreen) },
                            modifier = Modifier.testTag("screen_light_fullscreen_btn")
                        ) {
                            Icon(
                                imageVector = if (uiState.isFullscreen) {
                                    Icons.Outlined.FullscreenExit
                                } else {
                                    Icons.Outlined.Fullscreen
                                },
                                contentDescription = stringResource(R.string.screen_light_fullscreen),
                                tint = panelTextPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = panelBg,
                        border = BorderStroke(0.8.dp, panelBorder)
                    ) {
                        IconButton(
                            onClick = onToggleLock,
                            modifier = Modifier.testTag("screen_light_lock_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = stringResource(R.string.screen_light_lock),
                                tint = panelTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Locked floating unlock handle (press-and-hold prevents accidental taps)
        AnimatedVisibility(
            visible = uiState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { onToggleLock() }
                        )
                    }
                    .testTag("screen_light_unlock_pill"),
                shape = RoundedCornerShape(50),
                color = panelBg,
                border = BorderStroke(0.9.dp, panelBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = stringResource(R.string.screen_light_unlock),
                        tint = panelTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.screen_light_locked_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = panelTextPrimary
                    )
                }
            }
        }

        // Bottom frosted control deck
        AnimatedVisibility(
            visible = uiState.showControls && !uiState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(panelBg)
                    .border(0.9.dp, panelBorder, RoundedCornerShape(26.dp))
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Presets row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            ScreenLightPreset.WHITE to stringResource(R.string.screen_light_preset_white),
                            ScreenLightPreset.WARM to stringResource(R.string.screen_light_preset_warm),
                            ScreenLightPreset.COOL to stringResource(R.string.screen_light_preset_cool),
                            ScreenLightPreset.CUSTOM to stringResource(R.string.screen_light_preset_custom)
                        )
                        presets.forEach { (preset, label) ->
                            val selected = settings.screenLightPreset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectPreset(preset) }
                                    .testTag("screen_preset_${preset.key}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(0x38FFFFFF) else Color(0x14FFFFFF),
                                border = BorderStroke(
                                    0.85.dp,
                                    if (selected) Color.White else Color(0x28FFFFFF)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = panelTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Brightness slider (window-only)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.screen_light_brightness),
                                style = MaterialTheme.typography.bodySmall,
                                color = panelTextSecondary
                            )
                            Text(
                                text = stringResource(
                                    R.string.label_intensity_percent,
                                    (settings.screenLightBrightness * 100f).roundToInt()
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = panelTextPrimary
                            )
                        }
                        Slider(
                            value = settings.screenLightBrightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.08f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x40FFFFFF)
                            ),
                            modifier = Modifier.testTag("screen_light_brightness_slider")
                        )
                    }

                    // Kelvin temperature OR custom Hue/Saturation
                    if (settings.screenLightPreset != ScreenLightPreset.CUSTOM) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.screen_light_temperature),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = panelTextSecondary
                                )
                                Text(
                                    text = stringResource(R.string.screen_light_kelvin, settings.screenLightKelvin),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = panelTextPrimary
                                )
                            }
                            Slider(
                                value = settings.screenLightKelvin.toFloat(),
                                onValueChange = { onKelvinChange(it.roundToInt()) },
                                valueRange = 2200f..9000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color(0xFFFFE6C2),
                                    inactiveTrackColor = Color(0xFFCCE0FF).copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.testTag("screen_light_kelvin_slider")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Red,
                                                Color.Yellow,
                                                Color.Green,
                                                Color.Cyan,
                                                Color.Blue,
                                                Color.Magenta,
                                                Color.Red
                                            )
                                        )
                                    )
                            )
                            Text(
                                text = stringResource(R.string.screen_light_hue),
                                style = MaterialTheme.typography.bodySmall,
                                color = panelTextSecondary
                            )
                            Slider(
                                value = settings.screenLightHue,
                                onValueChange = onHueChange,
                                valueRange = 0f..360f,
                                colors = SliderDefaults.colors(
                                    thumbColor = lightColor,
                                    activeTrackColor = lightColor,
                                    inactiveTrackColor = Color(0x40FFFFFF)
                                )
                            )
                            Text(
                                text = stringResource(R.string.screen_light_saturation),
                                style = MaterialTheme.typography.bodySmall,
                                color = panelTextSecondary
                            )
                            Slider(
                                value = settings.screenLightSaturation,
                                onValueChange = onSaturationChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = lightColor,
                                    inactiveTrackColor = Color(0x40FFFFFF)
                                )
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.screen_light_color_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = panelTextSecondary
                    )
                }
            }
        }
    }
}

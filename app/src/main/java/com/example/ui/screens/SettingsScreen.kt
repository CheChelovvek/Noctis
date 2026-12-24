package com.example.ui.screens

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AccentTone
import com.example.domain.AppLanguage
import com.example.domain.BackgroundBehavior
import com.example.domain.LaunchBehavior
import com.example.domain.NoctisSettings
import com.example.domain.UiScale
import com.example.services.NoctisTileService
import com.example.ui.components.InfoDialog
import com.example.ui.components.NoctisGlassCard
import com.example.ui.components.NoctisSectionHeader
import com.example.ui.theme.LocalNoctisTokens
import com.example.widgets.NoctisCompactWidgetProvider
import com.example.widgets.NoctisWideWidgetProvider
import kotlin.math.roundToInt

private enum class SettingsDialogType {
    LANGUAGE,
    DEFAULT_TIMER,
    ABOUT,
    PRIVACY,
    PERMISSIONS,
    TILE_HELP,
    WIDGETS_HELP
}

@Composable
fun SettingsScreen(
    settings: NoctisSettings,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onLaunchBehaviorChange: (LaunchBehavior) -> Unit,
    onRememberModeChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onAccentToneChange: (AccentTone) -> Unit,
    onGlowIntensityChange: (Float) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onSurfaceOpacityChange: (Float) -> Unit,
    onUiScaleChange: (UiScale) -> Unit,
    onDefaultTimerChange: (Int) -> Unit,
    onBackgroundBehaviorChange: (BackgroundBehavior) -> Unit
) {
    BackHandler(onBack = onBack)

    val tokens = LocalNoctisTokens.current
    val context = LocalContext.current
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    val currentLanguageLabel = if (settings.language == AppLanguage.SYSTEM) {
        stringResource(R.string.setting_language_system)
    } else {
        settings.language.nativeName
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgPrimary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tokens.glassSurface(elevated = false),
                        border = BorderStroke(0.85.dp, tokens.borderSubtle)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = tokens.accent
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                }

                // SECTION: GENERAL
                NoctisSectionHeader(stringResource(R.string.settings_section_general))
                NoctisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsClickRow(
                        title = stringResource(R.string.setting_language),
                        value = currentLanguageLabel,
                        onClick = { activeDialog = SettingsDialogType.LANGUAGE },
                        testTag = "setting_language_row"
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.setting_haptics),
                        subtitle = stringResource(R.string.setting_haptics_desc),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                        testTag = "setting_haptics_switch"
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.setting_sound),
                        subtitle = stringResource(R.string.setting_sound_desc),
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundChange,
                        testTag = "setting_sound_switch"
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_launch_behavior),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                        SegmentedOptions(
                            options = listOf(
                                LaunchBehavior.STANDBY to stringResource(R.string.setting_launch_standby),
                                LaunchBehavior.STEADY_ON to stringResource(R.string.setting_launch_steady)
                            ),
                            selected = settings.launchBehavior,
                            onSelect = onLaunchBehaviorChange
                        )
                    }
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.setting_remember_mode),
                        subtitle = stringResource(R.string.setting_remember_mode_desc),
                        checked = settings.rememberLastMode,
                        onCheckedChange = onRememberModeChange
                    )
                }

                // SECTION: APPEARANCE
                NoctisSectionHeader(stringResource(R.string.settings_section_appearance))
                NoctisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.setting_dark_theme),
                        subtitle = stringResource(R.string.setting_dark_theme_desc),
                        checked = settings.darkThemeEnabled,
                        onCheckedChange = onDarkThemeChange,
                        testTag = "setting_dark_theme_switch"
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_accent_tone),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                        SegmentedOptions(
                            options = listOf(
                                AccentTone.SILVER to stringResource(R.string.accent_silver),
                                AccentTone.TITANIUM to stringResource(R.string.accent_titanium),
                                AccentTone.WARM_PLATINUM to stringResource(R.string.accent_warm_platinum)
                            ),
                            selected = settings.accentTone,
                            onSelect = onAccentToneChange
                        )
                    }
                    SettingsDivider()
                    SettingsSliderRow(
                        title = stringResource(R.string.setting_glow_intensity),
                        value = settings.glowIntensity,
                        valueLabel = "${(settings.glowIntensity * 100f).roundToInt()}%",
                        valueRange = 0f..1f,
                        onValueChange = onGlowIntensityChange
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.setting_animations),
                        subtitle = stringResource(R.string.setting_animations_desc),
                        checked = settings.animationsEnabled,
                        onCheckedChange = onAnimationsChange
                    )
                    SettingsDivider()
                    SettingsSliderRow(
                        title = stringResource(R.string.setting_surface_opacity),
                        value = settings.surfaceOpacity,
                        valueLabel = "${(settings.surfaceOpacity * 100f).roundToInt()}%",
                        valueRange = 0.45f..1f,
                        onValueChange = onSurfaceOpacityChange
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_ui_scale),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                        SegmentedOptions(
                            options = listOf(
                                UiScale.COMPACT to stringResource(R.string.scale_compact),
                                UiScale.STANDARD to stringResource(R.string.scale_standard),
                                UiScale.COMFORTABLE to stringResource(R.string.scale_comfortable)
                            ),
                            selected = settings.uiScale,
                            onSelect = onUiScaleChange
                        )
                    }
                }

                // SECTION: CONTROLS
                NoctisSectionHeader(stringResource(R.string.settings_section_controls))
                NoctisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsClickRow(
                        title = stringResource(R.string.setting_default_timer),
                        value = stringResource(R.string.timer_minute_short, settings.defaultTimerMinutes),
                        onClick = { activeDialog = SettingsDialogType.DEFAULT_TIMER },
                        testTag = "setting_default_timer_row"
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_background_behavior),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                        SegmentedOptions(
                            options = listOf(
                                BackgroundBehavior.KEEP_ON to stringResource(R.string.bg_keep_on),
                                BackgroundBehavior.TURN_OFF to stringResource(R.string.bg_turn_off)
                            ),
                            selected = settings.backgroundBehavior,
                            onSelect = onBackgroundBehaviorChange
                        )
                    }
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.setting_quick_tile),
                        subtitle = stringResource(R.string.setting_quick_tile_desc),
                        onClick = {
                            requestAddQuickTile(
                                context = context,
                                onFallback = { activeDialog = SettingsDialogType.TILE_HELP }
                            )
                        },
                        testTag = "setting_quick_tile_row"
                    )
                    SettingsDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setting_widgets),
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.setting_widgets_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pinWidget(
                                        context = context,
                                        provider = NoctisCompactWidgetProvider::class.java,
                                        onUnsupported = { activeDialog = SettingsDialogType.WIDGETS_HELP }
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pin_widget_compact_btn"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.85.dp, tokens.borderBright)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_widget_pin_compact),
                                    color = tokens.textPrimary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    pinWidget(
                                        context = context,
                                        provider = NoctisWideWidgetProvider::class.java,
                                        onUnsupported = { activeDialog = SettingsDialogType.WIDGETS_HELP }
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pin_widget_wide_btn"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.85.dp, tokens.borderBright)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_widget_pin_wide),
                                    color = tokens.textPrimary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // SECTION: INFO
                NoctisSectionHeader(stringResource(R.string.settings_section_info))
                NoctisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsClickRow(
                        title = stringResource(R.string.setting_version),
                        value = BuildConfig.VERSION_NAME,
                        showChevron = false,
                        onClick = {}
                    )
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.setting_about),
                        onClick = { activeDialog = SettingsDialogType.ABOUT }
                    )
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.setting_privacy),
                        onClick = { activeDialog = SettingsDialogType.PRIVACY }
                    )
                    SettingsDivider()
                    SettingsClickRow(
                        title = stringResource(R.string.setting_permissions),
                        onClick = { activeDialog = SettingsDialogType.PERMISSIONS }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    when (activeDialog) {
        SettingsDialogType.LANGUAGE -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = tokens.surfaceElevated,
                shape = RoundedCornerShape(28.dp),
                titleContentColor = tokens.textPrimary,
                title = { Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.headlineMedium) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        AppLanguage.entries.forEach { lang ->
                            val label = if (lang == AppLanguage.SYSTEM) {
                                stringResource(R.string.setting_language_system)
                            } else {
                                lang.nativeName
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onLanguageChange(lang)
                                        activeDialog = null
                                    }
                                    .padding(horizontal = 4.dp)
                                    .testTag("lang_option_${lang.tag}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.language == lang,
                                    onClick = {
                                        onLanguageChange(lang)
                                        activeDialog = null
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = tokens.accentGlow,
                                        unselectedColor = tokens.textSecondary
                                    )
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { activeDialog = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.cd_close), color = tokens.textSecondary)
                    }
                }
            )
        }

        SettingsDialogType.DEFAULT_TIMER -> {
            val options = listOf(1, 5, 10, 15, 30, 60)
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = tokens.surfaceElevated,
                shape = RoundedCornerShape(28.dp),
                titleContentColor = tokens.textPrimary,
                title = { Text(stringResource(R.string.setting_default_timer), style = MaterialTheme.typography.headlineMedium) },
                text = {
                    Column {
                        options.forEach { mins ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDefaultTimerChange(mins)
                                        activeDialog = null
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.defaultTimerMinutes == mins,
                                    onClick = {
                                        onDefaultTimerChange(mins)
                                        activeDialog = null
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = tokens.accentGlow,
                                        unselectedColor = tokens.textSecondary
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.timer_minute_short, mins),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { activeDialog = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.cd_close), color = tokens.textSecondary)
                    }
                }
            )
        }

        SettingsDialogType.ABOUT -> InfoDialog(
            title = stringResource(R.string.setting_about),
            body = stringResource(R.string.setting_about_body),
            onDismiss = { activeDialog = null }
        )

        SettingsDialogType.PRIVACY -> InfoDialog(
            title = stringResource(R.string.setting_privacy),
            body = stringResource(R.string.setting_privacy_body),
            onDismiss = { activeDialog = null }
        )

        SettingsDialogType.PERMISSIONS -> InfoDialog(
            title = stringResource(R.string.setting_permissions),
            body = stringResource(R.string.setting_permissions_body),
            onDismiss = { activeDialog = null }
        )

        SettingsDialogType.TILE_HELP -> InfoDialog(
            title = stringResource(R.string.setting_quick_tile),
            body = stringResource(R.string.setting_quick_tile_manual),
            onDismiss = { activeDialog = null }
        )

        SettingsDialogType.WIDGETS_HELP -> InfoDialog(
            title = stringResource(R.string.setting_widgets),
            body = stringResource(R.string.setting_widgets_hint),
            onDismiss = { activeDialog = null }
        )

        null -> Unit
    }
}

@Composable
private fun SettingsDivider() {
    val tokens = LocalNoctisTokens.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.6.dp,
        color = tokens.borderSubtle.copy(alpha = 0.7f)
    )
}

@Composable
private fun SettingsClickRow(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
    testTag: String = ""
) {
    val tokens = LocalNoctisTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = showChevron, onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    val tokens = LocalNoctisTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.bgPrimary,
                checkedTrackColor = tokens.accentGlow,
                uncheckedThumbColor = tokens.textSecondary,
                uncheckedTrackColor = tokens.surfaceElevated,
                uncheckedBorderColor = tokens.borderBright
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    value: Float,
    valueLabel: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalNoctisTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = tokens.accentGlow,
                activeTrackColor = tokens.accent,
                inactiveTrackColor = tokens.borderSubtle
            )
        )
    }
}

@Composable
private fun <T> SegmentedOptions(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val tokens = LocalNoctisTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (item, label) ->
            val isSelected = item == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(item) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) tokens.accent.copy(alpha = 0.18f) else tokens.surfaceElevated.copy(alpha = 0.55f),
                border = BorderStroke(
                    0.8.dp,
                    if (isSelected) tokens.accent.copy(alpha = 0.6f) else tokens.borderSubtle
                )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) tokens.textPrimary else tokens.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun requestAddQuickTile(context: Context, onFallback: () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager != null) {
            try {
                statusBarManager.requestAddTileService(
                    ComponentName(context, NoctisTileService::class.java),
                    context.getString(R.string.app_name),
                    Icon.createWithResource(context, R.drawable.ic_noctis_tile),
                    context.mainExecutor
                ) { result ->
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.setting_quick_tile_added),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                return
            } catch (_: Exception) {
                // Fall back to instructions
            }
        }
    }
    onFallback()
}

private fun pinWidget(context: Context, provider: Class<*>, onUnsupported: () -> Unit) {
    val manager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val component = ComponentName(context, provider)
        val ok = manager.requestPinAppWidget(component, null, null)
        if (!ok) onUnsupported()
    } else {
        Toast.makeText(
            context,
            context.getString(R.string.setting_widget_pin_unsupported),
            Toast.LENGTH_SHORT
        ).show()
        onUnsupported()
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sos
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.NoctisSettings
import com.example.domain.TorchMode
import com.example.domain.TorchPatternEngine
import com.example.domain.TorchState
import com.example.ui.components.NoctisGlassCard
import com.example.ui.components.TimerPickerDialog
import com.example.ui.theme.LocalNoctisTokens

@Composable
fun ModesScreen(
    torchState: TorchState,
    settings: NoctisSettings,
    onBack: () -> Unit,
    onActivateMode: (TorchMode) -> Unit,
    onStopAll: () -> Unit,
    onBeaconIntervalChange: (Long) -> Unit,
    onOpenScreenLight: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    BackHandler(onBack = onBack)

    val tokens = LocalNoctisTokens.current
    var showTimerDialog by remember { mutableStateOf(false) }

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
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            modifier = Modifier.testTag("modes_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = tokens.accent
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.modes_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                }

                // Instant stop bar when any light/flashing pattern is running
                AnimatedVisibility(
                    visible = torchState.isLightEngaged,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Button(
                        onClick = onStopAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("modes_stop_all_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGlow,
                            contentColor = tokens.bgPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.mode_stop),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 1. SOS
                ModeCard(
                    icon = Icons.Outlined.Sos,
                    title = stringResource(R.string.mode_sos),
                    subtitle = stringResource(R.string.mode_sos_desc),
                    isActive = torchState.isPatternRunning && torchState.activeMode == TorchMode.SOS,
                    onClick = { onActivateMode(TorchMode.SOS) },
                    testTag = "mode_card_sos"
                )

                // 2. Beacon with adjustable safe interval
                ModeCard(
                    icon = Icons.Outlined.Radar,
                    title = stringResource(R.string.mode_beacon),
                    subtitle = stringResource(R.string.mode_beacon_desc),
                    isActive = torchState.isPatternRunning && torchState.activeMode == TorchMode.BEACON,
                    onClick = { onActivateMode(TorchMode.BEACON) },
                    testTag = "mode_card_beacon",
                    footerContent = {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.beacon_interval_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            val intervals = listOf(800L to "0.8", 1500L to "1.5", 2500L to "2.5", 3500L to "3.5")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                intervals.forEach { (ms, label) ->
                                    val selected = torchState.beaconIntervalMs == ms
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onBeaconIntervalChange(ms) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) tokens.accent.copy(alpha = 0.18f) else tokens.surface,
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (selected) tokens.accent.copy(alpha = 0.6f) else tokens.borderSubtle
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = stringResource(R.string.beacon_interval_sec, label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) tokens.textPrimary else tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                )

                // 3. Screen Light
                ModeCard(
                    icon = Icons.Outlined.LightMode,
                    title = stringResource(R.string.mode_screen_light),
                    subtitle = stringResource(R.string.mode_screen_light_desc),
                    isActive = false,
                    onClick = onOpenScreenLight,
                    testTag = "mode_card_screen_light"
                )

                // 4. Steady Light
                ModeCard(
                    icon = Icons.Outlined.FlashOn,
                    title = stringResource(R.string.mode_steady),
                    subtitle = stringResource(R.string.mode_steady_desc),
                    isActive = torchState.isTorchOn && !torchState.isPatternRunning,
                    onClick = {
                        if (torchState.isTorchOn && !torchState.isPatternRunning) {
                            onStopAll()
                        } else {
                            onActivateMode(TorchMode.STEADY)
                        }
                    },
                    testTag = "mode_card_steady"
                )

                // 5. Timer
                val timerSubtitle = if (torchState.hasActiveTimer) {
                    stringResource(
                        R.string.timer_remaining,
                        TorchPatternEngine.formatRemainingTime(torchState.timerRemainingMillis)
                    )
                } else {
                    stringResource(R.string.mode_timer_desc)
                }
                ModeCard(
                    icon = Icons.Outlined.Timer,
                    title = stringResource(R.string.mode_timer),
                    subtitle = timerSubtitle,
                    isActive = torchState.hasActiveTimer,
                    onClick = { showTimerDialog = true },
                    testTag = "mode_card_timer"
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Safety note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.mode_safety_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }
    }

    if (showTimerDialog) {
        TimerPickerDialog(
            defaultMinutes = settings.defaultTimerMinutes,
            hasActiveTimer = torchState.hasActiveTimer,
            onSelectMinutes = onStartTimer,
            onCancelTimer = onCancelTimer,
            onDismiss = { showTimerDialog = false }
        )
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    footerContent: (@Composable () -> Unit)? = null
) {
    val tokens = LocalNoctisTokens.current

    NoctisGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        highlighted = isActive
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isActive) tokens.accentGlow else tokens.surfaceElevated
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) tokens.bgPrimary else tokens.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) tokens.accent.copy(alpha = 0.2f) else tokens.surfaceElevated,
                    border = BorderStroke(
                        0.75.dp,
                        if (isActive) tokens.accent.copy(alpha = 0.55f) else tokens.borderSubtle
                    )
                ) {
                    Text(
                        text = stringResource(if (isActive) R.string.mode_active_badge else R.string.mode_start_action),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isActive) tokens.textPrimary else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            footerContent?.invoke()
        }
    }
}

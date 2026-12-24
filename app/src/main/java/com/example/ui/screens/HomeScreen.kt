package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.NoctisSettings
import com.example.domain.TorchError
import com.example.domain.TorchMode
import com.example.domain.TorchPatternEngine
import com.example.domain.TorchState
import com.example.ui.components.NoctisGlassCard
import com.example.ui.components.NoctisQuickActionButton
import com.example.ui.components.NoctisStatusPill
import com.example.ui.components.TimerPickerDialog
import com.example.ui.theme.LocalNoctisTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeScreen(
    torchState: TorchState,
    settings: NoctisSettings,
    onToggleTorch: () -> Unit,
    onStrengthChange: (Int) -> Unit,
    onStartTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismissError: () -> Unit,
    onOpenScreenLight: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tokens = LocalNoctisTokens.current
    var showTimerDialog by remember { mutableStateOf(false) }

    val isOn = torchState.isLightEngaged
    val glowStrength by animateFloatAsState(
        targetValue = if (isOn) tokens.glowIntensity else 0f,
        animationSpec = tween(
            durationMillis = if (tokens.animationsEnabled) 320 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "bg_glow"
    )

    val statusText = when {
        torchState.lastError != null -> torchErrorMessage(torchState.lastError)
        !torchState.isFlashAvailable -> stringResource(R.string.status_no_flash)
        torchState.isPatternRunning && torchState.activeMode == TorchMode.SOS -> stringResource(R.string.status_active_sos)
        torchState.isPatternRunning && torchState.activeMode == TorchMode.BEACON -> stringResource(R.string.status_active_beacon)
        torchState.isTorchOn -> stringResource(R.string.status_active_steady)
        else -> stringResource(R.string.status_ready)
    }

    val modeLabel = when (torchState.activeMode) {
        TorchMode.STEADY -> stringResource(R.string.mode_steady)
        TorchMode.SOS -> stringResource(R.string.mode_sos)
        TorchMode.BEACON -> stringResource(R.string.mode_beacon)
    }

    val isWarning = torchState.lastError != null || !torchState.isFlashAvailable

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgPrimary)
    ) {
        // Subtle ambient OLED optical aura behind dial
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.43f)
            val maxRadius = size.minDimension * 0.78f
            val baseAlpha = if (tokens.isDark) 0.16f else 0.11f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.accentGlow.copy(alpha = baseAlpha * (0.18f + glowStrength)),
                        tokens.accent.copy(alpha = baseAlpha * 0.35f * glowStrength),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )
            // Subtle top horizon sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tokens.bgSecondary.copy(alpha = if (tokens.isDark) 0.7f else 0.4f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.24f
                )
            )
        }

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
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = 4.2.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoctisStatusPill(
                            isOn = isOn,
                            label = if (isOn) stringResource(R.string.state_on) else stringResource(R.string.state_off),
                            isWarning = isWarning
                        )
                        Surface(
                            shape = CircleShape,
                            color = tokens.glassSurface(elevated = false),
                            border = BorderStroke(0.85.dp, tokens.borderSubtle)
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = tokens.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Optical Centerpiece Power Dial
                OpticalPowerDial(
                    isOn = isOn,
                    isAvailable = torchState.isFlashAvailable,
                    isPatternRunning = torchState.isPatternRunning,
                    onClick = onToggleTorch,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Status & Mode Readout
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isWarning) tokens.warning else tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.label_mode)}: $modeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    if (torchState.lastError != null) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = tokens.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable { onDismissError() }
                        )
                    }
                }

                // Active timer pill
                AnimatedVisibility(
                    visible = torchState.hasActiveTimer,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showTimerDialog = true }
                            .testTag("active_timer_pill"),
                        shape = RoundedCornerShape(50),
                        color = tokens.accent.copy(alpha = 0.14f),
                        border = BorderStroke(0.85.dp, tokens.accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = tokens.accentGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.timer_remaining,
                                    TorchPatternEngine.formatRemainingTime(torchState.timerRemainingMillis)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tokens.surfaceElevated)
                                    .clickable { onCancelTimer() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.timer_cancel),
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Flash output control OR honest hardware capability notice
                NoctisGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlighted = isOn && torchState.supportsStrengthControl
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.label_intensity),
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textSecondary
                            )
                            if (torchState.supportsStrengthControl) {
                                val percent = ((torchState.currentStrengthLevel.toFloat() /
                                    torchState.maxStrengthLevel.toFloat()) * 100f).roundToInt()
                                Text(
                                    text = "${stringResource(R.string.label_intensity_level, torchState.currentStrengthLevel, torchState.maxStrengthLevel)} · $percent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textPrimary
                                )
                            }
                        }

                        if (torchState.supportsStrengthControl) {
                            Slider(
                                value = torchState.currentStrengthLevel.toFloat(),
                                onValueChange = { onStrengthChange(it.roundToInt()) },
                                valueRange = 1f..torchState.maxStrengthLevel.toFloat(),
                                steps = (torchState.maxStrengthLevel - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.accentGlow,
                                    activeTrackColor = tokens.accent,
                                    inactiveTrackColor = tokens.borderSubtle,
                                    activeTickColor = tokens.bgPrimary.copy(alpha = 0.5f),
                                    inactiveTickColor = tokens.borderBright
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("intensity_slider")
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (torchState.isFlashAvailable) Icons.Outlined.Tune else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (torchState.isFlashAvailable) tokens.textSecondary else tokens.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (torchState.isFlashAvailable) {
                                        stringResource(R.string.intensity_unsupported)
                                    } else {
                                        stringResource(R.string.status_no_flash)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Timer Bar
                NoctisGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        val quickMinutes = listOf(1, 5, 15)
                        quickMinutes.forEach { mins ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onStartTimer(mins) }
                                    .testTag("home_quick_timer_$mins"),
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.surfaceElevated.copy(alpha = 0.7f),
                                border = BorderStroke(0.7.dp, tokens.borderSubtle)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.timer_minute_short, mins),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textPrimary
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTimerDialog = true }
                                .testTag("home_timer_more"),
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.surfaceElevated.copy(alpha = 0.7f),
                            border = BorderStroke(0.7.dp, tokens.borderBright.copy(alpha = 0.6f))
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom quick navigation dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoctisQuickActionButton(
                        icon = Icons.Outlined.LightMode,
                        label = stringResource(R.string.nav_screen_light),
                        onClick = onOpenScreenLight,
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_screen_light"
                    )
                    NoctisQuickActionButton(
                        icon = Icons.Outlined.AutoAwesome,
                        label = stringResource(R.string.nav_modes),
                        onClick = onOpenModes,
                        active = torchState.isPatternRunning,
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_modes"
                    )
                    NoctisQuickActionButton(
                        icon = Icons.Outlined.Settings,
                        label = stringResource(R.string.nav_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_settings"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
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
private fun OpticalPowerDial(
    isOn: Boolean,
    isAvailable: Boolean,
    isPatternRunning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNoctisTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 480f),
        label = "dial_scale"
    )

    val engagement by animateFloatAsState(
        targetValue = if (isOn) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (tokens.animationsEnabled) 260 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "dial_engagement"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "dial_breath")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_value"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val effectiveBreath = if (tokens.animationsEnabled && isOn) breath else 0f
    val effectiveGlow = tokens.glowIntensity * engagement * (0.85f + 0.15f * effectiveBreath)
    val cdText = stringResource(if (isOn) R.string.cd_power_button_on else R.string.cd_power_button_off)

    Box(
        modifier = modifier
            .size(268.dp)
            .scale(pressScale)
            .semantics { contentDescription = cdText }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tokens.accentGlow),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("main_power_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Outer soft radial glow
            if (effectiveGlow > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.accentGlow.copy(alpha = 0.36f * effectiveGlow),
                            tokens.accent.copy(alpha = 0.12f * effectiveGlow),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR
                    ),
                    radius = maxR,
                    center = center
                )
            }

            // Outer machined precision tick ring
            val tickRadiusOuter = maxR * 0.89f
            val tickRadiusInner = maxR * 0.84f
            val tickCount = 36
            val angleOffset = if (tokens.animationsEnabled && isOn) rotation * 0.08f else 0f
            for (i in 0 until tickCount) {
                val angleDeg = i * (360f / tickCount) + angleOffset
                val rad = angleDeg * (PI / 180.0)
                val isCardinal = i % 9 == 0
                val inner = if (isCardinal) tickRadiusInner - 5.dp.toPx() else tickRadiusInner
                val p1 = Offset(
                    center.x + (cos(rad) * inner).toFloat(),
                    center.y + (sin(rad) * inner).toFloat()
                )
                val p2 = Offset(
                    center.x + (cos(rad) * tickRadiusOuter).toFloat(),
                    center.y + (sin(rad) * tickRadiusOuter).toFloat()
                )
                drawLine(
                    color = if (isOn) {
                        tokens.accentGlow.copy(alpha = if (isCardinal) 0.72f else 0.28f)
                    } else {
                        tokens.borderBright.copy(alpha = if (isCardinal) 0.55f else 0.22f)
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (isCardinal) 1.6.dp.toPx() else 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Secondary frosted bezel ring
            val bezelR = maxR * 0.76f
            drawCircle(
                color = tokens.glassSurface(elevated = false),
                radius = bezelR,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isOn) tokens.accentGlow.copy(alpha = 0.85f) else tokens.borderBright.copy(alpha = 0.72f),
                        tokens.borderSubtle.copy(alpha = 0.45f),
                        if (isOn) tokens.accent.copy(alpha = 0.65f) else tokens.borderBright.copy(alpha = 0.42f)
                    ),
                    start = Offset(center.x - bezelR, center.y - bezelR),
                    end = Offset(center.x + bezelR, center.y + bezelR)
                ),
                radius = bezelR,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Inner physical button cap
            val coreR = maxR * 0.64f
            drawCircle(
                brush = if (isOn) {
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.accentGlow,
                            tokens.accent,
                            tokens.accent.copy(alpha = 0.86f)
                        ),
                        center = Offset(center.x, center.y - coreR * 0.22f),
                        radius = coreR * 1.25f
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            tokens.surfaceElevated,
                            tokens.surface,
                            tokens.bgSecondary
                        ),
                        start = Offset(center.x - coreR, center.y - coreR),
                        end = Offset(center.x + coreR, center.y + coreR)
                    )
                },
                radius = coreR,
                center = center
            )

            // Inner silver rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isOn) Color.White.copy(alpha = 0.9f) else tokens.borderBright.copy(alpha = 0.75f),
                        Color.Transparent,
                        if (isOn) tokens.accent.copy(alpha = 0.5f) else tokens.borderSubtle.copy(alpha = 0.5f)
                    ),
                    start = Offset(center.x - coreR, center.y - coreR),
                    end = Offset(center.x + coreR, center.y + coreR)
                ),
                radius = coreR,
                center = center,
                style = Stroke(width = 1.1.dp.toPx())
            )

            // Iconic NOCTIS 4-point diamond light emblem slightly above center
            val emblemCenter = Offset(center.x, center.y - 14.dp.toPx())
            val outerStar = 24.dp.toPx()
            val innerStar = 7.dp.toPx()
            val starPath = Path().apply {
                moveTo(emblemCenter.x, emblemCenter.y - outerStar)
                lineTo(emblemCenter.x + innerStar, emblemCenter.y - innerStar)
                lineTo(emblemCenter.x + outerStar, emblemCenter.y)
                lineTo(emblemCenter.x + innerStar, emblemCenter.y + innerStar)
                lineTo(emblemCenter.x, emblemCenter.y + outerStar)
                lineTo(emblemCenter.x - innerStar, emblemCenter.y + innerStar)
                lineTo(emblemCenter.x - outerStar, emblemCenter.y)
                lineTo(emblemCenter.x - innerStar, emblemCenter.y - innerStar)
                close()
            }
            val emblemColor = when {
                isOn -> if (tokens.isDark) Color(0xFF08090B) else Color(0xFFFFFFFF)
                !isAvailable -> tokens.textSecondary.copy(alpha = 0.4f)
                else -> tokens.accent
            }
            drawPath(path = starPath, color = emblemColor)

            // Pattern pulse halo indicator ring when SOS/Beacon runs
            if (isPatternRunning) {
                drawCircle(
                    color = tokens.accentGlow.copy(alpha = 0.25f + 0.5f * effectiveBreath),
                    radius = maxR * (0.94f + 0.04f * effectiveBreath),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        // State text inside the lower half of the dial
        Text(
            text = stringResource(if (isOn) R.string.state_on else R.string.state_off),
            style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 3.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = when {
                isOn -> if (tokens.isDark) Color(0xFF08090B) else Color(0xFFFFFFFF)
                !isAvailable -> tokens.textSecondary.copy(alpha = 0.5f)
                else -> tokens.textPrimary
            },
            modifier = Modifier.padding(top = 62.dp)
        )
    }
}

@Composable
private fun torchErrorMessage(error: TorchError): String = when (error) {
    TorchError.NoFlash -> stringResource(R.string.status_no_flash)
    TorchError.CameraBusy -> stringResource(R.string.status_camera_busy)
    TorchError.Unavailable -> stringResource(R.string.status_unavailable)
    TorchError.ThermalGuard -> stringResource(R.string.status_overheat_guard)
    TorchError.Generic -> stringResource(R.string.status_error_generic)
}

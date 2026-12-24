package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.ui.theme.LocalNoctisTokens

/**
 * Frosted dark glass card with delicate metallic hairline border.
 */
@Composable
fun NoctisGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalNoctisTokens.current
    val shape = RoundedCornerShape(22.dp)
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                tokens.accentGlow.copy(alpha = 0.55f),
                tokens.borderBright.copy(alpha = 0.45f),
                tokens.accent.copy(alpha = 0.3f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                tokens.borderBright.copy(alpha = if (tokens.isDark) 0.42f else 0.5f),
                tokens.borderSubtle.copy(alpha = 0.55f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(tokens.glassSurface(elevated))
            .border(width = 0.85.dp, brush = borderBrush, shape = shape)
    ) {
        Column(content = content)
    }
}

@Composable
fun NoctisStatusPill(
    isOn: Boolean,
    label: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNoctisTokens.current
    val dotColor by animateColorAsState(
        targetValue = when {
            isWarning -> tokens.warning
            isOn -> tokens.accentGlow
            else -> tokens.textSecondary.copy(alpha = 0.6f)
        },
        animationSpec = tween(if (tokens.animationsEnabled) 220 else 0),
        label = "status_dot"
    )
    val borderColor = when {
        isWarning -> tokens.warning.copy(alpha = 0.45f)
        isOn -> tokens.accent.copy(alpha = 0.45f)
        else -> tokens.borderSubtle
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tokens.glassSurface(elevated = false),
        border = BorderStroke(0.8.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOn || isWarning) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NoctisQuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    testTag: String = ""
) {
    val tokens = LocalNoctisTokens.current
    val shape = RoundedCornerShape(20.dp)
    val bg = if (active) {
        tokens.accent.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
    } else {
        tokens.glassSurface(elevated = false)
    }
    val border = if (active) tokens.accent.copy(alpha = 0.55f) else tokens.borderSubtle

    Box(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(shape)
            .background(bg)
            .border(0.85.dp, border, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = tokens.accent),
                onClick = onClick
            )
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) tokens.accentGlow else tokens.accent,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (active) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NoctisSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNoctisTokens.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = tokens.textSecondary,
        modifier = modifier.padding(start = 6.dp, bottom = 10.dp, top = 8.dp)
    )
}

@Composable
fun TimerPickerDialog(
    defaultMinutes: Int,
    hasActiveTimer: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNoctisTokens.current
    val presets = listOf(1, 5, 10, 15, 30, 60)
    var showCustom by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf(defaultMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceElevated,
        shape = RoundedCornerShape(28.dp),
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.timer_picker_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { mins ->
                                val isDefault = mins == defaultMinutes
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectMinutes(mins)
                                            onDismiss()
                                        }
                                        .testTag("timer_preset_${mins}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDefault) tokens.accent.copy(alpha = 0.16f) else tokens.surface,
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (isDefault) tokens.accent.copy(alpha = 0.55f) else tokens.borderSubtle
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                        Text(
                                            text = stringResource(R.string.timer_minute_short, mins),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isDefault) tokens.textPrimary else tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!showCustom) {
                    OutlinedButton(
                        onClick = { showCustom = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("timer_custom_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.85.dp, tokens.borderBright)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_custom),
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { value ->
                                if (value.length <= 3 && value.all { it.isDigit() }) {
                                    customInput = value
                                }
                            },
                            label = { Text(stringResource(R.string.timer_custom_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.accent,
                                unfocusedBorderColor = tokens.borderSubtle,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary,
                                focusedLabelColor = tokens.accent,
                                unfocusedLabelColor = tokens.textSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("timer_custom_input")
                        )
                        Button(
                            onClick = {
                                val parsed = customInput.toIntOrNull()?.coerceIn(1, 180)
                                if (parsed != null) {
                                    onSelectMinutes(parsed)
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("timer_custom_start"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accent,
                                contentColor = tokens.bgPrimary
                            )
                        ) {
                            Text(stringResource(R.string.timer_start))
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (hasActiveTimer) {
                TextButton(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.timer_cancel),
                        color = tokens.warning
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.cd_close),
                    color = tokens.textSecondary
                )
            }
        }
    )
}

@Composable
fun StrobeWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNoctisTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceElevated,
        shape = RoundedCornerShape(28.dp),
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.strobe_warning_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Text(
                text = stringResource(R.string.strobe_warning_body),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.strobe_warning_cancel),
                    color = tokens.textSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("strobe_warning_confirm"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.bgPrimary
                )
            ) {
                Text(stringResource(R.string.strobe_warning_confirm))
            }
        }
    )
}

@Composable
fun InfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    val tokens = LocalNoctisTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceElevated,
        shape = RoundedCornerShape(28.dp),
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textSecondary,
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.bgPrimary
                )
            ) {
                Text(stringResource(R.string.action_ok))
            }
        }
    )
}

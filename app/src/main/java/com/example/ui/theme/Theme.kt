package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.AccentTone
import com.example.domain.NoctisSettings

@Immutable
data class NoctisDesignTokens(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val borderBright: Color,
    val accent: Color,
    val accentGlow: Color,
    val warning: Color,
    val glowIntensity: Float,
    val surfaceOpacity: Float,
    val animationsEnabled: Boolean
) {
    fun glassSurface(elevated: Boolean = false): Color {
        val base = if (elevated) surfaceElevated else surface
        return base.copy(alpha = surfaceOpacity.coerceIn(0.45f, 1f))
    }
}

val LocalNoctisTokens = staticCompositionLocalOf {
    NoctisDesignTokens(
        isDark = true,
        bgPrimary = NoctisBgPrimary,
        bgSecondary = NoctisBgSecondary,
        surface = NoctisSurface,
        surfaceElevated = NoctisSurfaceElevated,
        textPrimary = NoctisTextPrimary,
        textSecondary = NoctisTextSecondary,
        borderSubtle = NoctisBorderSubtle,
        borderBright = NoctisBorderBright,
        accent = AccentSilver,
        accentGlow = AccentSilverGlow,
        warning = NoctisAmberWarning,
        glowIntensity = 0.72f,
        surfaceOpacity = 0.86f,
        animationsEnabled = true
    )
}

private val NoctisShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun NoctisTheme(
    settings: NoctisSettings = NoctisSettings(),
    content: @Composable () -> Unit
) {
    val isDark = settings.darkThemeEnabled

    val (accent, accentGlow) = when (settings.accentTone) {
        AccentTone.SILVER -> if (isDark) AccentSilver to AccentSilverGlow else Color(0xFF1F242D) to Color(0xFF3E4552)
        AccentTone.TITANIUM -> if (isDark) AccentTitanium to AccentTitaniumGlow else Color(0xFF2B313C) to Color(0xFF4F5868)
        AccentTone.WARM_PLATINUM -> if (isDark) AccentWarmPlatinum to AccentWarmPlatinumGlow else Color(0xFF3D342C) to Color(0xFF6A5C4D)
    }

    val tokens = if (isDark) {
        NoctisDesignTokens(
            isDark = true,
            bgPrimary = NoctisBgPrimary,
            bgSecondary = NoctisBgSecondary,
            surface = NoctisSurface,
            surfaceElevated = NoctisSurfaceElevated,
            textPrimary = NoctisTextPrimary,
            textSecondary = NoctisTextSecondary,
            borderSubtle = NoctisBorderSubtle,
            borderBright = NoctisBorderBright,
            accent = accent,
            accentGlow = accentGlow,
            warning = NoctisAmberWarning,
            glowIntensity = settings.glowIntensity,
            surfaceOpacity = settings.surfaceOpacity,
            animationsEnabled = settings.animationsEnabled
        )
    } else {
        NoctisDesignTokens(
            isDark = false,
            bgPrimary = LightBgPrimary,
            bgSecondary = LightBgSecondary,
            surface = LightSurface,
            surfaceElevated = LightSurfaceElevated,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            borderSubtle = LightBorderSubtle,
            borderBright = LightBorderBright,
            accent = accent,
            accentGlow = accentGlow,
            warning = Color(0xFFA66E1B),
            glowIntensity = settings.glowIntensity,
            surfaceOpacity = settings.surfaceOpacity,
            animationsEnabled = settings.animationsEnabled
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = NoctisBgPrimary,
            primaryContainer = NoctisSurfaceElevated,
            onPrimaryContainer = NoctisTextPrimary,
            secondary = NoctisTextSecondary,
            onSecondary = NoctisBgPrimary,
            secondaryContainer = NoctisSurface,
            onSecondaryContainer = NoctisTextPrimary,
            background = NoctisBgPrimary,
            onBackground = NoctisTextPrimary,
            surface = NoctisSurface,
            onSurface = NoctisTextPrimary,
            surfaceVariant = NoctisBgSecondary,
            onSurfaceVariant = NoctisTextSecondary,
            outline = NoctisBorderSubtle,
            outlineVariant = NoctisBorderBright,
            error = NoctisAmberWarning,
            onError = NoctisBgPrimary
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = LightSurfaceElevated,
            primaryContainer = LightBgSecondary,
            onPrimaryContainer = LightTextPrimary,
            secondary = LightTextSecondary,
            onSecondary = LightSurfaceElevated,
            secondaryContainer = LightSurface,
            onSecondaryContainer = LightTextPrimary,
            background = LightBgPrimary,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightBgSecondary,
            onSurfaceVariant = LightTextSecondary,
            outline = LightBorderSubtle,
            outlineVariant = LightBorderBright,
            error = tokens.warning,
            onError = LightSurfaceElevated
        )
    }

    val typography = buildNoctisTypography(settings.uiScale.factor)

    CompositionLocalProvider(LocalNoctisTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NoctisShapes,
            content = content
        )
    }
}

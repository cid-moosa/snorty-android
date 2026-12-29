package com.example.snorty.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.snorty.model.CornerStyle
import com.example.snorty.model.GlassIntensity
import com.example.snorty.model.SnortyPreferences
import com.example.snorty.model.SnortyThemeMode
import com.example.snorty.model.UiDensity
import dev.chrisbanes.haze.HazeState

@Immutable
data class SnortyThemeState(
    val isDark: Boolean,
    val preferences: SnortyPreferences,
    val accent: AccentTokens,
    val hazeState: HazeState,
    val cardRadius: Dp,
    val controlRadius: Dp,
    val rowVerticalPadding: Dp,
    val glassBlurRadius: Dp,
    val glassFillColor: Color,
    val glassStrongFillColor: Color,
    val glassSubtleFillColor: Color,
    val glassBorderColor: Color,
    val glassSpecularColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dividerColor: Color
)

val LocalSnortyThemeState = compositionLocalOf<SnortyThemeState> {
    error("SnortyThemeState not provided")
}

@Composable
fun SnortyTheme(
    preferences: SnortyPreferences,
    content: @Composable () -> Unit
) {
    val isDark = when (preferences.themeMode) {
        SnortyThemeMode.SYSTEM -> isSystemInDarkTheme()
        SnortyThemeMode.LIGHT -> false
        SnortyThemeMode.DARK -> true
    }

    val palette = getAccentPalette(preferences.accentColor)
    val accent = if (isDark) palette.dark else palette.light
    val hazeState = remember { HazeState() }

    val (cardRadius, controlRadius) = when (preferences.cornerStyle) {
        CornerStyle.SHARP -> 10.dp to 6.dp
        CornerStyle.SOFT -> 18.dp to 12.dp
        CornerStyle.LIQUID -> 26.dp to 16.dp
    }

    val rowPadding = when (preferences.density) {
        UiDensity.COMFORTABLE -> 12.dp
        UiDensity.COMPACT -> 8.dp
    }

    val (blurRadius, fillAlpha, strongAlpha, subtleAlpha) = when (preferences.glassIntensity) {
        GlassIntensity.CRYSTAL -> GlassMetrics(
            blur = 14.dp,
            fillAlpha = if (isDark) 0.36f else 0.42f,
            strongAlpha = if (isDark) 0.54f else 0.60f,
            subtleAlpha = if (isDark) 0.03f else 0.28f
        )
        GlassIntensity.BALANCED -> GlassMetrics(
            blur = 26.dp,
            fillAlpha = if (isDark) 0.56f else 0.64f,
            strongAlpha = if (isDark) 0.76f else 0.80f,
            subtleAlpha = if (isDark) 0.045f else 0.44f
        )
        GlassIntensity.FROSTED -> GlassMetrics(
            blur = 40.dp,
            fillAlpha = if (isDark) 0.80f else 0.84f,
            strongAlpha = if (isDark) 0.92f else 0.93f,
            subtleAlpha = if (isDark) 0.08f else 0.66f
        )
    }

    val baseGlassColor = if (isDark) Color(0xFF0F1724) else Color(0xFFFFFFFF)
    val strongBaseColor = if (isDark) Color(0xFF111928) else Color(0xFFFFFFFF)
    val subtleBaseColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFFFFFFFF)

    val themeState = SnortyThemeState(
        isDark = isDark,
        preferences = preferences,
        accent = accent,
        hazeState = hazeState,
        cardRadius = cardRadius,
        controlRadius = controlRadius,
        rowVerticalPadding = rowPadding,
        glassBlurRadius = blurRadius,
        glassFillColor = baseGlassColor.copy(alpha = fillAlpha),
        glassStrongFillColor = strongBaseColor.copy(alpha = strongAlpha),
        glassSubtleFillColor = subtleBaseColor.copy(alpha = subtleAlpha),
        glassBorderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.08f),
        glassSpecularColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.92f),
        textPrimary = if (isDark) TextPrimaryDark else TextPrimaryLight,
        textSecondary = if (isDark) TextSecondaryDark else TextSecondaryLight,
        dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f)
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent.solid,
            onPrimary = accent.onSolid,
            secondary = accent.text,
            onSecondary = accent.onSolid,
            background = CanvasDark,
            onBackground = TextPrimaryDark,
            surface = Color(0xFF0F1724),
            onSurface = TextPrimaryDark,
            surfaceVariant = Color(0xFF141E30),
            onSurfaceVariant = TextSecondaryDark,
            error = SemanticRose
        )
    } else {
        lightColorScheme(
            primary = accent.solid,
            onPrimary = accent.onSolid,
            secondary = accent.text,
            onSecondary = accent.onSolid,
            background = CanvasLight,
            onBackground = TextPrimaryLight,
            surface = Color.White,
            onSurface = TextPrimaryLight,
            surfaceVariant = Color(0xFFE4EBF3),
            onSurfaceVariant = TextSecondaryLight,
            error = SemanticRose
        )
    }

    CompositionLocalProvider(LocalSnortyThemeState provides themeState) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

private data class GlassMetrics(
    val blur: Dp,
    val fillAlpha: Float,
    val strongAlpha: Float,
    val subtleAlpha: Float
)

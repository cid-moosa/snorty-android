package com.example.snorty.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.snorty.model.AccentColor

val CanvasLight = Color(0xFFEEF2F7)
val CanvasDark = Color(0xFF070B12)

val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)
val TextMutedLight = Color(0xFF64748B)

val TextPrimaryDark = Color(0xFFF1F5F9)
val TextSecondaryDark = Color(0xFF94A3B8)
val TextMutedDark = Color(0xFF64748B)

val SemanticEmeraldLight = Color(0xFF059669)
val SemanticEmeraldDark = Color(0xFF34D399)
val SemanticSky = Color(0xFF0EA5E9)
val SemanticViolet = Color(0xFF8B5CF6)
val SemanticAmber = Color(0xFFFBBF24)
val SemanticRose = Color(0xFFE11D48)

data class AccentTokens(
    val solid: Color,
    val solidHover: Color,
    val onSolid: Color,
    val text: Color,
    val soft: Color,
    val border: Color,
    val glow: Color,
    val ambient: Color
)

data class AccentPalette(
    val id: AccentColor,
    val label: String,
    val swatch: Color,
    val dark: AccentTokens,
    val light: AccentTokens
)

val SnortyAccentPalettes: List<AccentPalette> = listOf(
    AccentPalette(
        id = AccentColor.NEON_GREEN,
        label = "Emerald Signal",
        swatch = Color(0xFF10B981),
        dark = AccentTokens(
            solid = Color(0xFF10B981),
            solidHover = Color(0xFF34D399),
            onSolid = Color(0xFF031A12),
            text = Color(0xFF34D399),
            soft = Color(0xFF10B981).copy(alpha = 0.14f),
            border = Color(0xFF34D399).copy(alpha = 0.36f),
            glow = Color(0xFF10B981).copy(alpha = 0.35f),
            ambient = Color(0xFF10B981)
        ),
        light = AccentTokens(
            solid = Color(0xFF059669),
            solidHover = Color(0xFF047857),
            onSolid = Color(0xFFFFFFFF),
            text = Color(0xFF047857),
            soft = Color(0xFF059669).copy(alpha = 0.10f),
            border = Color(0xFF059669).copy(alpha = 0.30f),
            glow = Color(0xFF059669).copy(alpha = 0.22f),
            ambient = Color(0xFF059669)
        )
    ),
    AccentPalette(
        id = AccentColor.NEON_CYAN,
        label = "Arctic Cyan",
        swatch = Color(0xFF06B6D4),
        dark = AccentTokens(
            solid = Color(0xFF22D3EE),
            solidHover = Color(0xFF67E8F9),
            onSolid = Color(0xFF041C24),
            text = Color(0xFF67E8F9),
            soft = Color(0xFF22D3EE).copy(alpha = 0.14f),
            border = Color(0xFF67E8F9).copy(alpha = 0.36f),
            glow = Color(0xFF22D3EE).copy(alpha = 0.34f),
            ambient = Color(0xFF06B6D4)
        ),
        light = AccentTokens(
            solid = Color(0xFF0891B2),
            solidHover = Color(0xFF0E7490),
            onSolid = Color(0xFFFFFFFF),
            text = Color(0xFF0E7490),
            soft = Color(0xFF0891B2).copy(alpha = 0.10f),
            border = Color(0xFF0891B2).copy(alpha = 0.30f),
            glow = Color(0xFF0891B2).copy(alpha = 0.22f),
            ambient = Color(0xFF0891B2)
        )
    ),
    AccentPalette(
        id = AccentColor.DEFAULT_GREY,
        label = "Titanium Mist",
        swatch = Color(0xFF94A3B8),
        dark = AccentTokens(
            solid = Color(0xFFE2E8F0),
            solidHover = Color(0xFFF8FAFC),
            onSolid = Color(0xFF0F172A),
            text = Color(0xFFE2E8F0),
            soft = Color(0xFFE2E8F0).copy(alpha = 0.12f),
            border = Color(0xFFE2E8F0).copy(alpha = 0.28f),
            glow = Color(0xFFE2E8F0).copy(alpha = 0.22f),
            ambient = Color(0xFF94A3B8)
        ),
        light = AccentTokens(
            solid = Color(0xFF1E293B),
            solidHover = Color(0xFF0F172A),
            onSolid = Color(0xFFFFFFFF),
            text = Color(0xFF1E293B),
            soft = Color(0xFF1E293B).copy(alpha = 0.08f),
            border = Color(0xFF1E293B).copy(alpha = 0.22f),
            glow = Color(0xFF1E293B).copy(alpha = 0.18f),
            ambient = Color(0xFF64748B)
        )
    ),
    AccentPalette(
        id = AccentColor.NEON_PINK,
        label = "Magenta Pulse",
        swatch = Color(0xFFEC4899),
        dark = AccentTokens(
            solid = Color(0xFFF472B6),
            solidHover = Color(0xFFF9A8D4),
            onSolid = Color(0xFF2B081B),
            text = Color(0xFFF9A8D4),
            soft = Color(0xFFF472B6).copy(alpha = 0.14f),
            border = Color(0xFFF9A8D4).copy(alpha = 0.35f),
            glow = Color(0xFFEC4899).copy(alpha = 0.34f),
            ambient = Color(0xFFEC4899)
        ),
        light = AccentTokens(
            solid = Color(0xFFBE185D),
            solidHover = Color(0xFF9D174D),
            onSolid = Color(0xFFFFFFFF),
            text = Color(0xFFBE185D),
            soft = Color(0xFFBE185D).copy(alpha = 0.09f),
            border = Color(0xFFBE185D).copy(alpha = 0.28f),
            glow = Color(0xFFBE185D).copy(alpha = 0.20f),
            ambient = Color(0xFFDB2777)
        )
    ),
    AccentPalette(
        id = AccentColor.SUNSET_ORANGE,
        label = "Solar Amber",
        swatch = Color(0xFFF97316),
        dark = AccentTokens(
            solid = Color(0xFFFB923C),
            solidHover = Color(0xFFFDBA74),
            onSolid = Color(0xFF281103),
            text = Color(0xFFFDBA74),
            soft = Color(0xFFFB923C).copy(alpha = 0.14f),
            border = Color(0xFFFDBA74).copy(alpha = 0.35f),
            glow = Color(0xFFF97316).copy(alpha = 0.34f),
            ambient = Color(0xFFF97316)
        ),
        light = AccentTokens(
            solid = Color(0xFFC2410C),
            solidHover = Color(0xFF9A3412),
            onSolid = Color(0xFFFFFFFF),
            text = Color(0xFFC2410C),
            soft = Color(0xFFC2410C).copy(alpha = 0.10f),
            border = Color(0xFFC2410C).copy(alpha = 0.28f),
            glow = Color(0xFFC2410C).copy(alpha = 0.20f),
            ambient = Color(0xFFEA580C)
        )
    )
)

fun getAccentPalette(accent: AccentColor): AccentPalette =
    SnortyAccentPalettes.find { it.id == accent } ?: SnortyAccentPalettes.first()

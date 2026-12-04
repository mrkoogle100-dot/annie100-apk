package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.PlayerThemeId

data class PlayerThemeSpec(
    val id: PlayerThemeId,
    val title: String,
    val subtitle: String,
    val gradientColors: List<Color>,
    val accentColor: Color,
    val accentSecondary: Color,
    val isGlass: Boolean = false,
    val isSpectrum: Boolean = false
)

object PlayerThemes {
    val all: List<PlayerThemeSpec> = listOf(
        PlayerThemeSpec(
            id = PlayerThemeId.DYNAMIC_ARTWORK,
            title = "Dynamic Artwork",
            subtitle = "Adapts to current album art colors",
            gradientColors = listOf(Color(0xFF28121E), Color(0xFF140C1C), Color(0xFF090A10)),
            accentColor = CoralPink,
            accentSecondary = CoralOrange
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.BLURRED_ARTWORK,
            title = "Blurred Album Art",
            subtitle = "Soft frosted album artwork backdrop",
            gradientColors = listOf(Color(0xFF1A1428), Color(0xFF0E101D), Color(0xFF07080D)),
            accentColor = CoralPink,
            accentSecondary = ElectricViolet
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.NEON_BLUE,
            title = "Neon Blue",
            subtitle = "Electric cyan & deep cyber navy",
            gradientColors = listOf(Color(0xFF072347), Color(0xFF07132B), Color(0xFF050814)),
            accentColor = Color(0xFF00D2FF),
            accentSecondary = Color(0xFF3A7BD5)
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.PURPLE_GLOW,
            title = "Purple Glow",
            subtitle = "Deep violet radiance & coral pulse",
            gradientColors = listOf(Color(0xFF2F1254), Color(0xFF1B0D36), Color(0xFF0B0718)),
            accentColor = Color(0xFFA855F7),
            accentSecondary = CoralPink
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.PINK_GRADIENT,
            title = "Pink Gradient",
            subtitle = "Magenta bloom & warm rose",
            gradientColors = listOf(Color(0xFF56133B), Color(0xFF2A0C26), Color(0xFF0E0711)),
            accentColor = Color(0xFFFF4D8D),
            accentSecondary = Color(0xFFFF856D)
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.DARK_AMOLED,
            title = "Dark AMOLED",
            subtitle = "True pitch black battery saver",
            gradientColors = listOf(Color(0xFF000000), Color(0xFF030306), Color(0xFF000000)),
            accentColor = CoralPink,
            accentSecondary = CoralOrange
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.OCEAN_BLUE,
            title = "Ocean Blue",
            subtitle = "Deep sea teal & abyssal blue",
            gradientColors = listOf(Color(0xFF093A44), Color(0xFF071F2E), Color(0xFF050D16)),
            accentColor = Color(0xFF14E0D2),
            accentSecondary = Color(0xFF2B8AFF)
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.SUNSET_ORANGE,
            title = "Sunset Orange",
            subtitle = "Amber dusk & crimson ember",
            gradientColors = listOf(Color(0xFF5A2111), Color(0xFF2D1014), Color(0xFF0F070A)),
            accentColor = Color(0xFFFF7A33),
            accentSecondary = Color(0xFFFF3D68)
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.COLORFUL_SPECTRUM,
            title = "Colorful Spectrum",
            subtitle = "Prismatic aurora concert glow",
            gradientColors = listOf(Color(0xFF2B1055), Color(0xFF1D2B64), Color(0xFF0E0B1A)),
            accentColor = Color(0xFF2EE59D),
            accentSecondary = Color(0xFFFF5E6C),
            isSpectrum = true
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.MINIMAL_BLACK,
            title = "Minimal Black",
            subtitle = "Monochrome studio charcoal",
            gradientColors = listOf(Color(0xFF1A1B20), Color(0xFF101116), Color(0xFF0A0A0E)),
            accentColor = Color(0xFFE6E8F0),
            accentSecondary = Color(0xFF9EA4BA)
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.MODERN_GLASS,
            title = "Modern Glass",
            subtitle = "Translucent slate frost aesthetic",
            gradientColors = listOf(Color(0xFF25324D), Color(0xFF161D2E), Color(0xFF0C101B)),
            accentColor = Color(0xFF6AE2FF),
            accentSecondary = Color(0xFFA78BFA),
            isGlass = true
        ),
        PlayerThemeSpec(
            id = PlayerThemeId.RGB_MUSIC_VISUALIZER,
            title = "RGB Music Visualizer",
            subtitle = "Neon spectrum club atmosphere",
            gradientColors = listOf(Color(0xFF1C0F36), Color(0xFF0F1E3A), Color(0xFF070A12)),
            accentColor = Color(0xFFFF4D8D),
            accentSecondary = Color(0xFF00E5FF),
            isSpectrum = true
        )
    )

    fun byId(id: PlayerThemeId): PlayerThemeSpec =
        all.firstOrNull { it.id == id } ?: all.first()
}

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = CoralPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1930),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = ElectricViolet,
    onSecondary = Color.White,
    secondaryContainer = DeepIndigo,
    onSecondaryContainer = Color(0xFFE3D7FF),
    tertiary = CoralOrange,
    onTertiary = Color.White,
    background = ObsidianBlack,
    onBackground = Color(0xFFF4F5FA),
    surface = MidnightNavy,
    onSurface = Color(0xFFF4F5FA),
    surfaceVariant = DeepCardSurface,
    onSurfaceVariant = Color(0xFFA6ACCD),
    surfaceContainerHigh = ElevatedCardSurface,
    outline = SoftBorderDark,
    error = Color(0xFFFF5252),
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CoralPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE2E6),
    onPrimaryContainer = Color(0xFF4C0818),
    secondary = ElectricViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBE4FF),
    onSecondaryContainer = Color(0xFF22005D),
    tertiary = CoralOrange,
    onTertiary = Color.White,
    background = CloudWhite,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    surfaceContainerHigh = Color(0xFFE4E7F2),
    outline = SoftBorderLight,
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun HdMusicPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

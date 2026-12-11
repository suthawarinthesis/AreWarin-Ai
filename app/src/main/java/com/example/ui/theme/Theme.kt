package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DreamyLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = MintMist,
    onPrimaryContainer = ForestGreen,
    secondary = DreamLavender,
    onSecondary = Color.White,
    secondaryContainer = DreamLavenderMist,
    onSecondaryContainer = DreamLavenderDeep,
    tertiary = ChampagneGold,
    onTertiary = Color.White,
    tertiaryContainer = ChampagneGoldMist,
    onTertiaryContainer = ChampagneGoldDark,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = IvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SoftOutline,
    outlineVariant = SoftOutlineSubtle,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorContainer,
    onErrorContainer = SemanticError
)

private val DreamyDarkColorScheme = darkColorScheme(
    primary = NightEmerald,
    onPrimary = NightCanvas,
    primaryContainer = Color(0xFF1D4438),
    onPrimaryContainer = MintMist,
    secondary = NightLavender,
    onSecondary = NightCanvas,
    secondaryContainer = Color(0xFF332B54),
    onSecondaryContainer = DreamLavenderMist,
    tertiary = NightGold,
    onTertiary = NightCanvas,
    tertiaryContainer = Color(0xFF473A1D),
    onTertiaryContainer = ChampagneGoldMist,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkSecondary,
    outline = NightOutline,
    outlineVariant = Color(0xFF283430),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val AreWarinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AreWarinTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DreamyDarkColorScheme else DreamyLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AreWarinShapes,
        content = content
    )
}

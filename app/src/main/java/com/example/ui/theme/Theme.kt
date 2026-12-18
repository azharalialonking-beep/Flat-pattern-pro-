package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorPaletteHighest = androidx.compose.ui.graphics.Color(0xFF1B3052)

private val IndustrialDarkColorScheme = darkColorScheme(
    primary = BlueprintCyan,
    onPrimary = VoidNavy,
    primaryContainer = DeepSteelBlue,
    onPrimaryContainer = IceWhite,
    secondary = SteelBlue,
    onSecondary = VoidNavy,
    secondaryContainer = ElevatedGlassNavy,
    onSecondaryContainer = IceWhite,
    tertiary = PrecisionAmber,
    onTertiary = VoidNavy,
    background = VoidNavy,
    onBackground = IceWhite,
    surface = DeepNavy,
    onSurface = IceWhite,
    surfaceVariant = SlateNavy,
    onSurfaceVariant = SilverText,
    outline = CardBorderNavy,
    outlineVariant = GlassHighlight,
    error = AlertRose,
    onError = IceWhite,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = SlateNavy,
    surfaceContainerHigh = ElevatedGlassNavy,
    surfaceContainerHighest = ColorPaletteHighest
)

val IndustrialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FlatPatternProTheme(
    isUrdu: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IndustrialDarkColorScheme,
        typography = buildAppTypography(isUrdu),
        shapes = IndustrialShapes,
        content = content
    )
}

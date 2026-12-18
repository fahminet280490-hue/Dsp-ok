package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val DspDarkColorScheme =
  darkColorScheme(
    primary = LimeGlow,
    onPrimary = PanelDark,
    primaryContainer = LimeDim,
    onPrimaryContainer = TextPrimary,
    secondary = CyanAccent,
    onSecondary = PanelDark,
    secondaryContainer = TabActiveTop,
    onSecondaryContainer = CyanAccent,
    tertiary = LcdBacklightTop,
    onTertiary = LcdInk,
    background = ChassisBottom,
    onBackground = TextPrimary,
    surface = ChassisMid,
    onSurface = TextPrimary,
    surfaceVariant = TabInactiveBottom,
    onSurfaceVariant = TextSecondary,
    outline = BevelBorderLight,
    outlineVariant = GridLineMajor,
    error = ClipRed,
    onError = TextPrimary,
  )

val DspShapes =
  Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
  )

@Composable
fun DspStationTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = DspDarkColorScheme,
    typography = DspTypography,
    shapes = DspShapes,
    content = content,
  )
}

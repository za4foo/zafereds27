package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Z9fohStudioColorScheme =
  darkColorScheme(
    primary = ElectricCrimson,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonGlowContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AmberGold,
    onSecondary = MidnightBg,
    secondaryContainer = MidnightCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanSport,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = TextSecondary,
    outline = GlassStroke,
    error = ElectricCrimson,
    onError = TextPrimary,
  )

private val Z9fohShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun Z9fohTvTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = Z9fohStudioColorScheme,
    typography = Z9fohTypography,
    shapes = Z9fohShapes,
    content = content,
  )
}

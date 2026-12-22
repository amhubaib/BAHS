package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BahsLightColorScheme = lightColorScheme(
  primary = SoftGreenPrimary,
  onPrimary = CleanWhite,
  primaryContainer = SoftGreenSurface,
  onPrimaryContainer = SoftGreenDark,
  secondary = SoftBluePrimary,
  onSecondary = CleanWhite,
  secondaryContainer = SoftBlueSurface,
  onSecondaryContainer = SoftBlueDark,
  tertiary = SoftYellowPrimary,
  onTertiary = CleanWhite,
  tertiaryContainer = SoftYellowSurface,
  onTertiaryContainer = SoftYellowDark,
  background = IvorySurface,
  onBackground = InkPrimary,
  surface = CleanWhite,
  onSurface = InkPrimary,
  surfaceVariant = SurfaceMuted,
  onSurfaceVariant = InkSecondary,
  outline = OutlineSubtle,
  outlineVariant = SoftGreenSurface,
  error = SoftRedPrimary,
  onError = CleanWhite,
  errorContainer = SoftRedSurface,
  onErrorContainer = SoftRedDark,
)

private val BahsDarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = SoftGreenDark,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnSurface,
  secondary = DarkSecondary,
  onSecondary = SoftBlueDark,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSurface,
  tertiary = DarkTertiary,
  onTertiary = SoftYellowDark,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = SoftYellowSurface,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurface.copy(alpha = 0.78f),
  outline = DarkOutline,
  outlineVariant = DarkSurfaceVariant,
  error = DarkError,
  onError = SoftRedDark,
  errorContainer = DarkErrorContainer,
  onErrorContainer = SoftRedSurface,
)

val BahsShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BahsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) BahsDarkColorScheme else BahsLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = BahsTypography,
    shapes = BahsShapes,
    content = content,
  )
}

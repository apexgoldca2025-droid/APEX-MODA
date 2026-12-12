package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
  primary = GoldPrimary,
  onPrimary = ObsidianBackground,
  primaryContainer = GoldContainer,
  onPrimaryContainer = GoldLight,
  secondary = GoldLight,
  onSecondary = ObsidianBackground,
  secondaryContainer = ObsidianElevated,
  onSecondaryContainer = IvoryText,
  tertiary = GoldMuted,
  onTertiary = IvoryText,
  background = ObsidianBackground,
  onBackground = IvoryText,
  surface = ObsidianSurface,
  onSurface = IvoryText,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = SandstoneMuted,
  surfaceContainerHigh = ObsidianElevated,
  outline = WarmBorder,
  outlineVariant = Color(0xFF28241E),
  error = CoralSoldOut,
  onError = ObsidianBackground,
  errorContainer = CoralContainer,
  onErrorContainer = CoralSoldOut,
)

private val ApexShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexModaTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = ApexDarkColorScheme,
    typography = ApexTypography,
    shapes = ApexShapes,
    content = content,
  )
}

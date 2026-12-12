package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ApexMarbleLightColorScheme = lightColorScheme(
  primary = BluePrimary,
  onPrimary = Color.White,
  primaryContainer = BlueContainer,
  onPrimaryContainer = BlueDark,
  secondary = OnyxBlack,
  onSecondary = Color.White,
  secondaryContainer = MarbleSurfaceVariant,
  onSecondaryContainer = OnyxBlack,
  tertiary = BlueLight,
  onTertiary = Color.White,
  background = MarbleBackground,
  onBackground = OnyxBlack,
  surface = MarbleSurface,
  onSurface = OnyxBlack,
  surfaceVariant = MarbleSurfaceVariant,
  onSurfaceVariant = SlateMuted,
  surfaceContainerHigh = MarbleElevated,
  outline = MarbleBorder,
  outlineVariant = MarbleBorderSoft,
  error = CoralSoldOut,
  onError = Color.White,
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
    colorScheme = ApexMarbleLightColorScheme,
    typography = ApexTypography,
    shapes = ApexShapes,
    content = content,
  )
}

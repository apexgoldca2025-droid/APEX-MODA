package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Carlito (open-source metric equivalent of Calibri) & Arimo (open-source metric equivalent of Arial)
val CalibriFontFamily = FontFamily(
  Font(R.font.carlito, FontWeight.Normal),
  Font(R.font.carlito, FontWeight.Medium),
  Font(R.font.carlito, FontWeight.SemiBold),
  Font(R.font.carlito, FontWeight.Bold),
)

val ArialFontFamily = FontFamily(
  Font(R.font.arimo, FontWeight.Normal),
  Font(R.font.arimo, FontWeight.Medium),
  Font(R.font.arimo, FontWeight.SemiBold),
  Font(R.font.arimo, FontWeight.Bold),
)

val ApexTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = CalibriFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 34.sp,
    lineHeight = 40.sp,
    letterSpacing = (-0.3).sp,
  ),
  headlineLarge = TextStyle(
    fontFamily = CalibriFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.2).sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = CalibriFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 21.sp,
    lineHeight = 26.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = CalibriFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 19.sp,
    lineHeight = 24.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = CalibriFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 21.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 19.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 21.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.15.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = ArialFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.2.sp,
  ),
)

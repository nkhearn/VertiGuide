package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VertiGuideDarkColorScheme = darkColorScheme(
  primary = TealPrimary,
  onPrimary = ObsidianBg,
  primaryContainer = TealDeep,
  onPrimaryContainer = TealPrimary,
  secondary = AmberSecondary,
  onSecondary = ObsidianBg,
  secondaryContainer = AmberDeep,
  onSecondaryContainer = AmberSecondary,
  tertiary = CoolMistText,
  background = ObsidianBg,
  onBackground = AlabasterText,
  surface = SlateSurface,
  onSurface = AlabasterText,
  surfaceVariant = SlateSurfaceElevated,
  onSurfaceVariant = CoolMistText,
  outline = SlateBorder,
  error = CoralAlert,
  onError = ObsidianBg,
  errorContainer = CoralDeep,
  onErrorContainer = CoralAlert,
)

private val VertiGuideShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun VertiGuideTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = VertiGuideDarkColorScheme,
    typography = VertiGuideTypography,
    shapes = VertiGuideShapes,
    content = content,
  )
}

package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CalculatorColors(
  val displayCard: Color,
  val displayBorder: Color,
  val digitKey: Color,
  val digitKeyContent: Color,
  val digitKeyBorder: Color,
  val utilityKey: Color,
  val utilityKeyContent: Color,
  val operatorKey: Color,
  val operatorKeyContent: Color,
  val scientificKey: Color,
  val scientificKeyContent: Color,
  val equalsKey: Color,
  val equalsKeyContent: Color,
  val accentGlow: Color,
)

private val LightCalculatorColors = CalculatorColors(
  displayCard = LightSurface,
  displayBorder = LightOutline,
  digitKey = LightSurface,
  digitKeyContent = LightTextPrimary,
  digitKeyBorder = LightOutline,
  utilityKey = LightUtilityContainer,
  utilityKeyContent = LightOnUtilityContainer,
  operatorKey = LightOperatorContainer,
  operatorKeyContent = LightOnOperatorContainer,
  scientificKey = LightScientificContainer,
  scientificKeyContent = LightOnScientificContainer,
  equalsKey = LightPrimary,
  equalsKeyContent = LightOnPrimary,
  accentGlow = Color(0x18E84D2B),
)

private val DarkCalculatorColors = CalculatorColors(
  displayCard = DarkSurface,
  displayBorder = DarkOutline,
  digitKey = DarkSurfaceVariant,
  digitKeyContent = DarkTextPrimary,
  digitKeyBorder = DarkOutline,
  utilityKey = DarkUtilityContainer,
  utilityKeyContent = DarkOnUtilityContainer,
  operatorKey = DarkOperatorContainer,
  operatorKeyContent = DarkOnOperatorContainer,
  scientificKey = DarkScientificContainer,
  scientificKeyContent = DarkOnScientificContainer,
  equalsKey = DarkPrimary,
  equalsKeyContent = DarkOnPrimary,
  accentGlow = Color(0x22FF6341),
)

val LocalCalculatorColors = staticCompositionLocalOf { LightCalculatorColors }

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkOperatorContainer,
  onPrimaryContainer = DarkOnOperatorContainer,
  secondary = DarkOnOperatorContainer,
  onSecondary = DarkBackground,
  secondaryContainer = DarkUtilityContainer,
  onSecondaryContainer = DarkOnUtilityContainer,
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkOutline,
  error = DarkError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
)

private val LightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightOperatorContainer,
  onPrimaryContainer = LightOnOperatorContainer,
  secondary = LightOnOperatorContainer,
  onSecondary = LightOnPrimary,
  secondaryContainer = LightUtilityContainer,
  onSecondaryContainer = LightOnUtilityContainer,
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightOutline,
  error = LightError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
)

@Composable
fun CalculatorTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val calcColors = if (darkTheme) DarkCalculatorColors else LightCalculatorColors

  CompositionLocalProvider(LocalCalculatorColors provides calcColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CalculatorTypography,
      content = content,
    )
  }
}

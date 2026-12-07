package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class CustomAppColors(
  val background: Color,
  val card: Color,
  val cardBorder: Color,
  val ink: Color,
  val textMuted: Color,
  val isDark: Boolean
)

val LocalAppColors = staticCompositionLocalOf {
  CustomAppColors(
    background = BackgroundLight,
    card = CardLight,
    cardBorder = CardBorderLight,
    ink = InkPrimaryLight,
    textMuted = TextMutedLight,
    isDark = false
  )
}

private val LightHandcraftedColorScheme = lightColorScheme(
  primary = InkPrimaryLight,
  onPrimary = CardLight,
  primaryContainer = CardLight,
  onPrimaryContainer = InkPrimaryLight,
  secondary = TextMutedLight,
  onSecondary = CardLight,
  secondaryContainer = CardLight,
  onSecondaryContainer = InkPrimaryLight,
  tertiary = AccentSky,
  onTertiary = InkPrimaryLight,
  background = BackgroundLight,
  onBackground = InkPrimaryLight,
  surface = CardLight,
  onSurface = InkPrimaryLight,
  surfaceVariant = CardLight,
  onSurfaceVariant = TextMutedLight,
  outline = CardBorderLight,
  outlineVariant = CardBorderLight
)

private val DarkHandcraftedColorScheme = darkColorScheme(
  primary = InkPrimaryDark,
  onPrimary = BackgroundDark,
  primaryContainer = CardDark,
  onPrimaryContainer = InkPrimaryDark,
  secondary = TextMutedDark,
  onSecondary = BackgroundDark,
  secondaryContainer = CardDark,
  onSecondaryContainer = InkPrimaryDark,
  tertiary = AccentSky,
  onTertiary = BackgroundDark,
  background = BackgroundDark,
  onBackground = InkPrimaryDark,
  surface = CardDark,
  onSurface = InkPrimaryDark,
  surfaceVariant = CardDark,
  onSurfaceVariant = TextMutedDark,
  outline = CardBorderDark,
  outlineVariant = CardBorderDark
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) DarkHandcraftedColorScheme else LightHandcraftedColorScheme
  val customColors = CustomAppColors(
    background = if (darkTheme) BackgroundDark else BackgroundLight,
    card = if (darkTheme) CardDark else CardLight,
    cardBorder = if (darkTheme) CardBorderDark else CardBorderLight,
    ink = if (darkTheme) InkPrimaryDark else InkPrimaryLight,
    textMuted = if (darkTheme) TextMutedDark else TextMutedLight,
    isDark = darkTheme
  )

  CompositionLocalProvider(LocalAppColors provides customColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content
    )
  }
}

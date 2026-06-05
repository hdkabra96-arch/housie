package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
  primary = IndigoPrimaryDark,
  onPrimary = IndigoOnPrimaryDark,
  primaryContainer = IndigoPrimaryContainerDark,
  onPrimaryContainer = IndigoOnPrimaryContainer,
  secondary = AmberSecondaryDark,
  onSecondary = AmberOnSecondaryDark,
  secondaryContainer = AmberSecondaryContainerDark,
  onSecondaryContainer = AmberSecondaryContainer,
  tertiary = PinkTertiaryDark,
  onTertiary = PinkOnTertiaryDark,
  tertiaryContainer = PinkTertiaryContainerDark,
  onTertiaryContainer = PinkTertiaryContainer,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkContainerHigh,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = OutlineColor,
  outlineVariant = OutlineVariantColor,
  error = ErrorColor,
  onError = OnErrorColor,
  errorContainer = ErrorContainerColor,
  onErrorContainer = OnErrorContainerColor
)

private val LightColorScheme = lightColorScheme(
  primary = IndigoPrimary,
  onPrimary = IndigoOnPrimary,
  primaryContainer = IndigoPrimaryContainer,
  onPrimaryContainer = IndigoOnPrimaryContainer,
  secondary = AmberSecondary,
  onSecondary = AmberOnSecondary,
  secondaryContainer = AmberSecondaryContainer,
  onSecondaryContainer = AmberOnSecondaryContainer,
  tertiary = PinkTertiary,
  onTertiary = PinkOnTertiary,
  tertiaryContainer = PinkTertiaryContainer,
  onTertiaryContainer = PinkOnTertiaryContainer,
  background = PlayBackground,
  onBackground = PlayOnBackground,
  surface = PlaySurface,
  onSurface = PlayOnSurface,
  surfaceVariant = PlayOnSurfaceVariant,
  onSurfaceVariant = PlayOnSurfaceVariant,
  outline = OutlineColor,
  outlineVariant = OutlineVariantColor,
  error = ErrorColor,
  onError = OnErrorColor,
  errorContainer = ErrorContainerColor,
  onErrorContainer = OnErrorContainerColor
)

@Composable
fun MyApplicationTheme(
  appThemeSetting: String = "System", // "System", "Light", "Dark"
  content: @Composable () -> Unit,
) {
  val darkTheme = when (appThemeSetting) {
    "Dark" -> true
    "Light" -> false
    else -> isSystemInDarkTheme()
  }

  val colorScheme = if (darkTheme) {
    DarkColorScheme
  } else {
    LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

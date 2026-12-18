package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeModePreference

private val SmartLightColorScheme =
  lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = SmartNavy,
    secondary = ElectricCyan,
    onSecondary = SmartNavy,
    secondaryContainer = Color(0xFFD9F3FF),
    onSecondaryContainer = SmartNavy,
    tertiary = StatusSuccess,
    onTertiary = Color.White,
    background = LightIceBg,
    onBackground = SmartNavy,
    surface = LightCardSurface,
    onSurface = SmartNavy,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    outline = LightOutline,
    error = StatusCritical,
    onError = Color.White,
  )

private val SmartDarkColorScheme =
  darkColorScheme(
    primary = DarkElectricBlue,
    onPrimary = DarkSlateBg,
    primaryContainer = DarkElectricContainer,
    onPrimaryContainer = DarkIceText,
    secondary = ElectricCyan,
    onSecondary = DarkSlateBg,
    secondaryContainer = Color(0xFF0A2E4D),
    onSecondaryContainer = DarkIceText,
    tertiary = Color(0xFF2DD4BF),
    onTertiary = DarkSlateBg,
    background = DarkSlateBg,
    onBackground = DarkIceText,
    surface = DarkCardSurface,
    onSurface = DarkIceText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = DarkSlateBg,
  )

val SmartShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun MenimMehellemTheme(
  themePreference: ThemeModePreference = ThemeModePreference.SYSTEM,
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themePreference) {
      ThemeModePreference.SYSTEM -> isSystemInDarkTheme()
      ThemeModePreference.LIGHT -> false
      ThemeModePreference.DARK -> true
    }

  val colorScheme = if (darkTheme) SmartDarkColorScheme else SmartLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = SmartShapes,
    content = content,
  )
}

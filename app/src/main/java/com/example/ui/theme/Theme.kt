package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = SophisticatedDarkPrimary,
    onPrimary = SophisticatedDarkOnPrimary,
    secondary = SophisticatedDarkSecondary,
    onSecondary = SophisticatedDarkOnSecondary,
    tertiary = SophisticatedDarkTertiary,
    background = SophisticatedDarkBackground,
    onBackground = SophisticatedDarkOnBackground,
    surface = SophisticatedDarkSurface,
    onSurface = SophisticatedDarkOnBackground,
    surfaceVariant = SophisticatedDarkSurfaceVariant,
    onSurfaceVariant = SophisticatedDarkOnSurfaceVariant,
    outline = SophisticatedDarkOutline,
    error = CrimsonAlert
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepSlate,
    onPrimary = TextIvory,
    secondary = AccentTeal,
    onSecondary = MidnightNavy,
    tertiary = EmeraldSecondary,
    background = TextIvory,
    onBackground = MidnightNavy,
    surface = TextIvory,
    onSurface = MidnightNavy,
    error = CrimsonAlert
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to premium dark academic theme
  dynamicColor: Boolean = false, // Use our gorgeous custom colors instead of muddy wallpaper colors
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

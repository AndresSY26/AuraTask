package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkMinPrimary,
    onPrimary = DarkMinBg,
    primaryContainer = DarkMinPrimaryContainer,
    onPrimaryContainer = DarkMinOnPrimaryContainer,
    background = DarkMinBg,
    onBackground = DarkMinText,
    surface = DarkMinBg,
    onSurface = DarkMinText,
    surfaceVariant = Color(0xFF222026),
    onSurfaceVariant = DarkMinText.copy(alpha = 0.7f),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    surfaceContainer = Color(0xFF1D1B20)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = MinPrimary,
    onPrimary = Color.White,
    primaryContainer = MinPrimaryContainer,
    onPrimaryContainer = MinOnPrimaryContainer,
    secondary = MinSecondaryText,
    onSecondary = Color.White,
    secondaryContainer = MinSecondaryContainer,
    onSecondaryContainer = MinOnSecondaryContainer,
    background = MinBg,
    onBackground = MinText,
    surface = MinBg,
    onSurface = MinText,
    surfaceVariant = MinSecondaryContainer,
    onSurfaceVariant = MinSecondaryText,
    outline = MinOutline,
    outlineVariant = Color(0xFFE7E0EC),
    error = MinError,
    onError = Color.White,
    surfaceContainer = Color(0xFFF3F4F9)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is false by default to ensure Clean Minimalism is applied
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

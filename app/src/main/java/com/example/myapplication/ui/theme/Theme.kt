package com.example.myapplication.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = MetallicGold,
    onPrimary = DeepBlack,
    secondary = SoftGold,
    tertiary = SoftGold,
    background = DeepBlack,
    surface = Charcoal,
    onPrimaryContainer = SoftGold,
    onSecondaryContainer = SoftGold,
    onTertiaryContainer = SoftGold,
    onBackground = White,
    onSurface = White,
    surfaceVariant = Charcoal,
    onSurfaceVariant = LightGray,
    outline = MetallicGold
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryFreshGreen,
    onPrimary = PureWhiteSurface,
    secondary = SecondaryBrightAmber,
    onSecondary = TextPrimaryDarkGrey,
    tertiary = AccentVibrantOrange,
    onTertiary = PureWhiteSurface,
    background = SoftWhiteBackground,
    onBackground = TextPrimaryDarkGrey,
    surface = PureWhiteSurface,
    onSurface = TextPrimaryDarkGrey,
    surfaceVariant = Color(0xFFE0E0E0), // Subtle contrast
    onSurfaceVariant = TextSecondaryLightGrey,
    outline = PrimaryFreshGreen
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

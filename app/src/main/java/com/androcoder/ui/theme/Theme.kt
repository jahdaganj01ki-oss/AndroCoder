package com.androcoder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = DarkBg,
    secondary = BlueGrey80,
    background = DarkBg,
    onBackground = OnDark,
    surface = DarkSurface,
    onSurface = OnDark,
    surfaceVariant = DarkSurfaceVariant,
    error = ErrorRed,
)

private val LightColors = lightColorScheme(
    primary = Accent,
    secondary = BlueGrey80,
    background = OnDark,
    onBackground = DarkBg,
    surface = DarkSurfaceVariant,
    onSurface = DarkBg,
    error = ErrorRed,
)

@Composable
fun AndroCoderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
package com.gvrstudio.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val DarkPrimary = Color(0xFF121212)
private val DarkSecondary = Color(0xFF1E1E1E)
private val Accent = Color(0xFF03DAC6)
private val Error = Color(0xFFCF6679)
private val OnPrimary = Color(0xFF000000)
private val OnSecondary = Color(0xFFFFFFFF)
private val OnBackground = Color(0xFFFFFFFF)
private val OnSurface = Color(0xFFFFFFFF)
private val OnError = Color(0xFFFFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = Accent,
    secondary = DarkSecondary,
    background = DarkPrimary,
    surface = DarkSecondary,
    error = Error,
    onPrimary = OnPrimary,
    onSecondary = OnSecondary,
    onBackground = OnBackground,
    onSurface = OnSurface,
    onError = OnError
)

@Composable
fun GvrStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography(),
        shapes = Shapes(),
        content = content
    )
}
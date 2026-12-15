package com.example.browsoclast.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = VermilionDark,
    onPrimary = ObsidianBg,
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = WarmIvory,
    secondary = AmberAccent,
    onSecondary = ObsidianBg,
    background = ObsidianBg,
    onBackground = WarmIvory,
    surface = ObsidianSurface,
    onSurface = WarmIvory,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateMuted,
    outline = Color(0xFF363F52)
)

private val LightColorScheme = lightColorScheme(
    primary = Vermilion,
    onPrimary = PaperBg,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = InkText,
    secondary = AmberAccent,
    onSecondary = InkText,
    background = PaperBg,
    onBackground = InkText,
    surface = PaperSurface,
    onSurface = InkText,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFC5BEB2)
)

@Composable
fun BrowsoclastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

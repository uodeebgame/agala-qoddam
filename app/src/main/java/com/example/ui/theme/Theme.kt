package com.egyphs.agalaqoddam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AgalaLightColorScheme = lightColorScheme(
    primary = AgalaPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = AgalaAccent,
    onSecondary = AgalaInk,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = AgalaSuccess,
    onTertiary = Color.White,
    error = AgalaDanger,
    onError = Color.White,
    background = AgalaPaper,
    onBackground = AgalaInk,
    surface = AgalaPaper,
    onSurface = AgalaInk,
    surfaceVariant = AgalaPaperVariant,
    onSurfaceVariant = AgalaMutedInk
)

@Composable
fun AgalaQoddamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AgalaLightColorScheme,
        typography = Typography,
        content = content
    )
}

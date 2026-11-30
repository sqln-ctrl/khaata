package com.example.khaata.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KhaataColors = lightColorScheme(
    primary = KhaataActionGreen,
    onPrimary = Color.White,
    primaryContainer = KhaataPaleGreen,
    onPrimaryContainer = KhaataDeepGreen,
    secondary = KhaataDeepGreen,
    onSecondary = Color.White,
    secondaryContainer = KhaataPaleGreen,
    onSecondaryContainer = KhaataDeepGreen,
    tertiary = KhaataAmber,
    onTertiary = KhaataInk,
    background = KhaataBackground,
    onBackground = KhaataInk,
    surface = Color.White,
    onSurface = KhaataInk,
    surfaceVariant = KhaataPaleGreen,
    onSurfaceVariant = KhaataSecondaryText,
    outline = KhaataSecondaryText,
    outlineVariant = KhaataBorder,
    error = Color(0xFFBA1A1A),
)

@Composable
fun KhaataTheme(content: @Composable () -> Unit) {
    // Only the supplied light palette is approved. Wallpaper colors must not replace it.
    MaterialTheme(
        colorScheme = KhaataColors,
        typography = KhaataTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(18.dp),
        ),
        content = content,
    )
}

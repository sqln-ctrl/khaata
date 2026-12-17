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
    surface = KhaataSheet,
    onSurface = KhaataInk,
    surfaceVariant = Color(0xFFEBE6DA),
    onSurfaceVariant = KhaataSecondaryText,
    outline = KhaataStrongBorder,
    outlineVariant = KhaataBorder,
    error = Color(0xFFA33A29),
)

@Composable
fun KhaataTheme(content: @Composable () -> Unit) {
    // Only the supplied light palette is approved. Wallpaper colors must not replace it.
    MaterialTheme(
        colorScheme = KhaataColors,
        typography = KhaataTypography,
        shapes = Shapes(
            small = RoundedCornerShape(3.dp),
            medium = RoundedCornerShape(6.dp),
            large = RoundedCornerShape(6.dp),
        ),
        content = content,
    )
}

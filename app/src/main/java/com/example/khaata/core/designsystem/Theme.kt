package com.example.khaata.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KhaataColors = darkColorScheme(
    primary = Primary, onPrimary = OnPrimary,
    primaryContainer = Tint, onPrimaryContainer = PrimaryText,
    secondary = Primary, onSecondary = OnPrimary,
    secondaryContainer = Tint, onSecondaryContainer = PrimaryText,
    tertiary = Primary, onTertiary = OnPrimary,
    background = Background, onBackground = PrimaryText,
    surface = SurfaceColor, onSurface = PrimaryText,
    surfaceContainerLowest = Background, surfaceContainerLow = SurfaceColor,
    surfaceContainer = SurfaceColor, surfaceContainerHigh = SurfaceColor, surfaceContainerHighest = Tint,
    inverseSurface = PrimaryText, inverseOnSurface = Background, inversePrimary = Color(0xFF4D6500),
    surfaceVariant = Tint, onSurfaceVariant = SecondaryText,
    surfaceTint = Color.Transparent, outline = Border, outlineVariant = Border,
    error = KhaataError, onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6), scrim = Scrim,
)

@Composable
fun KhaataTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KhaataColors,
        typography = KhaataTypography,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(12.dp),
        ),
        content = content,
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SlrDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = BlueprintNavy,
    onPrimaryContainer = Slate100,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    tertiary = AmberGold,
    onTertiary = Color.Black,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    outline = Slate700,
    error = RoseAlert,
    onError = Color.White
)

@Composable
fun SlrSchematicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SlrDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}

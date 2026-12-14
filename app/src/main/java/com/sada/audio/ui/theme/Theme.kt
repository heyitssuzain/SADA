package com.sada.audio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SadaColorScheme = lightColorScheme(
    primary = Sunflower,
    onPrimary = Ivory,
    primaryContainer = SunflowerSoft,
    onPrimaryContainer = Ivory,
    secondary = Olive,
    onSecondary = Surface,
    secondaryContainer = Clay,
    onSecondaryContainer = Ivory,
    tertiary = Champagne,
    onTertiary = Surface,
    background = Ink,
    onBackground = Ivory,
    surface = Surface,
    onSurface = Ivory,
    surfaceVariant = Clay,
    onSurfaceVariant = IvoryDim,
    surfaceContainer = Surface,
    surfaceContainerHigh = InkElevated,
    surfaceContainerHighest = Clay,
    outline = Hairline,
    outlineVariant = Hairline,
    error = ErrorSoft,
    onError = Surface,
    scrim = Ivory
)

private val SadaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun SadaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SadaColorScheme,
        typography = SadaTypography,
        shapes = SadaShapes,
        content = content
    )
}

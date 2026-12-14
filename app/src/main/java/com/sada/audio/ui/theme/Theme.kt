package com.sada.audio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SadaColorScheme = darkColorScheme(
    primary = Olive,
    onPrimary = Ink,
    primaryContainer = SurfaceHigh,
    onPrimaryContainer = Ivory,
    secondary = Champagne,
    onSecondary = Ink,
    secondaryContainer = Surface,
    onSecondaryContainer = Ivory,
    tertiary = IvoryDim,
    onTertiary = Ink,
    background = Ink,
    onBackground = Ivory,
    surface = Surface,
    onSurface = Ivory,
    surfaceVariant = InkElevated,
    onSurfaceVariant = IvoryDim,
    surfaceContainer = InkElevated,
    surfaceContainerHigh = SurfaceHigh,
    outline = Hairline,
    outlineVariant = Hairline,
    error = ErrorSoft,
    onError = Ink,
    scrim = Ink
)

private val SadaShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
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

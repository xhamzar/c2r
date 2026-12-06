package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val C2rLightColorScheme = lightColorScheme(
    primary = C2rCharcoalInk,
    onPrimary = C2rPureWhite,
    primaryContainer = C2rPaperSurface,
    onPrimaryContainer = C2rCharcoalInk,
    secondary = C2rSlateMuted,
    onSecondary = C2rPureWhite,
    secondaryContainer = C2rSoftBlueAccent,
    onSecondaryContainer = C2rCharcoalInk,
    tertiary = C2rOnlineGreen,
    background = C2rPureWhite,
    onBackground = C2rCharcoalInk,
    surface = C2rPureWhite,
    onSurface = C2rCharcoalInk,
    surfaceVariant = C2rPaperSurface,
    onSurfaceVariant = C2rSlateMuted,
    outline = C2rHairlineBorder,
    outlineVariant = C2rHairlineBorder,
    error = C2rErrorRed,
    onError = C2rPureWhite
)

private val C2rDarkColorScheme = darkColorScheme(
    primary = C2rDarkTextPrimary,
    onPrimary = C2rDarkBackground,
    primaryContainer = C2rDarkSurface,
    onPrimaryContainer = C2rDarkTextPrimary,
    secondary = C2rDarkTextMuted,
    onSecondary = C2rDarkBackground,
    tertiary = C2rOnlineGreen,
    background = C2rDarkBackground,
    onBackground = C2rDarkTextPrimary,
    surface = C2rDarkBackground,
    onSurface = C2rDarkTextPrimary,
    surfaceVariant = C2rDarkSurface,
    onSurfaceVariant = C2rDarkTextMuted,
    outline = C2rDarkBorder,
    outlineVariant = C2rDarkBorder,
    error = C2rErrorRed,
    onError = C2rPureWhite
)

val C2rShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun C2rTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) C2rDarkColorScheme else C2rLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = C2rTypography,
        shapes = C2rShapes,
        content = content
    )
}

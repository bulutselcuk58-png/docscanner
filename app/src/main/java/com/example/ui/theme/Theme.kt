package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = OpticalTealLight,
    onPrimary = OnOpticalTealLight,
    primaryContainer = OpticalTealContainerLight,
    onPrimaryContainer = OnOpticalTealContainerLight,
    secondary = SlateInkLight,
    onSecondary = OnSlateInkLight,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = OnSlateContainerLight,
    tertiary = AmberHighlightLight,
    onTertiary = OnAmberHighlightLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    background = PaperBackgroundLight,
    onBackground = OnPaperLight,
    surface = PaperSurfaceLight,
    onSurface = OnPaperLight,
    surfaceVariant = PaperSurfaceVariantLight,
    onSurfaceVariant = OnPaperMutedLight,
    surfaceContainerLowest = PaperSurfaceLight,
    surfaceContainerLow = PaperBackgroundLight,
    surfaceContainer = PaperSurfaceVariantLight,
    surfaceContainerHigh = SlateContainerLight,
    outline = OutlineLight,
    outlineVariant = OutlineSubtleLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = OpticalTealDark,
    onPrimary = OnOpticalTealDark,
    primaryContainer = OpticalTealContainerDark,
    onPrimaryContainer = OnOpticalTealContainerDark,
    secondary = SlateInkDark,
    onSecondary = OnSlateInkDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    tertiary = AmberHighlightDark,
    onTertiary = OnAmberHighlightDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = StudioBackgroundDark,
    onBackground = OnStudioDark,
    surface = StudioSurfaceDark,
    onSurface = OnStudioDark,
    surfaceVariant = StudioSurfaceVariantDark,
    onSurfaceVariant = OnStudioMutedDark,
    surfaceContainerLowest = StudioBackgroundDark,
    surfaceContainerLow = StudioSurfaceDark,
    surfaceContainer = StudioSurfaceVariantDark,
    surfaceContainerHigh = SlateContainerDark,
    outline = OutlineDark,
    outlineVariant = OutlineSubtleDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BelgeTaraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

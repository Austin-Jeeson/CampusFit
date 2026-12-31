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

private val CampusFitLightColorScheme = lightColorScheme(
    primary = DeepGreenAction,
    onPrimary = CampusOffWhite,
    primaryContainer = LimeSoft,
    onPrimaryContainer = DeepGreen,
    secondary = LimeAccent,
    onSecondary = LimeDarkText,
    secondaryContainer = CampusSurfaceTint,
    onSecondaryContainer = DeepGreen,
    tertiary = WaterGreen,
    onTertiary = CampusWhite,
    tertiaryContainer = WaterSoft,
    onTertiaryContainer = DeepGreen,
    background = CampusOffWhite,
    onBackground = DeepGreen,
    surface = CampusOffWhite,
    onSurface = DeepGreen,
    surfaceVariant = CampusSurfaceTint,
    onSurfaceVariant = MutedGreen,
    surfaceContainerLowest = CampusWhite,
    surfaceContainerLow = CampusWhite,
    surfaceContainer = CampusSurfaceTint,
    surfaceContainerHigh = CampusSurfaceStrong,
    surfaceContainerHighest = CampusSurfaceStrong,
    outline = CampusOutline,
    outlineVariant = CampusSurfaceStrong,
    error = ErrorRed,
    onError = CampusWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed,
)

private val CampusFitDarkColorScheme = darkColorScheme(
    primary = LimeAccent,
    onPrimary = DeepGreen,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = LimeAccent,
    secondary = LimeAccent,
    onSecondary = DeepGreen,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = LimeSoft,
    onTertiary = DeepGreen,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = DarkOnSurface,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = DarkError,
    onError = DarkErrorContainer,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError,
)

val CampusFitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CampusFitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useMalayalam: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CampusFitDarkColorScheme else CampusFitLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = campusFitTypography(useMalayalam),
        shapes = CampusFitShapes,
        content = content,
    )
}

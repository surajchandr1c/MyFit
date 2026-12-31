package com.myfitroutine.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = FitGreen,
    onPrimary = Color(0xFF04140A),
    primaryContainer = FitGreenContainer,
    onPrimaryContainer = FitGreenBright,
    secondary = FitOrange,
    onSecondary = Color(0xFF1F0D02),
    secondaryContainer = FitOrangeContainer,
    onSecondaryContainer = FitOrangeBright,
    tertiary = FitBlue,
    onTertiary = Color.White,
    tertiaryContainer = FitBlueContainer,
    background = FitBlack,
    onBackground = FitTextPrimary,
    surface = FitCharcoal,
    onSurface = FitTextPrimary,
    surfaceVariant = FitSurface,
    onSurfaceVariant = FitTextSecondary,
    surfaceContainerLowest = FitBlack,
    surfaceContainerLow = FitCharcoal,
    surfaceContainer = FitSurface,
    surfaceContainerHigh = FitSurfaceHigh,
    surfaceContainerHighest = FitSurfaceHighest,
    outline = FitOutline,
    outlineVariant = FitOutlineSubtle,
    error = FitRed,
    onError = Color.White,
    errorContainer = FitRedContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LightColors = lightColorScheme(
    primary = FitGreenDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = FitOrangeDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF431407),
    tertiary = FitBlue,
    onTertiary = Color.White,
    background = FitLightBg,
    onBackground = FitLightTextPrimary,
    surface = FitLightSurface,
    onSurface = FitLightTextPrimary,
    surfaceVariant = FitLightSurfaceHigh,
    onSurfaceVariant = FitLightTextSecondary,
    surfaceContainerLow = FitLightSurface,
    surfaceContainer = FitLightSurface,
    surfaceContainerHigh = FitLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE0E5EC),
    outline = FitLightOutline,
    outlineVariant = Color(0xFFE4E9EF),
    error = FitRed,
    onError = Color.White
)

private val MyFitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyFitRoutineTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MyFitTypography,
        shapes = MyFitShapes,
        content = content
    )
}

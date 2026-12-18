package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val FolioLightColorScheme = lightColorScheme(
    primary = FolioTerracotta,
    onPrimary = FolioPaperSurface,
    primaryContainer = FolioTerracottaContainer,
    onPrimaryContainer = FolioOnTerracottaContainer,
    secondary = FolioSage,
    onSecondary = FolioPaperSurface,
    secondaryContainer = FolioSageContainer,
    onSecondaryContainer = FolioOnSageContainer,
    tertiary = FolioSlate,
    onTertiary = FolioPaperSurface,
    tertiaryContainer = FolioSlateContainer,
    onTertiaryContainer = FolioOnSlateContainer,
    background = FolioCreamBackground,
    onBackground = FolioInk,
    surface = FolioPaperSurface,
    onSurface = FolioInk,
    surfaceVariant = FolioStoneVariant,
    onSurfaceVariant = FolioUmber,
    surfaceContainerLowest = FolioPaperSurface,
    surfaceContainerLow = FolioSurfaceLow,
    surfaceContainer = FolioSurfaceMid,
    surfaceContainerHigh = FolioSurfaceHigh,
    surfaceContainerHighest = FolioSurfaceHighest,
    outline = FolioOutline,
    outlineVariant = FolioOutlineSoft,
    error = FolioError,
    onError = FolioPaperSurface,
    errorContainer = FolioErrorContainer,
    onErrorContainer = FolioInk,
)

private val FolioDarkColorScheme = darkColorScheme(
    primary = FolioDarkTerracotta,
    onPrimary = FolioDarkBackground,
    primaryContainer = FolioDarkTerracottaContainer,
    onPrimaryContainer = FolioDarkOnTerracottaContainer,
    secondary = FolioDarkSage,
    onSecondary = FolioDarkBackground,
    secondaryContainer = FolioDarkSageContainer,
    onSecondaryContainer = FolioDarkOnSageContainer,
    tertiary = FolioDarkSlate,
    onTertiary = FolioDarkBackground,
    tertiaryContainer = FolioDarkSlateContainer,
    onTertiaryContainer = FolioDarkOnSlateContainer,
    background = FolioDarkBackground,
    onBackground = FolioDarkInk,
    surface = FolioDarkSurface,
    onSurface = FolioDarkInk,
    surfaceVariant = FolioDarkSurfaceVariant,
    onSurfaceVariant = FolioDarkUmber,
    surfaceContainerLowest = FolioDarkBackground,
    surfaceContainerLow = FolioDarkSurfaceLow,
    surfaceContainer = FolioDarkSurfaceMid,
    surfaceContainerHigh = FolioDarkSurfaceHigh,
    surfaceContainerHighest = FolioDarkSurfaceHighest,
    outline = FolioDarkOutline,
    outlineVariant = FolioDarkOutlineSoft,
    error = FolioDarkError,
    onError = FolioDarkBackground,
    errorContainer = FolioDarkErrorContainer,
    onErrorContainer = FolioDarkInk,
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun FolioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) FolioDarkColorScheme else FolioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FolioShapes,
        content = content
    )
}

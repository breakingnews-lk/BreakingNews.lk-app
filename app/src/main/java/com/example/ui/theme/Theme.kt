package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NewsDarkColorScheme = darkColorScheme(
    primary = BrandRed,
    onPrimary = PureWhite,
    primaryContainer = BrandRedTintDark,
    onPrimaryContainer = PureWhite,
    secondary = PureWhite,
    onSecondary = PitchBlack,
    secondaryContainer = NewsroomCardDark,
    onSecondaryContainer = OffWhiteText,
    tertiary = BrandRedCoral,
    onTertiary = PitchBlack,
    background = PitchBlack,
    onBackground = OffWhiteText,
    surface = NewsroomCharcoal,
    onSurface = OffWhiteText,
    surfaceVariant = NewsroomCardDark,
    onSurfaceVariant = DarkSubtleText,
    surfaceContainerLowest = PitchBlack,
    surfaceContainerLow = NewsroomCharcoal,
    surfaceContainer = NewsroomCardDark,
    surfaceContainerHigh = ColorTokens.DarkElevated,
    surfaceContainerHighest = DarkBorder,
    outline = DarkBorder,
    outlineVariant = ColorTokens.DarkSubtleBorder,
    error = BrandRedBright,
    onError = PureWhite
)

private val NewsLightColorScheme = lightColorScheme(
    primary = BrandRed,
    onPrimary = PureWhite,
    primaryContainer = BrandRedTintLight,
    onPrimaryContainer = BrandRedDark,
    secondary = PitchBlack,
    onSecondary = PureWhite,
    secondaryContainer = NewsprintWhite,
    onSecondaryContainer = PitchBlack,
    tertiary = BrandRedCoral,
    onTertiary = PureWhite,
    background = NewsprintWhite,
    onBackground = PitchBlack,
    surface = PureWhite,
    onSurface = PitchBlack,
    surfaceVariant = NewsprintWhite,
    onSurfaceVariant = LightSubtleText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = NewsprintWhite,
    surfaceContainerHigh = LightBorder,
    surfaceContainerHighest = LightBorder,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = BrandRedDark,
    onError = PureWhite
)

private object ColorTokens {
    val DarkElevated = androidx.compose.ui.graphics.Color(0xFF242424)
    val DarkSubtleBorder = androidx.compose.ui.graphics.Color(0xFF232323)
}

private val NewsShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun BreakingNewsTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NewsDarkColorScheme else NewsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = NewsShapes,
        content = content
    )
}

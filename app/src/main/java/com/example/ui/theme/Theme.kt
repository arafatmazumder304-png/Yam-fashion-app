package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepBlack,
    onPrimary = PureWhite,
    primaryContainer = SoftStone,
    onPrimaryContainer = DeepBlack,
    secondary = OffWhite,
    onSecondary = DarkCharcoal,
    secondaryContainer = SoftStone,
    onSecondaryContainer = DeepBlack,
    tertiary = ElegantBeige,
    onTertiary = DeepBlack,
    tertiaryContainer = OffWhite,
    onTertiaryContainer = DarkCharcoal,
    background = PureWhite,
    onBackground = DarkCharcoal,
    surface = PureWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = OffWhite,
    onSurfaceVariant = MutedCharcoal,
    outline = HairlineBorder,
    outlineVariant = SoftStone,
    error = EditorialCrimson,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = IvoryText,
    onPrimary = DeepBlack,
    primaryContainer = ObsidianContainer,
    onPrimaryContainer = IvoryText,
    secondary = ObsidianSurface,
    onSecondary = IvoryText,
    secondaryContainer = ObsidianContainer,
    onSecondaryContainer = IvoryText,
    tertiary = ElegantBeige,
    onTertiary = DeepBlack,
    tertiaryContainer = ObsidianContainer,
    onTertiaryContainer = ElegantBeige,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = MutedIvory,
    outline = DarkHairline,
    outlineVariant = ObsidianContainer,
    error = EditorialCrimson,
    onError = PureWhite
)

val MaisonNoirShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun MaisonNoirTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaisonNoirTypography,
        shapes = MaisonNoirShapes,
        content = content
    )
}

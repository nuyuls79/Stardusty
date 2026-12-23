package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixSlate = androidx.compose.ui.graphics.Color(0xFF232D4F)

private val StardustyDarkColorScheme = darkColorScheme(
    primary = StardustGold,
    onPrimary = StardustOnGold,
    primaryContainer = StardustGoldSoft,
    onPrimaryContainer = StardustGold,
    secondary = NebulaCyan,
    onSecondary = NebulaOnCyan,
    secondaryContainer = NebulaCyanSoft,
    onSecondaryContainer = NebulaCyan,
    tertiary = CinemaEmerald,
    onTertiary = StardustObsidian,
    background = StardustObsidian,
    onBackground = StarlightWhite,
    surface = StardustNight,
    onSurface = StarlightWhite,
    surfaceVariant = StardustSlate,
    onSurfaceVariant = StarlightMist,
    surfaceContainerLowest = StardustObsidian,
    surfaceContainerLow = StardustNight,
    surfaceContainer = StardustSlate,
    surfaceContainerHigh = StardustSlateElevated,
    surfaceContainerHighest = ColorMixSlate,
    outline = StardustOutline,
    outlineVariant = StardustOutlineBright,
    error = CinemaCoral,
    onError = StardustObsidian,
    errorContainer = CinemaCoralSoft,
    onErrorContainer = CinemaCoral,
)

val StardustyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StardustyTvTheme(
    content: @Composable () -> Unit,
) {
    // Living-room TV apps stay in cinema-dark mode for glare-free large-screen viewing.
    MaterialTheme(
        colorScheme = StardustyDarkColorScheme,
        typography = StardustyTypography,
        shapes = StardustyShapes,
        content = content,
    )
}

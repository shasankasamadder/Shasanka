package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SSUpdateLightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = PureWhite,
    primaryContainer = BrandBlueContainer,
    onPrimaryContainer = BrandBlueDark,
    secondary = SuccessGreen,
    onSecondary = PureWhite,
    secondaryContainer = SuccessGreenContainer,
    onSecondaryContainer = SuccessGreen,
    tertiary = CatSports,
    onTertiary = PureWhite,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = WarningAmber,
    background = PureWhite,
    onBackground = CharcoalPrimary,
    surface = PureWhite,
    onSurface = CharcoalPrimary,
    surfaceVariant = SoftCardSurface,
    onSurfaceVariant = CharcoalSecondary,
    outline = HairlineBorder,
    outlineVariant = StrongBorder,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = ErrorCrimson,
)

val SSUpdateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Forces Pure White Light Mode globally across the entire app,
 * intentionally ignoring system dark theme settings.
 */
@Composable
fun SSUpdateTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SSUpdateLightColorScheme,
        typography = SSUpdateTypography,
        shapes = SSUpdateShapes,
        content = content,
    )
}

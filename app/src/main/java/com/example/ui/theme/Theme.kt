package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VitalSyncLightColors = lightColorScheme(
    primary = ForestSage,
    onPrimary = PureWhite,
    primaryContainer = LightSageContainer,
    onPrimaryContainer = ForestSageDark,
    secondary = EmeraldAccent,
    onSecondary = PureWhite,
    secondaryContainer = SoftSageSurface,
    onSecondaryContainer = CharcoalInk,
    tertiary = WaterSlateBlue,
    onTertiary = PureWhite,
    tertiaryContainer = WaterContainerBlue,
    onTertiaryContainer = WaterSlateBlue,
    background = CanvasOffWhite,
    onBackground = CharcoalInk,
    surface = PureWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SoftSageSurface,
    onSurfaceVariant = MutedSlate,
    outline = SoftSageBorder,
    outlineVariant = LightSageContainer,
    error = TerracottaAlert,
    onError = PureWhite,
    errorContainer = TerracottaContainer,
    onErrorContainer = TerracottaAlert
)

val VitalSyncShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VitalSyncTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VitalSyncLightColors,
        typography = VitalSyncTypography,
        shapes = VitalSyncShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightRoyalSanatanamColorScheme = lightColorScheme(
    primary = SindoorVermilion,
    onPrimary = PureIvory,
    primaryContainer = QuoteSaffronTint,
    onPrimaryContainer = SacredInkDark,
    secondary = BhagwaDeep,
    onSecondary = PureIvory,
    secondaryContainer = CardSelectedSurface,
    onSecondaryContainer = SacredInkDark,
    tertiary = RoyalGold,
    onTertiary = SacredInkDark,
    background = RoyalCanvasCenter,
    onBackground = SacredInkDark,
    surface = CardPearlSurface,
    onSurface = SacredInkDark,
    surfaceVariant = RoyalCanvasMid,
    onSurfaceVariant = SacredBodyInk,
    outline = CardGoldBorder
)

@Composable
fun ShriSanatanamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightRoyalSanatanamColorScheme,
        typography = ShriSanatanamTypography,
        content = content
    )
}

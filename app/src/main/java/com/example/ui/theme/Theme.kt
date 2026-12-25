package com.example.ui.theme

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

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

/**
 * Computes a proportional display scale factor so layouts designed around ~411dp
 * smoothly zoom out on compact/short phones (preventing clipped or crushed buttons)
 * and gently scale up on larger phones without oversizing tablets.
 */
internal fun computeAdaptiveDisplayScale(
    screenWidthDp: Int,
    screenHeightDp: Int,
    smallestScreenWidthDp: Int,
    isLandscape: Boolean
): Float {
    val effectiveWidth = if (isLandscape && smallestScreenWidthDp > 0) {
        minOf(screenWidthDp.coerceAtLeast(280), smallestScreenWidthDp.coerceAtLeast(280))
    } else {
        screenWidthDp.coerceAtLeast(280)
    }
    val widthScale = effectiveWidth / 411f
    val heightScale = if (!isLandscape && screenHeightDp in 1..719) {
        screenHeightDp / 720f
    } else {
        1f
    }
    return minOf(widthScale, heightScale).coerceIn(0.76f, 1.08f)
}

internal fun computeSafeFontScale(
    systemFontScale: Float,
    screenWidthDp: Int
): Float {
    val maxScale = if (screenWidthDp < 375) 1.02f else 1.12f
    return systemFontScale.coerceIn(0.85f, maxScale)
}

@Composable
fun ShriSanatanamTheme(
    content: @Composable () -> Unit
) {
    val configuration = LocalConfiguration.current
    val baseDensity = LocalDensity.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val adaptiveDensity = remember(
        baseDensity.density,
        baseDensity.fontScale,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        configuration.smallestScreenWidthDp,
        isLandscape
    ) {
        val scale = computeAdaptiveDisplayScale(
            screenWidthDp = configuration.screenWidthDp,
            screenHeightDp = configuration.screenHeightDp,
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            isLandscape = isLandscape
        )
        val safeFontScale = computeSafeFontScale(
            systemFontScale = baseDensity.fontScale,
            screenWidthDp = configuration.screenWidthDp
        )
        Density(
            density = baseDensity.density * scale,
            fontScale = safeFontScale
        )
    }

    CompositionLocalProvider(LocalDensity provides adaptiveDensity) {
        MaterialTheme(
            colorScheme = LightRoyalSanatanamColorScheme,
            typography = ShriSanatanamTypography,
            content = content
        )
    }
}

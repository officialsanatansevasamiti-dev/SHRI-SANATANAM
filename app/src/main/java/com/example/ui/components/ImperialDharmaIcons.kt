package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Pure Compose vector iconography for Imperial Dharma Header & Bottom/Sidebar Navigation:
 * Temple Home, Trishool (Sangam), Temple Shikhar (Samiti), Chat Bubbles (Samvad),
 * More Menu, Mart, Granthalay Books, Vedic Star (Astrology), Vastu Grid, Notification Bell.
 */
object ImperialDharmaIcons {

    val TempleHome: ImageVector by lazy {
        ImageVector.Builder(
            name = "TempleHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Kalash finial
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(12f, 4.2f)
            }
            // Tiered temple roof + sanctum body
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 11f)
                lineTo(12f, 4.2f)
                lineTo(20.5f, 11f)
                close()
                moveTo(5.5f, 11f)
                lineTo(5.5f, 20.5f)
                lineTo(18.5f, 20.5f)
                lineTo(18.5f, 11f)
                // Inner doorway arch
                moveTo(9.8f, 20.5f)
                lineTo(9.8f, 15.2f)
                curveTo(9.8f, 13.7f, 14.2f, 13.7f, 14.2f, 15.2f)
                lineTo(14.2f, 20.5f)
                // Stepped base plinth
                moveTo(3.5f, 20.5f)
                lineTo(20.5f, 20.5f)
            }
        }.build()
    }

    val Trishool: ImageVector by lazy {
        ImageVector.Builder(
            name = "Trishool",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Center vertical prong & shaft
                moveTo(12f, 2.2f)
                lineTo(12f, 21.8f)
                // Side curved trident prongs
                moveTo(6.2f, 5.2f)
                curveTo(5.6f, 9.2f, 7.8f, 12.2f, 12f, 12.2f)
                curveTo(16.2f, 12.2f, 18.4f, 9.2f, 17.8f, 5.2f)
                // Left prong tip accent
                moveTo(5.2f, 7f)
                lineTo(6.2f, 4.4f)
                lineTo(7.4f, 6.7f)
                // Right prong tip accent
                moveTo(16.6f, 6.7f)
                lineTo(17.8f, 4.4f)
                lineTo(18.8f, 7f)
                // Center prong tip accent
                moveTo(10.8f, 4.3f)
                lineTo(12f, 2.1f)
                lineTo(13.2f, 4.3f)
                // Damaru / cross collar
                moveTo(9.5f, 15.5f)
                lineTo(14.5f, 15.5f)
            }
        }.build()
    }

    val ShikharTemple: ImageVector by lazy {
        ImageVector.Builder(
            name = "ShikharTemple",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Flag pole + Dhwaja at peak
                moveTo(12f, 1.8f)
                lineTo(12f, 5f)
                moveTo(12f, 2f)
                lineTo(16.2f, 3.2f)
                lineTo(12f, 4.4f)
                // Main Shikhar spire
                moveTo(7.2f, 13.2f)
                curveTo(7.8f, 9.5f, 9.5f, 6.4f, 12f, 5f)
                curveTo(14.5f, 6.4f, 16.2f, 9.5f, 16.8f, 13.2f)
                // Side Mandapa spires
                moveTo(4.2f, 16f)
                lineTo(6.2f, 12.2f)
                lineTo(7.2f, 13.2f)
                moveTo(19.8f, 16f)
                lineTo(17.8f, 12.2f)
                lineTo(16.8f, 13.2f)
                // Lower temple facade & sanctum arch
                moveTo(4.2f, 16f)
                lineTo(4.2f, 20.8f)
                lineTo(19.8f, 20.8f)
                lineTo(19.8f, 16f)
                moveTo(10f, 20.8f)
                lineTo(10f, 16.5f)
                curveTo(10f, 15.1f, 14f, 15.1f, 14f, 16.5f)
                lineTo(14f, 20.8f)
                // Stepped Jagati base
                moveTo(2.5f, 20.8f)
                lineTo(21.5f, 20.8f)
            }
        }.build()
    }

    val SamvadBubbles: ImageVector by lazy {
        ImageVector.Builder(
            name = "SamvadBubbles",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Primary speech bubble
                moveTo(4f, 5.5f)
                curveTo(4f, 4.4f, 4.9f, 3.5f, 6f, 3.5f)
                lineTo(15f, 3.5f)
                curveTo(16.1f, 3.5f, 17f, 4.4f, 17f, 5.5f)
                lineTo(17f, 11.5f)
                curveTo(17f, 12.6f, 16.1f, 13.5f, 15f, 13.5f)
                lineTo(8.5f, 13.5f)
                lineTo(5f, 16.5f)
                lineTo(5f, 13.5f)
                curveTo(4.4f, 13.5f, 4f, 12.8f, 4f, 11.5f)
                close()
                // Overlapping secondary dialogue bubble
                moveTo(18.5f, 8.8f)
                lineTo(19.2f, 8.8f)
                curveTo(20.2f, 8.8f, 21f, 9.6f, 21f, 10.6f)
                lineTo(21f, 15.8f)
                curveTo(21f, 16.8f, 20.2f, 17.6f, 19.2f, 17.6f)
                lineTo(19f, 17.6f)
                lineTo(19f, 20.5f)
                lineTo(15.6f, 17.6f)
                lineTo(10.8f, 17.6f)
                curveTo(9.9f, 17.6f, 9.2f, 16.9f, 9.2f, 16f)
            }
        }.build()
    }

    val MandalaMenu: ImageVector by lazy {
        ImageVector.Builder(
            name = "MandalaMenu",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                lineTo(20f, 6f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 18f)
                lineTo(15.5f, 18f)
                // Royal ornamental diamond dot on bottom right
                moveTo(19f, 16.8f)
                lineTo(20.4f, 18f)
                lineTo(19f, 19.2f)
                lineTo(17.6f, 18f)
                close()
            }
        }.build()
    }

    val MartBasket: ImageVector by lazy {
        ImageVector.Builder(
            name = "MartBasket",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 9.5f)
                lineTo(20.5f, 9.5f)
                lineTo(18.6f, 19.2f)
                curveTo(18.4f, 20f, 17.7f, 20.5f, 16.8f, 20.5f)
                lineTo(7.2f, 20.5f)
                curveTo(6.3f, 20.5f, 5.6f, 20f, 5.4f, 19.2f)
                close()
                moveTo(8f, 9.5f)
                curveTo(8f, 5.6f, 16f, 5.6f, 16f, 9.5f)
                moveTo(9.5f, 13.2f)
                lineTo(9.5f, 16.8f)
                moveTo(14.5f, 13.2f)
                lineTo(14.5f, 16.8f)
            }
        }.build()
    }

    val GranthBook: ImageVector by lazy {
        ImageVector.Builder(
            name = "GranthBook",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Left & right open pages
                moveTo(12f, 6.2f)
                curveTo(9.6f, 4.4f, 6.2f, 4.2f, 3.2f, 5f)
                lineTo(3.2f, 18.6f)
                curveTo(6.2f, 17.8f, 9.6f, 18f, 12f, 19.8f)
                lineTo(12f, 6.2f)
                curveTo(14.4f, 4.4f, 17.8f, 4.2f, 20.8f, 5f)
                lineTo(20.8f, 18.6f)
                curveTo(17.8f, 17.8f, 14.4f, 18f, 12f, 19.8f)
                // Page lines
                moveTo(5.8f, 9.4f)
                lineTo(9.4f, 9.4f)
                moveTo(5.8f, 13f)
                lineTo(9.4f, 13f)
                moveTo(14.6f, 9.4f)
                lineTo(18.2f, 9.4f)
                moveTo(14.6f, 13f)
                lineTo(18.2f, 13f)
            }
        }.build()
    }

    val JyotishStar: ImageVector by lazy {
        ImageVector.Builder(
            name = "JyotishStar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // 4-point primary star + diagonals (8-point Nakshatra star)
                moveTo(12f, 2.2f)
                lineTo(14.2f, 9.8f)
                lineTo(21.8f, 12f)
                lineTo(14.2f, 14.2f)
                lineTo(12f, 21.8f)
                lineTo(9.8f, 14.2f)
                lineTo(2.2f, 12f)
                lineTo(9.8f, 9.8f)
                close()
                moveTo(6.2f, 6.2f)
                lineTo(8.5f, 8.5f)
                moveTo(17.8f, 6.2f)
                lineTo(15.5f, 8.5f)
                moveTo(17.8f, 17.8f)
                lineTo(15.5f, 15.5f)
                moveTo(6.2f, 17.8f)
                lineTo(8.5f, 15.5f)
            }
        }.build()
    }

    val VastuGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "VastuGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Outer Vastu Mandala square
                moveTo(3.5f, 3.5f)
                lineTo(20.5f, 3.5f)
                lineTo(20.5f, 20.5f)
                lineTo(3.5f, 20.5f)
                close()
                // 3x3 internal grid lines
                moveTo(9.1f, 3.5f)
                lineTo(9.1f, 20.5f)
                moveTo(14.9f, 3.5f)
                lineTo(14.9f, 20.5f)
                moveTo(3.5f, 9.1f)
                lineTo(20.5f, 9.1f)
                moveTo(3.5f, 14.9f)
                lineTo(20.5f, 14.9f)
            }
        }.build()
    }

    val ImperialBell: ImageVector by lazy {
        ImageVector.Builder(
            name = "ImperialBell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(12f, 4f)
                moveTo(6.2f, 10.2f)
                curveTo(6.2f, 6.9f, 8.8f, 4.4f, 12f, 4.4f)
                curveTo(15.2f, 4.4f, 17.8f, 6.9f, 17.8f, 10.2f)
                lineTo(17.8f, 14.5f)
                lineTo(19.6f, 17.2f)
                lineTo(4.4f, 17.2f)
                lineTo(6.2f, 14.5f)
                close()
                moveTo(10f, 19.5f)
                curveTo(10.5f, 20.8f, 13.5f, 20.8f, 14f, 19.5f)
            }
        }.build()
    }
}

package com.example.ui.sangam

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Exact Royal Maroon / Sindoori / Gold / Cream palette matching feed.php
internal val SangamCreamBg = Color(0xFFFAF7F2)
internal val SangamCreamCard = Color(0xFFFFFDF9)
internal val SangamMaroonDeep = Color(0xFF641521)
internal val SangamMaroonPrimary = Color(0xFF791D2A)
internal val SangamMaroonDarkInk = Color(0xFF5A121D)
internal val SangamInkBody = Color(0xFF360D14)
internal val SangamSindooriRed = Color(0xFFB91C1C)
internal val SangamBhagwaOrange = Color(0xFFEA580C)
internal val SangamGold = Color(0xFFD4AF37)
internal val SangamGoldChampagne = Color(0xFFF3E5AB)
internal val SangamGoldBright = Color(0xFFFFF4C2)
internal val SangamGoldDeep = Color(0xFFA67814)
internal val SangamFooterTop = Color(0xFF65160F)
internal val SangamFooterBottom = Color(0xFF310906)

internal val SangamHeaderBrush = Brush.horizontalGradient(
    colors = listOf(SangamMaroonDeep, SangamMaroonPrimary, SangamSindooriRed, SangamBhagwaOrange)
)

internal val SangamDrawerBgBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF5A121D), Color(0xFF791D2A), Color(0xFFB91C1C))
)

internal val SangamFooterBrush = Brush.verticalGradient(
    colors = listOf(SangamFooterTop, SangamFooterBottom)
)

internal val SangamGoldTextBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFFDF7), SangamGoldChampagne, SangamGold, Color(0xFFF97316))
)

internal val SangamGoldBorderBrush = Brush.horizontalGradient(
    colors = listOf(SangamGoldDeep, SangamGold, SangamGoldBright, SangamGold, SangamGoldDeep)
)

internal val SangamSindooriBtnBrush = Brush.linearGradient(
    colors = listOf(SangamMaroonPrimary, SangamSindooriRed, SangamBhagwaOrange)
)

internal val SangamStoryVipBorderBrush = Brush.linearGradient(
    colors = listOf(SangamGold, Color(0xFFF97316), SangamMaroonPrimary, SangamGoldChampagne)
)

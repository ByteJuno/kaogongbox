package com.kaogongbox.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object BoxColors {
    val CreamBg = Color(0xFFFBF9F6)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SoftSurface = Color(0xFFF5F1EB)
    val InkPrimary = Color(0xFF262A36)
    val InkSecondary = Color(0xFF6B7280)
    val InkMuted = Color(0xFF9CA3AF)
    val HairlineBorder = Color(0xFFE7E2DA)

    // Macaron Percent Tile (soft blush pink)
    val PercentBg = Color(0xFFFFF2F1)
    val PercentBorder = Color(0xFFE3989B)
    val PercentText = Color(0xFF9B3B3B)

    // Macaron Fraction Tile (soft lavender)
    val FractionBg = Color(0xFFEFEFFF)
    val FractionBorder = Color(0xFF9B9DE0)
    val FractionText = Color(0xFF283566)

    // Interaction states
    val SelectedBorder = Color(0xFF2F3A4C)
    val ErrorBg = Color(0xFFFFE4E6)
    val ErrorBorder = Color(0xFFE11D48)
    val SuccessBg = Color(0xFFECFDF5)
    val SuccessBorder = Color(0xFF10B981)
    val SuccessText = Color(0xFF047857)
    val HintBg = Color(0xFFFFFBEB)
    val HintBorder = Color(0xFFD97706)
    val HintText = Color(0xFFB45309)

    // Hub accents
    val AccentIndigo = Color(0xFF5B5FC7)
    val AccentIndigoSoft = Color(0xFFEEF0FF)
    val AccentRoseSoft = Color(0xFFFFECEE)
    val AccentRoseText = Color(0xFFC2415C)

    // Check-in heatmap (sage / mint Macaron palette)
    val HeatEmpty = Color(0xFFF1ECE4)
    val HeatFuture = Color(0xFFF7F4EE)
    val HeatL1 = Color(0xFFCDEEE0)
    val HeatL2 = Color(0xFF86D9B7)
    val HeatL3 = Color(0xFF3BB787)
    val HeatL4 = Color(0xFF168A62)
}

private val BoxColorScheme = lightColorScheme(
    primary = BoxColors.AccentIndigo,
    onPrimary = Color.White,
    secondary = BoxColors.PercentBorder,
    background = BoxColors.CreamBg,
    onBackground = BoxColors.InkPrimary,
    surface = BoxColors.SurfaceWhite,
    onSurface = BoxColors.InkPrimary,
    outline = BoxColors.HairlineBorder
)

@Composable
fun KaoGongBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BoxColorScheme,
        typography = Typography(),
        content = content
    )
}

package cz.kuclab.hertzchat.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import cz.kuclab.hertzchat.R

/**
 * Single geometric font family with strictly three weights (Normal, Medium, SemiBold)
 * and the exact DESIGN.md size scale: 13, 15, 17, 20, 28, 36 sp.
 */
private val GerinFont = FontFamily(
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
)

private fun hertzText(
    size: Float,
    lineHeight: Float,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = 0.sp,
): TextStyle = TextStyle(
    fontFamily = GerinFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing,
)

val HertzTypography = Typography(
    displayLarge = hertzText(36f, 40f, FontWeight.SemiBold, (-0.5).sp),
    displayMedium = hertzText(36f, 40f, FontWeight.SemiBold, (-0.5).sp),
    displaySmall = hertzText(28f, 32f, FontWeight.SemiBold, (-0.35).sp),
    headlineLarge = hertzText(28f, 32f, FontWeight.SemiBold, (-0.35).sp),
    headlineMedium = hertzText(28f, 32f, FontWeight.SemiBold, (-0.3).sp),
    headlineSmall = hertzText(20f, 24f, FontWeight.SemiBold, (-0.2).sp),
    titleLarge = hertzText(20f, 24f, FontWeight.SemiBold, (-0.2).sp),
    titleMedium = hertzText(17f, 20f, FontWeight.SemiBold, (-0.15).sp),
    titleSmall = hertzText(15f, 20f, FontWeight.Medium),
    bodyLarge = hertzText(15f, 22.5f, FontWeight.Normal),
    bodyMedium = hertzText(15f, 22.5f, FontWeight.Normal),
    bodySmall = hertzText(13f, 19.5f, FontWeight.Normal),
    labelLarge = hertzText(15f, 20f, FontWeight.Medium),
    labelMedium = hertzText(13f, 17f, FontWeight.Medium),
    labelSmall = hertzText(13f, 17f, FontWeight.Medium),
)

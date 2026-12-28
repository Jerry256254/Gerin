package cz.kuclab.hertzchat.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import cz.kuclab.hertzchat.R

/** One geometric typeface for the whole app. Sora stays razor-sharp in compact dark glass. */
private val GerinFont = FontFamily(
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
    Font(R.font.sora, FontWeight.Bold),
)

/** One tight precision type scale for every screen; individual screens do not invent sizes. */
private fun hertzText(
    size: Int,
    lineHeight: Int,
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
    displayLarge = hertzText(48, 54, FontWeight.SemiBold, (-0.75).sp),
    displayMedium = hertzText(38, 44, FontWeight.SemiBold, (-0.5).sp),
    displaySmall = hertzText(30, 36, FontWeight.SemiBold, (-0.4).sp),
    headlineLarge = hertzText(28, 34, FontWeight.SemiBold, (-0.35).sp),
    headlineMedium = hertzText(24, 30, FontWeight.SemiBold, (-0.3).sp),
    headlineSmall = hertzText(21, 27, FontWeight.SemiBold, (-0.25).sp),
    titleLarge = hertzText(19, 24, FontWeight.SemiBold, (-0.2).sp),
    titleMedium = hertzText(15, 20, FontWeight.SemiBold, (-0.15).sp),
    titleSmall = hertzText(14, 18, FontWeight.SemiBold, (-0.1).sp),
    bodyLarge = hertzText(15, 21, FontWeight.Normal, 0.sp),
    bodyMedium = hertzText(14, 19, FontWeight.Normal, 0.sp),
    bodySmall = hertzText(12, 16, FontWeight.Normal, 0.05.sp),
    labelLarge = hertzText(14, 18, FontWeight.SemiBold, (-0.05).sp),
    labelMedium = hertzText(12, 15, FontWeight.Medium, 0.05.sp),
    labelSmall = hertzText(11, 14, FontWeight.Medium, 0.1.sp),
)

package cz.kuclab.hertzchat.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cz.kuclab.hertzchat.R

/** One face for the whole app. Sora stays readable at small sizes and has a clear voice. */
private val GerinFont = FontFamily(
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
)

/** One type scale for every screen; individual screens do not invent sizes. */
private fun hertzText(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    fontFamily = GerinFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

val HertzTypography = Typography(
    displayLarge = hertzText(57, 64),
    displayMedium = hertzText(45, 52),
    displaySmall = hertzText(36, 44),
    headlineLarge = hertzText(32, 40),
    headlineMedium = hertzText(28, 36),
    headlineSmall = hertzText(24, 32),
    titleLarge = hertzText(22, 28, FontWeight.SemiBold),
    titleMedium = hertzText(16, 24, FontWeight.Medium),
    titleSmall = hertzText(14, 20, FontWeight.Medium),
    bodyLarge = hertzText(16, 22),
    bodyMedium = hertzText(14, 20),
    bodySmall = hertzText(12, 16),
    labelLarge = hertzText(14, 20, FontWeight.Medium),
    labelMedium = hertzText(12, 16, FontWeight.Medium),
    labelSmall = hertzText(12, 16, FontWeight.Medium),
)

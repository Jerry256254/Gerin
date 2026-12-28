package cz.kuclab.hertzchat.ui.theme

import kotlin.math.pow

/**
 * Pure OLED #000000 black base, 100%-saturation pure red accent (#EE0000),
 * frosted translucent glass tokens, and dedicated non-competing status colors.
 */
object GerinPalette {
    /** True OLED black background. */
    const val Background: Long = 0xFF000000
    const val SurfaceLowest: Long = 0xFF000000
    const val SurfaceLow: Long = 0xFF08080A
    const val SurfaceContainer: Long = 0xFF101012
    const val SurfaceHigh: Long = 0xFF161619
    const val SurfaceHighest: Long = 0xFF1B1B1F
    const val SurfaceVariant: Long = 0xFF121215
    const val Text: Long = 0xFFF5F5F7
    const val TextSecondary: Long = 0xFFA1A1AA
    const val Outline: Long = 0xFF71717A
    const val Border: Long = 0x26FFFFFF

    /** Pure 0-degree 100%-saturation contrast red (4.52:1 with #FFFFFF, 4.64:1 vs #000000). */
    const val Primary: Long = 0xFFEE0000
    /** Accessible pure 0-degree luminous red for text/links (>= 4.7:1 on every dark surface). */
    const val PrimaryText: Long = 0xFFFF3F3F
    const val OnPrimary: Long = 0xFFFFFFFF
    const val PrimaryContainer: Long = 0xFF260404
    const val OnPrimaryContainer: Long = 0xFFFFECEC
    const val BorderAccent: Long = 0x73EE0000

    /** Dedicated status colors. */
    const val Success: Long = 0xFF22C55E
    const val Warning: Long = 0xFFF59E0B
    const val Info: Long = 0xFF38BDF8
    const val Error: Long = 0xFFFF4545
    const val OnError: Long = 0xFF140000
    const val ErrorContainer: Long = 0xFF2C0D0D
    const val OnErrorContainer: Long = 0xFFFECACA

    const val Scrim: Long = 0xFF000000
    const val OnScrim: Long = 0xFFFFFFFF
    const val Mark: Long = 0x44EE0000
}

internal fun relativeLuminance(argb: Long): Double {
    fun channel(value: Long): Double {
        val srgb = value.toDouble() / 255.0
        return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }
    val red = channel((argb ushr 16) and 0xFF)
    val green = channel((argb ushr 8) and 0xFF)
    val blue = channel(argb and 0xFF)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

internal fun contrastRatio(first: Long, second: Long): Double {
    val a = relativeLuminance(first)
    val b = relativeLuminance(second)
    return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
}

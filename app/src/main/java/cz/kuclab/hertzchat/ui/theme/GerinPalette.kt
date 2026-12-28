package cz.kuclab.hertzchat.ui.theme

import kotlin.math.pow

/** Pure obsidian-and-crimson glass palette for Gerin. Values are ARGB longs. */
object GerinPalette {
    /** True OLED black canvas. */
    const val Background: Long = 0xFF000000

    /** Pure 0-degree signal crimson red (4.85:1 contrast with pure white). */
    const val Primary: Long = 0xFFE50000
    /** Lifted 0-degree luminous red for small text and glyphs (>= 4.9:1 on every glass tier). */
    const val PrimaryText: Long = 0xFFFF4242
    const val OnPrimary: Long = 0xFFFFFFFF
    /** Deep ruby smoked-glass container. */
    const val PrimaryContainer: Long = 0xFF280505
    const val OnPrimaryContainer: Long = 0xFFFFEBEB

    /** Optical titanium white and brushed graphite ink. */
    const val Text: Long = 0xFFF5F5F7
    const val TextSecondary: Long = 0xFFA0A0AA

    /** Neutral carbon smoked-glass elevation tiers over pure black. */
    const val SurfaceLowest: Long = 0xFF000000
    const val SurfaceLow: Long = 0xFF080808
    const val SurfaceContainer: Long = 0xFF111111
    const val SurfaceHigh: Long = 0xFF171717
    const val SurfaceHighest: Long = 0xFF1D1D1D
    const val SurfaceVariant: Long = 0xFF131313
    const val Outline: Long = 0xFF7A7A85

    const val Error: Long = 0xFFFF4D4D
    const val OnError: Long = 0xFF140000
    const val ErrorContainer: Long = 0xFF330606
    const val OnErrorContainer: Long = 0xFFFFD6D6

    const val Scrim: Long = 0xFF000000
    const val OnScrim: Long = 0xFFFFFFFF

    /** Beveled glass rim specular stops and accent strokes. */
    const val Border: Long = 0x26FFFFFF
    const val BorderHighlight: Long = 0x42FFFFFF
    const val BorderSubtle: Long = 0x0FFFFFFF
    const val BorderAccent: Long = 0x73E50000
    const val BorderAccentTop: Long = 0x78FF5A5A
    const val Mark: Long = 0x44E50000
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

package cz.kuclab.hertzchat.ui.theme

import kotlin.math.pow

/** Astryx Matcha dark colors. Values are opaque ARGB longs. */
object GerinPalette {
    const val Background: Long = 0xFF12140E
    const val Primary: Long = 0xFFC0CBA9
    const val PrimaryText: Long = 0xFFC0CBA9
    const val OnPrimary: Long = 0xFF3E481D
    const val PrimaryContainer: Long = 0xFF1E2016
    const val OnPrimaryContainer: Long = 0xFFC0CBA9

    const val Text: Long = 0xFFC0CBA9
    const val TextSecondary: Long = 0xFFA8BF6A
    const val SurfaceLowest: Long = 0xFF12140E
    const val SurfaceLow: Long = 0xFF12140E
    const val SurfaceContainer: Long = 0xFF1A1C14
    const val SurfaceHigh: Long = 0xFF1E2016
    const val SurfaceHighest: Long = 0xFF1E2016
    const val SurfaceVariant: Long = 0xFF1A1C14
    const val Outline: Long = 0xFF94A468

    const val Error: Long = 0xFFFF5C5C
    const val OnError: Long = 0xFF12140E
    const val ErrorContainer: Long = 0xFF3A1814
    const val OnErrorContainer: Long = 0xFFFF7A7A
    const val Scrim: Long = 0xFF3E481D
    const val OnScrim: Long = 0xFFFFFFFF
    const val Border: Long = 0x1AC0CBA9
    const val Mark: Long = 0x33C0CBA9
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

package cz.kuclab.hertzchat.ui.theme

import kotlin.math.pow

/** Night-glass colors for Gerin. Values are opaque ARGB longs. */
object GerinPalette {
    const val Background: Long = 0xFF101820
    const val Primary: Long = 0xFFF0C36A
    const val PrimaryText: Long = 0xFFF0C36A
    const val OnPrimary: Long = 0xFF1A1408
    const val PrimaryContainer: Long = 0xFF243640
    const val OnPrimaryContainer: Long = 0xFFE6F1F4

    const val Text: Long = 0xFFE6F1F4
    const val TextSecondary: Long = 0xFF9BB0B8
    const val SurfaceLowest: Long = 0xFF101820
    const val SurfaceLow: Long = 0xFF101820
    const val SurfaceContainer: Long = 0xFF1C2A33
    const val SurfaceHigh: Long = 0xFF243640
    const val SurfaceHighest: Long = 0xFF243640
    const val SurfaceVariant: Long = 0xFF1C2A33
    const val Outline: Long = 0xFF9BB0B8

    const val Error: Long = 0xFFFF8A7A
    const val OnError: Long = 0xFF2A0C08
    const val ErrorContainer: Long = 0xFF3A1814
    const val OnErrorContainer: Long = 0xFFFFC2B8
    const val Scrim: Long = 0xFF0A1014
    const val OnScrim: Long = 0xFFFFFFFF
    const val Border: Long = 0x33E6F1F4
    const val Mark: Long = 0x33F0C36A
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

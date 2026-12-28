package cz.kuclab.hertzchat.ui.theme

import kotlin.math.pow

/**
 * Neutral dark base + single pure-red accent + dedicated status colors
 * conforming strictly to DESIGN.md.
 */
object GerinPalette {
    /** Neutral base (background, surfaces, text, border). */
    const val Background: Long = 0xFF000000
    const val SurfaceLowest: Long = 0xFF000000
    const val SurfaceLow: Long = 0xFF0C0C0E
    const val SurfaceContainer: Long = 0xFF141416
    const val SurfaceHigh: Long = 0xFF1C1C1F
    const val SurfaceHighest: Long = 0xFF222226
    const val SurfaceVariant: Long = 0xFF18181B
    const val Text: Long = 0xFFF5F5F7
    const val TextSecondary: Long = 0xFFA1A1AA
    const val Outline: Long = 0xFF71717A
    const val Border: Long = 0xFF2A2A2E

    /** Single accent color: used only for primary buttons, links, and active states. */
    const val Primary: Long = 0xFFE50000
    /** Accessible lifted 0-degree red for links and active text (>= 4.7:1 on every surface). */
    const val PrimaryText: Long = 0xFFFF4747
    const val OnPrimary: Long = 0xFFFFFFFF
    const val PrimaryContainer: Long = 0xFF260909
    const val OnPrimaryContainer: Long = 0xFFFFECEC
    const val BorderAccent: Long = 0xFF5C1515

    /** Dedicated status colors that do not compete with the primary accent. */
    const val Success: Long = 0xFF22C55E
    const val Warning: Long = 0xFFF59E0B
    const val Info: Long = 0xFF38BDF8
    const val Error: Long = 0xFFEF4444
    const val OnError: Long = 0xFF140000
    const val ErrorContainer: Long = 0xFF2B1111
    const val OnErrorContainer: Long = 0xFFFECACA

    const val Scrim: Long = 0xFF000000
    const val OnScrim: Long = 0xFFFFFFFF
    const val Mark: Long = 0x40E50000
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

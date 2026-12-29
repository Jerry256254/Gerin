package cz.kuclab.hertzchat.locale

import java.util.Locale

/** "system" means "no override - follow the device locale" (falls back to Czech if the device locale isn't one of these). */
const val LANGUAGE_SYSTEM = "system"

/** Canonical language codes supported jointly by web, Android app, Gerin responses and TinyASR dictation. */
val ACCOUNT_LANGUAGE_CODES: Set<String> = linkedSetOf("cs", "en", "de", "es", "fr", "uk", "ru")

/** Null nativeName marks the system entry, whose label comes from localized resources. */
data class AppLanguage(val code: String, val nativeName: String?)

val SUPPORTED_LANGUAGES = listOf(
    AppLanguage(LANGUAGE_SYSTEM, null),
    AppLanguage("cs", "Čeština"),
    AppLanguage("en", "English"),
    AppLanguage("de", "Deutsch"),
    AppLanguage("es", "Español"),
    AppLanguage("fr", "Français"),
    AppLanguage("uk", "Українська"),
    AppLanguage("ru", "Русский"),
)

/** Returns a supported canonical account language code, or null when unsupported/blank. */
fun normalizeAccountLanguage(code: String?): String? =
    code?.trim()?.lowercase(Locale.ROOT)?.takeIf { it in ACCOUNT_LANGUAGE_CODES }

/**
 * Resolves the concrete supported language code for account migration and dictation:
 * prefers an explicit stored code, then the device locale if supported, then Czech ("cs").
 */
fun resolveEffectiveAccountLanguage(
    storedCode: String?,
    deviceLanguage: String = Locale.getDefault().language,
): String {
    normalizeAccountLanguage(storedCode)?.let { return it }
    normalizeAccountLanguage(deviceLanguage)?.let { return it }
    return "cs"
}

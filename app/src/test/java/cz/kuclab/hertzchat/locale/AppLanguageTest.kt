package cz.kuclab.hertzchat.locale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {
    @Test
    fun `system label is delegated to localized resources`() {
        val system = SUPPORTED_LANGUAGES.first { it.code == LANGUAGE_SYSTEM }

        assertNull(system.nativeName)
        assertEquals(LANGUAGE_SYSTEM, SUPPORTED_LANGUAGES.first().code)
    }

    @Test
    fun `real languages keep unique codes and native names`() {
        val languages = SUPPORTED_LANGUAGES.filter { it.code != LANGUAGE_SYSTEM }

        assertEquals(languages.size, languages.map { it.code }.distinct().size)
        assertTrue(languages.all { !it.nativeName.isNullOrBlank() })
        assertTrue(languages.none { it.nativeName!!.contains(" / ") })
    }

    @Test
    fun `account language normalization accepts only the 7 shared codes`() {
        assertEquals(setOf("cs", "en", "de", "es", "fr", "uk", "ru"), ACCOUNT_LANGUAGE_CODES)
        assertEquals("cs", normalizeAccountLanguage("cs"))
        assertEquals("en", normalizeAccountLanguage(" EN "))
        assertEquals("uk", normalizeAccountLanguage("uk"))
        assertEquals("de", normalizeAccountLanguage("De"))
        assertNull(normalizeAccountLanguage(null))
        assertNull(normalizeAccountLanguage(""))
        assertNull(normalizeAccountLanguage(LANGUAGE_SYSTEM))
        assertNull(normalizeAccountLanguage("pl"))
        assertNull(normalizeAccountLanguage("uk-UA"))
    }

    @Test
    fun `effective account language resolves explicit setting or system fallback`() {
        assertEquals("fr", resolveEffectiveAccountLanguage("fr", "cs"))
        assertEquals("cs", resolveEffectiveAccountLanguage(LANGUAGE_SYSTEM, "cs"))
        assertEquals("uk", resolveEffectiveAccountLanguage(null, "uk"))
        assertEquals("cs", resolveEffectiveAccountLanguage(null, "ja"))
    }
}

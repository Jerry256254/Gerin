package cz.kuclab.hertzchat.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrDictationTest {

    @Test
    fun `pack catalog maps all 7 account languages to the exact web packs`() {
        assertEquals("https://heygerin.com/app/tinyasr/", TinyAsrPackCatalog.BASE_URL)
        assertEquals("silero_vad.onnx", TinyAsrPackCatalog.VAD_FILE)
        assertEquals(16_000, TinyAsrPackCatalog.SAMPLE_RATE_HZ)

        assertEquals("pl-cs-sk.tzf", TinyAsrPackCatalog.packFileForLanguage("cs"))
        assertEquals("en-ru-uk.tzf", TinyAsrPackCatalog.packFileForLanguage("en"))
        assertEquals("en-ru-uk.tzf", TinyAsrPackCatalog.packFileForLanguage("ru"))
        assertEquals("en-ru-uk.tzf", TinyAsrPackCatalog.packFileForLanguage("uk"))
        assertEquals("fr-de.tzf", TinyAsrPackCatalog.packFileForLanguage("de"))
        assertEquals("fr-de.tzf", TinyAsrPackCatalog.packFileForLanguage("fr"))
        assertEquals("en-es-it-pt.tzf", TinyAsrPackCatalog.packFileForLanguage("es"))

        val csSpec = TinyAsrPackCatalog.specForLanguage("cs")
        assertEquals("cs", csSpec.languageCode)
        assertEquals("https://heygerin.com/app/tinyasr/pl-cs-sk.tzf", csSpec.packUrl)
        assertEquals("https://heygerin.com/app/tinyasr/silero_vad.onnx", csSpec.vadUrl)
    }

    @Test
    fun `streaming reducer applies partial, commit, replace and eou events`() {
        var state = TinyAsrTranscriptState()

        val partialJson = """
            [
              {"type":"partial","open":[{"text":"Ahoj","start":0.10,"end":0.40}],"tail":[{"text":"Gerine","start":0.42,"end":0.75}]}
            ]
        """.trimIndent()
        state = reduceTinyAsrTranscript(state, parseTinyAsrEvents(partialJson))
        assertEquals("", state.committedText())
        assertEquals("Ahoj Gerine", state.partialText())
        assertEquals("Ahoj Gerine", state.fullText())

        val commitJson = """
            [
              {"type":"commit","words":[{"text":"Ahoj","start":0.10,"end":0.40},{"text":"Gerine,","start":0.42,"end":0.75}]},
              {"type":"eou","at":1.20,"p":0.930},
              {"type":"partial","open":[{"text":"jak","start":1.30,"end":1.50}],"tail":[{"text":"se","start":1.52,"end":1.70}]}
            ]
        """.trimIndent()
        state = reduceTinyAsrTranscript(state, parseTinyAsrEvents(commitJson))
        assertEquals("Ahoj Gerine,", state.committedText())
        assertEquals("jak se", state.partialText())
        assertEquals("Ahoj Gerine, jak se", state.fullText())

        val finishReplaceJson = """
            [
              {"type":"replace","words":[
                {"text":"Ahoj","start":0.10,"end":0.40},
                {"text":"Gerine,","start":0.42,"end":0.75},
                {"text":"jak","start":1.30,"end":1.50},
                {"text":"se","start":1.52,"end":1.70},
                {"text":"máš","start":1.72,"end":2.00},
                {"text":"?","start":2.00,"end":2.05,"join":true}
              ]}
            ]
        """.trimIndent()
        state = reduceTinyAsrTranscript(state, parseTinyAsrEvents(finishReplaceJson))
        assertEquals("Ahoj Gerine, jak se máš?", state.committedText())
        assertEquals("", state.partialText())
        assertEquals("Ahoj Gerine, jak se máš?", state.fullText())
    }

    @Test
    fun `parser preserves Cyrillic and join flag and ignores malformed input`() {
        val events = parseTinyAsrEvents(
            """[{"type":"commit","words":[{"text":"Привіт","start":0.0,"end":0.5},{"text":"!","start":0.5,"end":0.6,"join":true}]}]""",
        )
        val reduced = reduceTinyAsrTranscript(TinyAsrTranscriptState(), events)
        assertEquals("Привіт!", reduced.fullText())

        assertTrue(parseTinyAsrEvents("").isEmpty())
        assertTrue(parseTinyAsrEvents("not-json").isEmpty())
    }

    @Test
    fun `composeDictatedDraft merges transcript with existing composer text cleanly`() {
        assertEquals("Nová zpráva", composeDictatedDraft("", "Nová zpráva"))
        assertEquals("Ahoj světe", composeDictatedDraft("Ahoj", "světe"))
        assertEquals("Ahoj světe", composeDictatedDraft("Ahoj ", "světe"))
        assertEquals("Ahoj", composeDictatedDraft("Ahoj", "   "))
    }
}

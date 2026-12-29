package org.futo.voiceinput.shared.kirinki

import ai.feanorlabs.kirinki.Core12Language
import org.junit.Assert.*
import org.junit.Test

class KirinkiBackendTest {
    @Test fun frenchSwitzerlandUsesFrench() {
        assertEquals(Core12Language.FR, KirinkiBackend.selectLanguage(listOf("fr-CH")))
    }
    @Test fun frenchFranceAndSwitzerlandAreSameLanguage() {
        assertEquals(Core12Language.FR, KirinkiBackend.selectLanguage(listOf("fr-FR", "fr-CH")))
    }
    @Test fun multipleLanguagesUseAutomaticDetection() {
        assertNull(KirinkiBackend.selectLanguage(listOf("fr-CH", "en-US")))
    }
    @Test fun unsupportedLanguageUsesAutoInsteadOfInvalidPrompt() {
        assertNull(KirinkiBackend.selectLanguage(listOf("nl-NL")))
        assertFalse(KirinkiBackend.supportsLanguage("nl-NL"))
        assertTrue(KirinkiBackend.supportsLanguage("fr-CH"))
    }
    @Test fun noLanguageUsesAutomaticDetection() {
        assertNull(KirinkiBackend.selectLanguage(emptyList()))
    }
}

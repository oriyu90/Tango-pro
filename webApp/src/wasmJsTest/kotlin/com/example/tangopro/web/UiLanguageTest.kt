package com.example.tangopro.web

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UiLanguageTest {
    @Test
    fun browserLanguagesPickFirstSupported() {
        assertEquals(UiLanguage.EN, UiLanguage.fromBrowserLanguages("en-US,ja"))
        assertEquals(UiLanguage.ZH, UiLanguage.fromBrowserLanguages("zh-TW,en"))
        assertEquals(UiLanguage.FR, UiLanguage.fromBrowserLanguages("de,fr-FR"))
        assertEquals(UiLanguage.PT, UiLanguage.fromBrowserLanguages("pt-BR"))
        assertEquals(UiLanguage.JA, UiLanguage.fromBrowserLanguages("de,ko"))
        assertEquals(UiLanguage.JA, UiLanguage.fromBrowserLanguages(""))
    }

    @Test
    fun everyLanguageHasCoreStrings() {
        UiLanguage.entries.forEach { language ->
            val s = uiStrings(language)
            assertTrue(s.startStudy.isNotBlank(), language.code)
            assertTrue(s.recentMistakes.isNotBlank(), language.code)
            assertTrue(s.timeLimit.isNotBlank(), language.code)
            assertTrue(s.roundLabel(2).isNotBlank(), language.code)
            assertTrue(s.filterLabelFor("weak").isNotBlank(), language.code)
            assertTrue(s.studyLanguageName("fr").isNotBlank(), language.code)
        }
    }

    @Test
    fun errorCodesLocalize() {
        UiLanguage.entries.forEach { language ->
            val text = localizedErrorText(language, WebError("no-valid-words"))
            assertTrue(text.isNotBlank() && text != "no-valid-words", language.code)
        }
        assertEquals("No valid words found. Check columns 1 and 2.",
            localizedErrorText(UiLanguage.EN, "no-valid-words"))
        // Unknown errors pass through unchanged.
        assertEquals("HTTP 404", localizedErrorText(UiLanguage.EN, "HTTP 404"))
    }

    @Test
    fun timeLimitOptionsIncludeNone() {
        assertTrue(0 in TIME_LIMIT_OPTIONS)
        assertTrue(TIME_LIMIT_OPTIONS.all { it == 0 || it in 5..60 })
    }
}

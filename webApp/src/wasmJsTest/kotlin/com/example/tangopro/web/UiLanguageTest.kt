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
    fun timeLimitOptionsIncludeNone() {
        assertTrue(0 in TIME_LIMIT_OPTIONS)
        assertTrue(TIME_LIMIT_OPTIONS.all { it == 0 || it in 5..60 })
    }
}

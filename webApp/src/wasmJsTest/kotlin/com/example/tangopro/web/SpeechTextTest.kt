package com.example.tangopro.web

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeechTextTest {
    @Test
    fun tildePlaceholdersAreNotReadAloud() {
        assertEquals("too for", speechText("too ～ for"))
        assertEquals("fall back on", speechText("fall back on ～"))
        assertEquals("so that", speechText("so ～ that ～"))
        assertEquals("talk into doing", speechText("talk～into doing"))
        assertEquals("について聞く", speechText("～について聞く"))
        assertEquals("に をさせる", speechText("～に～をさせる"))
        assertEquals("時", speechText("〜時"))
        assertEquals("を考慮すると", speechText("~を考慮すると"))
    }

    @Test
    fun ordinaryTextIsUnchanged() {
        assertEquals("take care of", speechText("take care of"))
        assertEquals("世話をする", speechText("世話をする"))
        assertEquals("Hello, this is a speech test.", speechText("Hello, this is a speech test."))
    }

    @Test
    fun tildeOnlyTextBecomesBlank() {
        assertEquals("", speechText("～"))
        assertEquals("", speechText(" 〜 "))
    }
}

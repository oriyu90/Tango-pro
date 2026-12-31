package com.example.tangopro

import com.example.tangopro.csv.CsvCodec
import com.example.tangopro.csv.CsvDecoder
import com.example.tangopro.domain.AnswerNormalizer
import com.example.tangopro.domain.BundledGroupCatalog
import com.example.tangopro.domain.StudyLanguage
import com.example.tangopro.domain.StudyProgress
import com.example.tangopro.domain.StudyRound
import com.example.tangopro.domain.WordTags
import com.example.tangopro.model.WordRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedCoreTest {
    @Test
    fun progressAndRoundMatchV210() {
        val vague = word(1, true)
        val review = word(1, false)
        assertTrue(StudyProgress.isVague(vague))
        assertTrue(StudyProgress.needsReview(review))
        assertFalse(StudyProgress.isLearned(review))
        assertEquals(2, StudyRound.current(listOf(vague, review)))
    }

    @Test
    fun answerNormalizationUsesNfkc() {
        assertTrue(AnswerNormalizer.matches(" ＡＰＰＬＥ ", "apple"))
        assertFalse(AnswerNormalizer.matches("apple", "apples"))
    }

    @Test
    fun csvIsIncrementalAndStrictAtFinish() {
        val decoder = CsvDecoder()
        decoder.feed("\uFEFF\"day in,")
        decoder.feed(" day out\",毎日\r")
        decoder.feed("\nword,意味")
        assertEquals(listOf(listOf("day in, day out", "毎日"), listOf("word", "意味")), decoder.finish())
        assertFailsWith<IllegalArgumentException> { CsvCodec.parse("word,\"unfinished") }
    }

    @Test
    fun csvAcceptsOneHundredThousandAndRejectsTheNextRecord() {
        val atLimit = buildString {
            repeat(100_000) { append("word,").append(it).append('\n') }
        }
        assertEquals(100_000, CsvCodec.parse(atLimit, maxRecords = 100_000).size)
        assertFailsWith<IllegalArgumentException> {
            CsvCodec.parse(atLimit + "overflow,100001\n", maxRecords = 100_000)
        }
    }

    @Test
    fun slashSeparatedTagsParseAndMatch() {
        assertEquals(listOf("名詞", "形容詞"), WordTags.parse("名詞/形容詞"))
        assertEquals(listOf("名詞", "形容詞"), WordTags.parse(" 名詞 / 形容詞 /名詞/ "))
        assertEquals(emptyList(), WordTags.parse(" / "))
        assertTrue(WordTags.matches("名詞/形容詞", "名詞"))
        assertTrue(WordTags.matches("名詞/形容詞", "形容詞"))
        assertFalse(WordTags.matches("名詞/形容詞", "動詞"))
        assertTrue(WordTags.matches("Noun/Verb", "noun"))
        assertTrue(WordTags.matches("名詞", "すべて"))
        assertEquals(
            listOf("名詞", "動詞", "形容詞"),
            WordTags.allTags(listOf("名詞/動詞", "形容詞", "名詞", "")),
        )
    }

    @Test
    fun bundledCatalogLanguagesAllHaveSpeechTags() {
        // A catalog language typo would silently fall back to English in
        // StudyLanguage.fromCode, so every standard deck must resolve to
        // its own speech tag (Portuguese decks included).
        assertEquals("pt-BR", StudyLanguage.fromCode("pt").speechTag)
        assertEquals("fr-FR", StudyLanguage.fromCode("fr").speechTag)
        assertEquals("zh-CN", StudyLanguage.fromCode("zh").speechTag)
        assertEquals("en-US", StudyLanguage.fromCode("en").speechTag)
        for (spec in BundledGroupCatalog.all) {
            assertTrue(spec.language in StudyLanguage.supportedCodes, spec.id)
            assertEquals(spec.language, StudyLanguage.fromCode(spec.language).code, spec.id)
            assertTrue(StudyLanguage.fromCode(spec.language).speechTag != null, spec.id)
        }
        // 2026-12-31 English replacement: nine new combined books
        // are offered; the sixteen old books are legacy-only.
        val english = BundledGroupCatalog.all.filter { it.language == "en" }
        assertEquals(25, english.size)
        assertEquals(9, english.count { !it.isLegacy })
        assertEquals(16, english.count { it.isLegacy })
        assertTrue(english.filter { it.isLegacy }.all { it.displayName.endsWith("（旧）") })
        assertTrue(english.filter { it.isLegacy }.all { it.legacyNames.size == 1 })
        assertEquals(
            listOf(
                "Lv.1中学入門英単熟語", "Lv.2中学初級英単熟語", "Lv.3中学中級英単熟語",
                "Lv.4中学上級英単熟語", "Lv.5高校入門英単熟語", "Lv.6高校初級英単熟語",
                "Lv.7高校中級英単熟語", "Lv.8高校上級英単熟語", "Lv.9発展英単熟語",
            ),
            english.filter { !it.isLegacy }.map { it.displayName },
        )
        // 2027-01-01 rename (英 inserted only): old names stay in
        // legacyNames so
        // already-imported books are recognised and renamed.
        assertEquals(
            listOf(
                "Lv.1中学入門単熟語", "Lv.2中学初級単熟語", "Lv.3中学中級単熟語",
                "Lv.4中学上級単熟語", "Lv.5高校入門単熟語", "Lv.6高校初級単熟語",
                "Lv.7高校中級単熟語", "Lv.8高校上級単熟語", "Lv.9発展単熟語",
            ),
            english.filter { !it.isLegacy }.map { it.legacyNames.single() },
        )
        assertTrue(english.filter { !it.isLegacy }.all { it.renameImported })
        // 2027-01-01 content replacement: same ids/names, the nine
        // English books are contentVersion 2, everything else 1.
        assertTrue(english.filter { !it.isLegacy }.all { it.contentVersion == 2 })
        assertTrue(
            BundledGroupCatalog.all.filter { it.language != "en" || it.isLegacy }
                .all { it.contentVersion == 1 }
        )
        val portuguese = BundledGroupCatalog.all.filter { it.language == "pt" }
        assertEquals(
            listOf("ポルトガル語入門単語", "ポルトガル語初級単語", "ポルトガル語中級単語"),
            portuguese.map { it.displayName },
        )
    }

    private fun word(count: Int, correct: Boolean) = WordRecord(
        term = "term",
        meaning = "意味",
        studyCount = count,
        isCorrectLast = correct,
    )
}

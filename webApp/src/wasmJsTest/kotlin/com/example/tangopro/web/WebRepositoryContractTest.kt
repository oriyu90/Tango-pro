package com.example.tangopro.web

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class WebRepositoryContractTest {
    @Test
    fun importUpdateResetAndDeleteAreConsistent() = runTest {
        val repository = WebRepository.open(":memory:")
        val groupId = repository.importCsv("契約テスト", "en", "apple,りんご,名詞,æpl\n")

        assertEquals(listOf("契約テスト"), repository.groupsDirect().map { it.name })
        val word = repository.wordsDirect(groupId).single()
        List(8) { async { repository.recordResult(word.id, correct = true) } }.awaitAll()
        assertEquals(8, repository.wordsDirect(groupId).single().studyCount)

        repository.resetProgress(groupId)
        assertEquals(0, repository.wordsDirect(groupId).single().studyCount)
        repository.deleteGroup(groupId)
        assertTrue(repository.groupsDirect().none { it.id == groupId })
    }

    @Test
    fun failedCsvImportLeavesDatabaseUnchanged() = runTest {
        val repository = WebRepository.open(":memory:")
        val before = repository.groupsDirect()
        runCatching { repository.importCsv("壊れたCSV", "en", "word,\"unfinished") }
        assertEquals(before, repository.groupsDirect())
    }

    @Test
    fun utf8CsvPreservesExtendedLatinAndMathematicalSymbols() = runTest {
        val repository = WebRepository.open(":memory:")
        val csv = buildString {
            appendLine("vanish,消える（≒ disappear）,動詞")
            appendLine("cœur,coração／ação／maçã,Français・Português")
            appendLine("Příliš,żółć／Straße,Čeština・Polski・Deutsch")
        }

        val groupId = repository.importCsv("Unicode契約テスト", "fr", csv)
        val words = repository.wordsDirect(groupId)

        assertEquals("消える（≒ disappear）", words[0].meaning)
        assertEquals("cœur", words[1].term)
        assertEquals("coração／ação／maçã", words[1].meaning)
        assertEquals("żółć／Straße", words[2].meaning)
    }

    @Test
    fun firstRunSetupSelectionAndDeclinedBooksStayDeclined() = runTest {
        val repository = WebRepository.open(":memory:")
        // Truly empty database: setup is needed, not an existing user.
        var info = repository.setupInfo()
        assertTrue(info.needsSetup)
        assertFalse(info.isExistingUser)

        repository.markSetupStarted()
        // A custom book added during setup must not turn this into an
        // "existing user" that skips setup on the next launch.
        repository.importCsv("自作", "en", "apple,りんご\n")
        info = repository.setupInfo()
        assertTrue(info.needsSetup)

        val fakeCsv: suspend (String) -> String = { "word,意味\n" }
        val selected = setOf("basic_chinese", "v2_lv1_intro_words")
        repository.completeSetup(selected, { _, _ -> }, fakeCsv)
        val names = repository.groupsDirect().map { it.name }
        assertEquals(3, names.size)
        assertTrue("自作" in names)
        assertTrue("中国語基本単語" in names)
        assertTrue("Lv.1中学入門英単語" in names)

        info = repository.setupInfo()
        assertTrue(info.setupCompleted)
        assertFalse(info.needsSetup)

        // Re-running completion is idempotent and never duplicates.
        repository.completeSetup(selected, { _, _ -> }, fakeCsv)
        assertEquals(3, repository.groupsDirect().size)
    }

    @Test
    fun existingUserNeverNeedsSetupAndSkipAllowsLaterAdd() = runTest {
        val repository = WebRepository.open(":memory:")
        // Pre-setup user: groups exist, no setup flags.
        repository.importCsv("既存", "en", "apple,りんご\n")
        var info = repository.setupInfo()
        assertTrue(info.isExistingUser)
        assertFalse(info.needsSetup)

        // Skipping setup imports nothing, and a declined book can still
        // be added later exactly once.
        val skipped = WebRepository.open(":memory:")
        skipped.skipSetup()
        assertTrue(skipped.groupsDirect().isEmpty())
        info = skipped.setupInfo()
        assertTrue(info.setupCompleted)
        assertFalse(info.needsSetup)

        val fakeCsv: suspend (String) -> String = { "word,意味\n" }
        assertTrue(skipped.addBundledGroup("basic_chinese", fakeCsv))
        assertFalse(skipped.addBundledGroup("basic_chinese", fakeCsv))
        assertEquals(listOf("中国語基本単語"), skipped.groupsDirect().map { it.name })
    }
}

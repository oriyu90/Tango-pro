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
        assertTrue("中国語入門単語" in names)
        assertTrue("Lv.1中学入門英単語" in names)

        info = repository.setupInfo()
        assertTrue(info.setupCompleted)
        assertFalse(info.needsSetup)

        // Re-running completion is idempotent and never duplicates.
        repository.completeSetup(selected, { _, _ -> }, fakeCsv)
        assertEquals(3, repository.groupsDirect().size)
    }

    @Test
    fun existingUserSeesSetupOnceForUndecidedBooksAndSkipAllowsLaterAdd() = runTest {
        val repository = WebRepository.open(":memory:")
        // Existing user with only their own book: undecided standard
        // books (including newly added catalog entries) show setup.
        val customId = repository.importCsv("既存", "en", "apple,りんご\n")
        var info = repository.setupInfo()
        assertTrue(info.isExistingUser)
        assertTrue(info.isReturningSetup)
        assertTrue(info.needsSetup)
        assertTrue("french_lv1_words" in info.pendingBundledIds)

        // Completing with only a new French book leaves the user's own
        // book untouched and does not show setup again.
        val fakeCsv: suspend (String) -> String = { "bonjour,こんにちは\n" }
        repository.completeSetup(setOf("french_lv1_words"), { _, _ -> }, fakeCsv)
        assertEquals(setOf("既存", "フランス語入門単語"), repository.groupsDirect().map { it.name }.toSet())
        assertEquals("apple", repository.wordsDirect(customId).single().term)
        info = repository.setupInfo()
        assertTrue(info.setupCompleted)
        assertFalse(info.needsSetup)
        assertTrue(info.pendingBundledIds.isEmpty())

        // Skipping imports nothing, keeps existing books, and a declined
        // book can still be added later exactly once.
        val skipped = WebRepository.open(":memory:")
        skipped.importCsv("自作のみ", "en", "apple,りんご\n")
        skipped.skipSetup()
        assertEquals(listOf("自作のみ"), skipped.groupsDirect().map { it.name })
        info = skipped.setupInfo()
        assertTrue(info.setupCompleted)
        assertFalse(info.needsSetup)

        assertTrue(skipped.addBundledGroup("basic_chinese", fakeCsv))
        assertFalse(skipped.addBundledGroup("basic_chinese", fakeCsv))
        assertEquals(
            listOf("中国語入門単語", "自作のみ"),
            skipped.groupsDirect().map { it.name }.sorted(),
        )
    }

    @Test
    fun sameNameUserBookBlocksStandardBookWithoutBeingTouched() = runTest {
        val repository = WebRepository.open(":memory:")
        val customId = repository.importCsv(
            "フランス語基本単語 Lv.1",
            "fr",
            "motpersonnel,自作の単語\n",
        )
        val customWord = repository.wordsDirect(customId).single()
        repository.recordResult(customWord.id, correct = true)

        var info = repository.setupInfo()
        assertTrue("french_lv1_words" in info.nameConflictBundledIds)
        assertFalse("french_lv1_words" in info.pendingBundledIds)

        // Even if the conflicted id is passed as selected, setup must
        // not duplicate, overwrite, rename, or reset the user's book.
        val fakeCsv: suspend (String) -> String = { "bonjour,こんにちは\n" }
        repository.completeSetup(setOf("french_lv1_words"), { _, _ -> }, fakeCsv)
        val groups = repository.groupsDirect()
        assertEquals(1, groups.size)
        assertEquals(customId, groups.single().id)
        val wordAfter = repository.wordsDirect(customId).single()
        assertEquals("motpersonnel", wordAfter.term)
        assertEquals(1, wordAfter.studyCount)
        assertTrue(wordAfter.isCorrectLast)

        info = repository.setupInfo()
        assertFalse(info.needsSetup)
    }


    @Test
    fun legacyNamedStandardBookIsNotReofferedOrDuplicated() = runTest {
        // Existing user who imported the French book under its old name
        // before the 2026-12-27 renaming: it counts as the same standard
        // book, is not pending, and is never duplicated or renamed.
        val repository = WebRepository.open(":memory:")
        val legacyId = repository.importCsv(
            "フランス語基本単語 Lv.1",
            "fr",
            "bonjour,こんにちは\n",
        )
        val word = repository.wordsDirect(legacyId).single()
        repository.recordResult(word.id, correct = true)

        var info = repository.setupInfo()
        assertFalse("french_lv1_words" in info.pendingBundledIds)
        assertTrue("french_lv1_words" in info.nameConflictBundledIds)

        val fakeCsv: suspend (String) -> String = { "salut,やあ\n" }
        assertFalse(repository.addBundledGroup("french_lv1_words", fakeCsv))
        repository.completeSetup(setOf("french_lv1_words"), { _, _ -> }, fakeCsv)
        val groups = repository.groupsDirect()
        assertEquals(1, groups.size)
        assertEquals("フランス語基本単語 Lv.1", groups.single().name)
        assertEquals(1, repository.wordsDirect(legacyId).single().studyCount)

        info = repository.setupInfo()
        assertTrue("french_lv1_words" in info.addedBundledIds)
        assertFalse(info.needsSetup)
    }

    @Test
    fun managementHidesAndShowsStandardBooksWithoutDeletingHistory() = runTest {
        val repository = WebRepository.open(":memory:")
        val fakeCsv: suspend (String) -> String = { "word,意味\n" }
        repository.completeSetup(setOf("v2_lv1_intro_words", "basic_chinese"), { _, _ -> }, fakeCsv)
        val english = repository.groupsDirect().single { it.name == "Lv.1中学入門英単語" }
        val word = repository.wordsDirect(english.id).single()
        repository.recordResult(word.id, correct = true)

        // Uncheck the English book in management: hidden, not deleted.
        repository.applyBundledVisibility(setOf("basic_chinese"), { _, _ -> }, fakeCsv)
        var info = repository.setupInfo()
        assertTrue("v2_lv1_intro_words" in info.hiddenBundledIds)
        assertEquals(setOf(english.id), info.hiddenGroupIds)
        assertTrue("v2_lv1_intro_words" in info.addedBundledIds)
        // A hidden book is decided: setup must not re-offer it.
        assertFalse("v2_lv1_intro_words" in info.pendingBundledIds)
        assertFalse(info.needsSetup)
        assertEquals(2, repository.groupsDirect().size)
        assertEquals(1, repository.wordsDirect(english.id).single().studyCount)

        // Re-checking shows the same group with its history intact,
        // and checking a not-yet-imported book imports it.
        repository.applyBundledVisibility(
            setOf("basic_chinese", "v2_lv1_intro_words", "french_lv1_words"),
            { _, _ -> }, fakeCsv,
        )
        info = repository.setupInfo()
        assertTrue(info.hiddenBundledIds.isEmpty())
        assertTrue(info.hiddenGroupIds.isEmpty())
        assertEquals(3, repository.groupsDirect().size)
        assertEquals(1, repository.wordsDirect(english.id).single().studyCount)
        assertTrue(repository.groupsDirect().any { it.name == "フランス語入門単語" })

        // Applying the same selection again is idempotent.
        repository.applyBundledVisibility(
            setOf("basic_chinese", "v2_lv1_intro_words", "french_lv1_words"),
            { _, _ -> }, fakeCsv,
        )
        assertEquals(3, repository.groupsDirect().size)
    }

    @Test
    fun managementNeverHidesSameNameUserBook() = runTest {
        // A same-name user book with no decision marker keeps
        // precedence: management must not hide, replace, or import
        // over it even when it is left unchecked.
        val repository = WebRepository.open(":memory:")
        val customId = repository.importCsv(
            "フランス語入門単語",
            "fr",
            "motpersonnel,自作の単語\n",
        )
        val fakeCsv: suspend (String) -> String = { "bonjour,こんにちは\n" }
        repository.applyBundledVisibility(emptySet(), { _, _ -> }, fakeCsv)
        val info = repository.setupInfo()
        assertTrue(info.hiddenGroupIds.isEmpty())
        assertEquals(listOf(customId), repository.groupsDirect().map { it.id })
        assertEquals("motpersonnel", repository.wordsDirect(customId).single().term)
    }

    @Test
    fun renamedImportedBookStaysRecognisedAndHideable() = runTest {
        val repository = WebRepository.open(":memory:")
        val fakeCsv: suspend (String) -> String = { "word,意味\n" }
        repository.completeSetup(setOf("v2_lv1_intro_words"), { _, _ -> }, fakeCsv)
        val imported = repository.groupsDirect().single()
        repository.updateGroup(imported.copy(name = "自分用に改名"))

        // Still the same standard book: not pending, not duplicated.
        var info = repository.setupInfo()
        assertTrue("v2_lv1_intro_words" in info.addedBundledIds)
        assertFalse(info.needsSetup)
        repository.completeSetup(setOf("v2_lv1_intro_words"), { _, _ -> }, fakeCsv)
        assertEquals(1, repository.groupsDirect().size)

        // And it can be hidden/shown from management by group id.
        repository.applyBundledVisibility(emptySet(), { _, _ -> }, fakeCsv)
        info = repository.setupInfo()
        assertEquals(setOf(imported.id), info.hiddenGroupIds)
        repository.applyBundledVisibility(setOf("v2_lv1_intro_words"), { _, _ -> }, fakeCsv)
        info = repository.setupInfo()
        assertTrue(info.hiddenGroupIds.isEmpty())
        assertEquals("自分用に改名", repository.groupsDirect().single().name)
    }
}

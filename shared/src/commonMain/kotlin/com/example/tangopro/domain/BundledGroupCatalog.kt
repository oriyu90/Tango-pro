package com.example.tangopro.domain

data class BundledGroupSpec(
    val id: String,
    val assetFileName: String,
    val displayName: String,
    val language: String,
    // Previous display names of this book. Existing users may already
    // have the book imported under an old name; presence checks must
    // treat those as the same standard book so setup never re-offers
    // or duplicates it. The imported group itself is never renamed.
    val legacyNames: List<String> = emptyList(),
    // Superseded standard book (2026-12-31 English replacement):
    // kept in the catalog so existing users keep their imported
    // book and history and can hide/show it, but never offered to
    // or imported for users who do not already have it.
    val isLegacy: Boolean = false,
    // The display name changed after users may have imported the
    // book under a legacyName; the app-imported group (identified
    // by its recorded group id) is renamed on launch, keeping its
    // history. Same-name user books are never touched.
    val renameImported: Boolean = false,
    // Content generation of the bundled CSV. When a standard
    // book's contents are replaced (same id, same display name),
    // bump this: existing users who imported the book get their
    // words reconciled to the new contents on launch, keeping
    // study history for terms that remain (including terms that
    // moved between books updated together). 1 = original.
    val contentVersion: Int = 1,
) {
    val allNames: Set<String> get() = setOf(displayName) + legacyNames

    fun isPresentIn(existingNames: Set<String>): Boolean =
        allNames.any { it in existingNames }
}

// Standard wordbook naming rule (2026-12-27, English revised
// 2027-01-01):
// - English: level-based, "Lv.<n><stage>英単熟語" (the combined
//   word/phrase books; on 2027-01-01 only 英 was inserted before
//   単熟語, stage names unchanged, old names in legacyNames).
// - Other languages: "<language name><stage>単語" where stage is one of
//   入門 / 初級 / 中級 / 上級 / 発展 (e.g. フランス語入門単語).
// Renaming a book requires keeping the old name in legacyNames.
// 2027-01-01: the nine English books' contents were replaced
// (Lv.1-8: 1,200 terms each, Lv.9: 1,846; 11,446 total) with
// ids and display names unchanged, as contentVersion 2.
// 2026-12-31: the English Lv.1-8 word/phrase books (v2_*) were
// replaced by nine combined Lv.1-9 単熟語 books (v3_en_*). The v2
// books stay as isLegacy entries named "<old name>（旧）" so
// existing users keep them (and their history) and choose in the
// update setup whether to hide them; new users are never offered
// them.
object BundledGroupCatalog {
    val all = listOf(
        BundledGroupSpec("basic_chinese", "basic_chinese_words.csv", "中国語入門単語", "zh", listOf("中国語基本単語")),
        BundledGroupSpec("v3_en_lv1_junior_intro", "en_v3_lv1_junior_intro.csv", "Lv.1中学入門英単熟語", "en", listOf("Lv.1中学入門単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv2_junior_beginner", "en_v3_lv2_junior_beginner.csv", "Lv.2中学初級英単熟語", "en", listOf("Lv.2中学初級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv3_junior_intermediate", "en_v3_lv3_junior_intermediate.csv", "Lv.3中学中級英単熟語", "en", listOf("Lv.3中学中級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv4_junior_advanced", "en_v3_lv4_junior_advanced.csv", "Lv.4中学上級英単熟語", "en", listOf("Lv.4中学上級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv5_high_intro", "en_v3_lv5_high_intro.csv", "Lv.5高校入門英単熟語", "en", listOf("Lv.5高校入門単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv6_high_beginner", "en_v3_lv6_high_beginner.csv", "Lv.6高校初級英単熟語", "en", listOf("Lv.6高校初級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv7_high_intermediate", "en_v3_lv7_high_intermediate.csv", "Lv.7高校中級英単熟語", "en", listOf("Lv.7高校中級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv8_high_advanced", "en_v3_lv8_high_advanced.csv", "Lv.8高校上級英単熟語", "en", listOf("Lv.8高校上級単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v3_en_lv9_expert", "en_v3_lv9_expert.csv", "Lv.9発展英単熟語", "en", listOf("Lv.9発展単熟語"), renameImported = true, contentVersion = 2),
        BundledGroupSpec("v2_lv1_intro_words", "lv1_intro_words.csv", "Lv.1中学入門英単語（旧）", "en", listOf("Lv.1中学入門英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv1_intro_phrases", "lv1_intro_phrases.csv", "Lv.1中学入門英熟語（旧）", "en", listOf("Lv.1中学入門英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv2_junior_beginner_words", "lv2_junior_beginner_words.csv", "Lv.2中学初級英単語（旧）", "en", listOf("Lv.2中学初級英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv2_junior_beginner_phrases", "lv2_junior_beginner_phrases.csv", "Lv.2中学初級英熟語（旧）", "en", listOf("Lv.2中学初級英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv3_junior_intermediate_words", "lv3_junior_intermediate_words.csv", "Lv.3中学中級英単語（旧）", "en", listOf("Lv.3中学中級英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv3_junior_intermediate_phrases", "lv3_junior_intermediate_phrases.csv", "Lv.3中学中級英熟語（旧）", "en", listOf("Lv.3中学中級英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv4_high_intro_words", "lv4_high_intro_words.csv", "Lv.4高校入門英単語（旧）", "en", listOf("Lv.4高校入門英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv4_high_intro_phrases", "lv4_high_intro_phrases.csv", "Lv.4高校入門英熟語（旧）", "en", listOf("Lv.4高校入門英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv5_high_beginner_words", "lv5_high_beginner_words.csv", "Lv.5高校初級英単語（旧）", "en", listOf("Lv.5高校初級英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv5_high_beginner_phrases", "lv5_high_beginner_phrases.csv", "Lv.5高校初級英熟語（旧）", "en", listOf("Lv.5高校初級英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv6_high_intermediate_words", "lv6_high_intermediate_words.csv", "Lv.6高校中級英単語（旧）", "en", listOf("Lv.6高校中級英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv6_high_intermediate_phrases", "lv6_high_intermediate_phrases.csv", "Lv.6高校中級英熟語（旧）", "en", listOf("Lv.6高校中級英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv7_high_advanced_words", "lv7_high_advanced_words.csv", "Lv.7高校上級英単語（旧）", "en", listOf("Lv.7高校上級英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv7_high_advanced_phrases", "lv7_high_advanced_phrases.csv", "Lv.7高校上級英熟語（旧）", "en", listOf("Lv.7高校上級英熟語"), isLegacy = true),
        BundledGroupSpec("v2_lv8_expert_words", "lv8_expert_words.csv", "Lv.8発展英単語（旧）", "en", listOf("Lv.8発展英単語"), isLegacy = true),
        BundledGroupSpec("v2_lv8_expert_phrases", "lv8_expert_phrases.csv", "Lv.8発展英熟語（旧）", "en", listOf("Lv.8発展英熟語"), isLegacy = true),
        BundledGroupSpec("french_lv1_words", "french_lv1_words.csv", "フランス語入門単語", "fr", listOf("フランス語基本単語 Lv.1")),
        BundledGroupSpec("french_lv2_words", "french_lv2_words.csv", "フランス語初級単語", "fr", listOf("フランス語基本単語 Lv.2")),
        BundledGroupSpec("french_lv3_words", "french_lv3_words.csv", "フランス語中級単語", "fr", listOf("フランス語基本単語 Lv.3")),
        BundledGroupSpec("portuguese_intro_words", "portuguese_intro_words.csv", "ポルトガル語入門単語", "pt"),
        BundledGroupSpec("portuguese_beginner_words", "portuguese_beginner_words.csv", "ポルトガル語初級単語", "pt"),
        BundledGroupSpec("portuguese_intermediate_words", "portuguese_intermediate_words.csv", "ポルトガル語中級単語", "pt"),
    )
}

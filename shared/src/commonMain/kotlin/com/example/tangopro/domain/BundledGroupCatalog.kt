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
) {
    val allNames: Set<String> get() = setOf(displayName) + legacyNames

    fun isPresentIn(existingNames: Set<String>): Boolean =
        allNames.any { it in existingNames }
}

// Standard wordbook naming rule (2026-12-27):
// - English: level-based for exam study, "Lv.<n><stage>英単語/英熟語".
// - Other languages: "<language name><stage>単語" where stage is one of
//   入門 / 初級 / 中級 / 上級 / 発展 (e.g. フランス語入門単語).
// Renaming a book requires keeping the old name in legacyNames.
object BundledGroupCatalog {
    val all = listOf(
        BundledGroupSpec("basic_chinese", "basic_chinese_words.csv", "中国語入門単語", "zh", listOf("中国語基本単語")),
        BundledGroupSpec("v2_lv1_intro_words", "lv1_intro_words.csv", "Lv.1中学入門英単語", "en"),
        BundledGroupSpec("v2_lv1_intro_phrases", "lv1_intro_phrases.csv", "Lv.1中学入門英熟語", "en"),
        BundledGroupSpec("v2_lv2_junior_beginner_words", "lv2_junior_beginner_words.csv", "Lv.2中学初級英単語", "en"),
        BundledGroupSpec("v2_lv2_junior_beginner_phrases", "lv2_junior_beginner_phrases.csv", "Lv.2中学初級英熟語", "en"),
        BundledGroupSpec("v2_lv3_junior_intermediate_words", "lv3_junior_intermediate_words.csv", "Lv.3中学中級英単語", "en"),
        BundledGroupSpec("v2_lv3_junior_intermediate_phrases", "lv3_junior_intermediate_phrases.csv", "Lv.3中学中級英熟語", "en"),
        BundledGroupSpec("v2_lv4_high_intro_words", "lv4_high_intro_words.csv", "Lv.4高校入門英単語", "en"),
        BundledGroupSpec("v2_lv4_high_intro_phrases", "lv4_high_intro_phrases.csv", "Lv.4高校入門英熟語", "en"),
        BundledGroupSpec("v2_lv5_high_beginner_words", "lv5_high_beginner_words.csv", "Lv.5高校初級英単語", "en"),
        BundledGroupSpec("v2_lv5_high_beginner_phrases", "lv5_high_beginner_phrases.csv", "Lv.5高校初級英熟語", "en"),
        BundledGroupSpec("v2_lv6_high_intermediate_words", "lv6_high_intermediate_words.csv", "Lv.6高校中級英単語", "en"),
        BundledGroupSpec("v2_lv6_high_intermediate_phrases", "lv6_high_intermediate_phrases.csv", "Lv.6高校中級英熟語", "en"),
        BundledGroupSpec("v2_lv7_high_advanced_words", "lv7_high_advanced_words.csv", "Lv.7高校上級英単語", "en"),
        BundledGroupSpec("v2_lv7_high_advanced_phrases", "lv7_high_advanced_phrases.csv", "Lv.7高校上級英熟語", "en"),
        BundledGroupSpec("v2_lv8_expert_words", "lv8_expert_words.csv", "Lv.8発展英単語", "en"),
        BundledGroupSpec("v2_lv8_expert_phrases", "lv8_expert_phrases.csv", "Lv.8発展英熟語", "en"),
        BundledGroupSpec("french_lv1_words", "french_lv1_words.csv", "フランス語入門単語", "fr", listOf("フランス語基本単語 Lv.1")),
        BundledGroupSpec("french_lv2_words", "french_lv2_words.csv", "フランス語初級単語", "fr", listOf("フランス語基本単語 Lv.2")),
        BundledGroupSpec("french_lv3_words", "french_lv3_words.csv", "フランス語中級単語", "fr", listOf("フランス語基本単語 Lv.3")),
        BundledGroupSpec("portuguese_intro_words", "portuguese_intro_words.csv", "ポルトガル語入門単語", "pt"),
        BundledGroupSpec("portuguese_beginner_words", "portuguese_beginner_words.csv", "ポルトガル語初級単語", "pt"),
        BundledGroupSpec("portuguese_intermediate_words", "portuguese_intermediate_words.csv", "ポルトガル語中級単語", "pt"),
    )
}

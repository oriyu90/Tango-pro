package com.example.tangopro.web

// User-facing errors carry a stable code instead of a fixed-language
// message, so the notice can be shown in the selected UI language.
// Unknown errors (browser/network detail) pass through unchanged.
class WebError(val code: String, val detail: String = "") : IllegalStateException(code)

fun webError(code: String, detail: String = ""): Nothing = throw WebError(code, detail)

fun localizedErrorText(language: UiLanguage, error: Throwable): String =
    localizedErrorText(language, (error as? WebError)?.let { it.code + if (it.detail.isBlank()) "" else ":${it.detail}" }
        ?: error.message.orEmpty())

fun localizedErrorText(language: UiLanguage, raw: String): String {
    val code = raw.substringBefore(':')
    val detail = raw.substringAfter(':', "")
    val message = errorMessages[code]?.get(language) ?: return raw
    return if (detail.isBlank()) message else "$message: $detail"
}

private fun msgs(ja: String, en: String, zh: String, fr: String, pt: String) = mapOf(
    UiLanguage.JA to ja, UiLanguage.EN to en, UiLanguage.ZH to zh,
    UiLanguage.FR to fr, UiLanguage.PT to pt,
)

private val errorMessages: Map<String, Map<UiLanguage, String>> = mapOf(
    "no-valid-words" to msgs(
        "有効な単語がありません。1列目と2列目を確認してください。",
        "No valid words found. Check columns 1 and 2.",
        "没有有效的单词。请检查第1列和第2列。",
        "Aucun mot valide. Vérifiez les colonnes 1 et 2.",
        "Nenhuma palavra válida. Verifique as colunas 1 e 2.",
    ),
    "invalid-wordbook-name" to msgs(
        "単語帳名が不正です。", "Invalid wordbook name.", "单词本名称无效。",
        "Nom de carnet invalide.", "Nome do caderno inválido.",
    ),
    "result-save-failed" to msgs(
        "学習結果を保存できませんでした。", "Could not save the study result.",
        "无法保存学习结果。", "Impossible d'enregistrer le résultat.",
        "Não foi possível salvar o resultado.",
    ),
    "select-two-or-more" to msgs(
        "2冊以上を選択してください。", "Select at least two wordbooks.",
        "请选择至少两个单词本。", "Sélectionnez au moins deux carnets.",
        "Selecione pelo menos dois cadernos.",
    ),
    "invalid-database-name" to msgs(
        "データベース名が不正です。", "Invalid database name.", "数据库名称无效。",
        "Nom de base de données invalide.", "Nome do banco de dados inválido.",
    ),
    "too-many-wordbooks" to msgs(
        "単語帳は最大500冊までです。", "At most 500 wordbooks are supported.",
        "单词本最多500本。", "500 carnets maximum.", "No máximo 500 cadernos.",
    ),
    "too-many-words" to msgs(
        "1冊あたり最大100,000語までです。", "At most 100,000 words per wordbook.",
        "每本最多100,000个单词。", "100 000 mots maximum par carnet.",
        "No máximo 100.000 palavras por caderno.",
    ),
    "archive-invalid" to msgs(
        "学習記録ZIPの形式が不正です。", "The study archive ZIP format is invalid.",
        "学习记录 ZIP 格式无效。", "Le format de l'archive ZIP est invalide.",
        "O formato do arquivo ZIP é inválido.",
    ),
    "archive-not-tango" to msgs(
        "Tango proの学習記録ZIPではありません。", "This is not a Tango pro study archive ZIP.",
        "这不是 Tango pro 学习记录 ZIP。", "Ce n'est pas une archive Tango pro.",
        "Este não é um arquivo do Tango pro.",
    ),
    "archive-version" to msgs(
        "未対応のZIP形式versionです。", "Unsupported archive version.",
        "不支持的 ZIP 版本。", "Version d'archive non prise en charge.",
        "Versão de arquivo não suportada.",
    ),
    "archive-hash-mismatch" to msgs(
        "CSVのSHA-256が一致しません。", "CSV SHA-256 does not match.",
        "CSV 的 SHA-256 不一致。", "Le SHA-256 du CSV ne correspond pas.",
        "O SHA-256 do CSV não confere.",
    ),
    "bundled-load-failed" to msgs(
        "組み込み単語帳を取得できませんでした", "Could not load the bundled wordbook",
        "无法获取内置单词本", "Impossible de charger le carnet intégré",
        "Não foi possível carregar o caderno integrado",
    ),
    "sha256-failed" to msgs(
        "SHA-256を計算できませんでした", "Could not compute SHA-256",
        "无法计算 SHA-256", "Impossible de calculer le SHA-256",
        "Não foi possível calcular o SHA-256",
    ),
)

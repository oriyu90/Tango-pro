# Tango pro v2.1.0 設計書

## 1. 目的と対象

Tango proは、CSV単語帳を取り込んで反復学習するローカルファーストのWeb / Android / macOSアプリである。本書はv2.1.0とWeb版の実装を正とし、データ構造、責務、レスポンシブ表示、失敗時の扱い、互換性を定義する。

設計原則は次のとおり。

- 学習データは端末内で完結し、ネットワークを必須にしない
- インポートや連結は全件成功または全件失敗とし、部分データを残さない
- 表示名と物理リソース名を分離し、OSやビルドツールの差を受けにくくする
- 学習状態の判定を一箇所に集約し、表示と出題条件を一致させる
- 保存形式にバージョンを持たせ、未知の形式を黙って解釈しない

## 2. 対応環境とバージョン

| 項目 | Web | Android | macOS |
| --- | --- | --- | --- |
| アプリ版 | 2.1.0-web | 2.1.0 | 2.1.0 |
| ビルド番号 | content build ID | 7 | 7 |
| 最低環境 | Chrome / Edge現行安定版 | API 24 | macOS 13 |
| 対象SDK | Kotlin/WasmGC browser | API 36 | macOS SDK |
| UI | Compose Multiplatform / Material 3 | Jetpack Compose / Material 3 | SwiftUI |
| 永続化 | Room 3 + SQLite Wasm / OPFS、localStorage | Room 2 SQLite + SharedPreferences | JSONファイル（atomic write） |

AndroidのapplicationIdは既存ユーザーの更新互換性を守るため `com.aistudio.vocabstudier.xwqnzy` を維持する。コードnamespaceは現状 `com.example` であり、変更には移行作業が必要なためv2.0.0では維持する。

## 3. Androidアーキテクチャ

```text
MainActivity
  └─ MainAppContent
       ├─ EmptyStateScreen
       ├─ DashboardScreen
       ├─ StudySessionScreen
       └─ QuizSummaryScreen
            │
            ▼
       MainViewModel
       ├─ domain: 状態判定・回答正規化・問題生成・組み込み台帳
       ├─ service: TTS・効果音
       └─ data: Room DAO・CSV・バックアップモデル
```

### UI層

- `MainActivity.kt`: Activity生成、共有Intent受け取り、テーマ適用のみ
- `MainAppContent.kt`: 画面遷移、ダイアログ、ファイル選択、共有処理
- `DashboardScreen.kt`: 進捗と学習条件
- `StudySessionScreen.kt`: 出題・回答UI
- `AdaptiveUi.kt`: 長い1行名の80%縮小・省略、周回バッジの共通表示
- `QuizSummaryScreen.kt`: セッション結果
- `EmptyStateScreen.kt`: 単語帳がない場合の導線

### 状態・業務ロジック層

- `MainViewModel`: RoomとUI状態の調停、インポート、連結、セッション制御
- `StudyProgress`: 習得状態の唯一の判定元
- `StudyRound`: 全語の最小学習回数から現在周回を算出
- `AnswerNormalizer`: Unicode NFKCと小文字化によるタイピング照合
- `QuizQuestionFactory`: 4択の重複排除とフォールバック生成
- `BundledGroupCatalog`: 組み込みCSVの安定ID、物理名、表示名、言語
- `StudyLanguage`: 対応言語コード、表示名、Android TTS localeの一元定義
- `StudySettings`: 単語帳別出題設定の正規化規則

### データ層

- `AppDatabase`: Room schema version 4、v1→v4の明示Migration
- `WordDao`: Flowによる購読とsuspend query、原子的な成績更新
- `CsvParser` / `CsvExporter`: RFC 4180相当の入出力
- `SaveDataModels`: JSONバックアップ形式version 1
- `StudyArchiveCodec`: ZIP構造、SHA-256、CSV・進捗対応、展開量の検証
- `StudyArchiveService`: Room snapshot exportとtransaction import、完全一致判定、統合
- `StudySettingsPreferences`: Androidの単語帳ID別出題設定と旧共通設定の移行

### Android / Web共有境界

ADR 0002に基づき、`shared` KMP moduleでplatform-neutralなmodel、学習状態・周回・出題条件・4択生成・回答正規化、逐次CSV codec、組み込みcatalog（Web 32冊、新規提示16冊＋旧英語16冊）をAndroidとWebで共有する。既存Android Room 2 entity / DAO / migrationは変更せず、Webは`webApp`内のRoom 3 entity / DAOを使用する。Androidの既存`AnswerNormalizer`はshared実装へ委譲し、段階的共通化が実際のAndroid buildで検証される状態を維持する。

Web固有層は次の責務を持つ。

- `WebAppState` / `WebApp`: Compose UI、単語帳別出題設定、session状態
- `WebRepository`: Room 3 transaction、Flow、32冊catalog判定・投入、CSV、成績更新、archive merge
- `WebArchiveService`: format version 1、path / entry / hash / row / language検証
- `BrowserPlatform` / `browser-bridge.js`: picker、download / share、Web Speech、Web Audio、Web Locks、永続storage要求
- `sqliteWasmWorker`: AndroidX `WebWorkerSQLiteDriver`とSQLite Wasm OPFS VFSのprotocol adapter
- `sw.js`: build ID単位のapp asset precache。Cache Storageだけを更新しOPFSとlocalStorageは変更しない

CSVと学習記録ZIPだけを3版のportable persistence contractとする。OPFS DB、Android DB、macOS JSONを直接交換しない。

## 4. Androidデータモデル

### study_groups

| 列 | 型 | 説明 |
| --- | --- | --- |
| id | Long / PK | 自動採番 |
| name | String | 表示名 |
| createdAt | Long | 作成時刻（epoch ms） |
| language | String | `en` / `zh` / `fr` / `pt` / `none` |
| sortOrder | Int | 昇順表示 |

### words

| 列 | 型 | 説明 |
| --- | --- | --- |
| id | Long / PK | 自動採番 |
| groupId | Long / indexed | 所属グループID |
| english | String | 学習対象語。歴史的名称のため中国語でもこの列を使う |
| japanese | String | 日本語訳 |
| tag | String | 任意タグ |
| pronunciation | String | 任意の発音情報 |
| studyCount | Int | 回答確定回数 |
| isCorrectLast | Boolean | 直近回答の正誤 |
| lastStudiedAt | Long | 直近回答時刻（epoch ms） |

現スキーマは外部キー制約を宣言していない。グループ削除はDAOの `@Transaction` でwordsを先に削除してからgroupを削除する。将来外部キーを追加する場合はRoom schema versionを上げ、既存孤児データの検査を含むMigrationを用意する。

## 5. 学習状態と成績更新

| 状態 | 条件 |
| --- | --- |
| 習得済み | `studyCount >= 2 && isCorrectLast` |
| うろ覚え | `studyCount == 1 && isCorrectLast` |
| 未学習／要復習 | 上記以外 |

不正解の初回回答は「うろ覚え」ではなく「要復習」である。Web / Androidはshared `StudyProgress`、macOSは同じ条件のcomputed logicを使用する。

回答確定時は、読み出したWordを上書き保存せず次のSQLを実行する。

```sql
UPDATE words
SET studyCount = studyCount + 1,
    isCorrectLast = :isCorrect,
    lastStudiedAt = :studiedAt
WHERE id = :wordId
```

これにより、短時間の連続更新でも古い `studyCount` によるlost updateを防ぐ。

### 周回

周回は習得状態と独立し、空でない単語帳について `min(words.studyCount) + 1` とする。空の単語帳は1周目である。全語の回答確定回数が1以上になった時点で2周目となるため、一部の語だけを繰り返しても周回は進まない。

1周目は通常表示、2〜4周目はプラットフォーム共通のティール／オレンジ／パープル系アクセントを用いる。5周目以降は過度な装飾増加を避け、通常配色の `x周目` ラベルだけを表示する。

## 6. 出題

出題条件は次の5種類を扱い、初期値は `recommend` とする。

| ID | 表示 | 候補 |
| --- | --- | --- |
| `recommend` | おすすめ | 全語。要復習、うろ覚え、習得済みの順で優先 |
| `unstudied` | 未学習のみ | `studyCount == 0` |
| `weak` | うろ覚え＆ミスのみ | うろ覚え、または学習歴があり直近不正解 |
| `vague_random` | うろ覚えをランダム | うろ覚え |
| `learned_random` | 学習済をランダム | 習得済み |

旧版で保存された `all`、`incorrect`、`learned_once` および未知のIDは、Android起動時に `recommend` へ移行する。タグ・範囲条件は成績条件で候補を絞った後、ランダム化・おすすめ優先順位付けの前に適用する。

タグ列は `/` 区切りで複数タグを指定できる（例: `名詞/形容詞`）。保存文字列・CSV・学習記録ZIPの形式は従来どおりで、Web / Android のタグ一覧と絞り込みだけがトークン単位で解釈する。macOSにはタグ絞り込みがないため、タグ文字列はそのまま表示・保持する。

出題方向、回答形式、出題対象、問題数は単語帳ごとに保持する。Androidはさらにタグ、範囲、絞り込み有効状態を単語帳ID付きSharedPreferencesへ保存する。v1.2.0以前の共通キーは各単語帳が初めて選択されたときの初期値として一度だけ移行し、その後は相互に上書きしない。macOSは `VocabGroup.studySettings` に任意値として保存し、旧JSONでフィールドが欠ける場合は既定値へフォールバックする。

`recommend` は習得済みも候補から除外しない。そのため全語が習得済みになった後も、3周目、4周目以降を同じ単語帳で繰り返せる。セッション終了時には最後に使用した単語帳、方向、回答形式、条件、問題数、タグ・範囲を保持し、「そのまま続ける」で同じ設定の新規セッションを開始する。

手動TTSはスピーカーアイコンだけでなく問題語全体を操作領域とする。自動読み上げ設定が無効でも手動再生は利用できる。対応言語は英語 `en-US`、中国語 `zh-CN`、フランス語 `fr-FR`、ポルトガル語 `pt-BR` である。WebはWeb Speech APIのvoice一覧が非同期で到着する環境では`voiceschanged`を最大1秒待ち、BCP 47 tagを正規化して完全一致localeのdefault／local voiceを優先する。完全一致がなければ同一基底言語だけへフォールバックし、別言語voiceを強制選択しない。voice一覧またはWeb Speech API自体が利用できない場合もクラッシュせず、利用可能なら指定`lang`のブラウザ既定voiceへ委ねる。macOSは同言語のインストール済みvoiceを優先locale順で探索する。順方向では問題文、逆方向では回答確定後の対象語を読み上げる。

4択問題は正解1件と誤答3件を必要とする。誤答候補は正解文字列を除外し、文字列単位で重複排除する。実データが不足する場合のみ、正解と重ならない表示用フォールバックを追加する。

問題文と4択の文字倍率は `0.8 / 1.0 / 1.2 / 1.4` の4値へ正規化する。4択は固定高を持たず最小高だけを定義し、最大3行と上下paddingから必要な高さを決める。

タイピング回答は前後空白を除去し、Unicode NFKC正規化後に `Locale.ROOT` で小文字化して比較する。このため英字の大文字・小文字と全角・半角の差を許容するが、綴りや単語間空白の差までは許容しない。

## 7. CSVと組み込み単語帳

CSVの公開仕様は [docs/CSV_FORMAT.md](docs/CSV_FORMAT.md) を参照する。AndroidのパーサーはReaderから逐次処理し、閉じていない引用符や100,000件超過では例外を返す。登録前に全体を解析するため、不正CSVで部分グループを作らない。

組み込みCSVは次の対応を持つ。

| 安定ID | 物理ファイル名 | 表示名 |
| --- | --- | --- |
| basic_chinese | basic_chinese_words.csv | 中国語入門単語 |
| v3_en_lv1_junior_intro | en_v3_lv1_junior_intro.csv | Lv.1中学入門英単熟語 |
| v3_en_lv2_junior_beginner | en_v3_lv2_junior_beginner.csv | Lv.2中学初級英単熟語 |
| v3_en_lv3_junior_intermediate | en_v3_lv3_junior_intermediate.csv | Lv.3中学中級英単熟語 |
| v3_en_lv4_junior_advanced | en_v3_lv4_junior_advanced.csv | Lv.4中学上級英単熟語 |
| v3_en_lv5_high_intro | en_v3_lv5_high_intro.csv | Lv.5高校入門英単熟語 |
| v3_en_lv6_high_beginner | en_v3_lv6_high_beginner.csv | Lv.6高校初級英単熟語 |
| v3_en_lv7_high_intermediate | en_v3_lv7_high_intermediate.csv | Lv.7高校中級英単熟語 |
| v3_en_lv8_high_advanced | en_v3_lv8_high_advanced.csv | Lv.8高校上級英単熟語 |
| v3_en_lv9_expert | en_v3_lv9_expert.csv | Lv.9発展英単熟語 |
| v2_lv1_intro_words | lv1_intro_words.csv | Lv.1中学入門英単語（旧） |
| v2_lv1_intro_phrases | lv1_intro_phrases.csv | Lv.1中学入門英熟語（旧） |
| v2_lv2_junior_beginner_words | lv2_junior_beginner_words.csv | Lv.2中学初級英単語（旧） |
| v2_lv2_junior_beginner_phrases | lv2_junior_beginner_phrases.csv | Lv.2中学初級英熟語（旧） |
| v2_lv3_junior_intermediate_words | lv3_junior_intermediate_words.csv | Lv.3中学中級英単語（旧） |
| v2_lv3_junior_intermediate_phrases | lv3_junior_intermediate_phrases.csv | Lv.3中学中級英熟語（旧） |
| v2_lv4_high_intro_words | lv4_high_intro_words.csv | Lv.4高校入門英単語（旧） |
| v2_lv4_high_intro_phrases | lv4_high_intro_phrases.csv | Lv.4高校入門英熟語（旧） |
| v2_lv5_high_beginner_words | lv5_high_beginner_words.csv | Lv.5高校初級英単語（旧） |
| v2_lv5_high_beginner_phrases | lv5_high_beginner_phrases.csv | Lv.5高校初級英熟語（旧） |
| v2_lv6_high_intermediate_words | lv6_high_intermediate_words.csv | Lv.6高校中級英単語（旧） |
| v2_lv6_high_intermediate_phrases | lv6_high_intermediate_phrases.csv | Lv.6高校中級英熟語（旧） |
| v2_lv7_high_advanced_words | lv7_high_advanced_words.csv | Lv.7高校上級英単語（旧） |
| v2_lv7_high_advanced_phrases | lv7_high_advanced_phrases.csv | Lv.7高校上級英熟語（旧） |
| v2_lv8_expert_words | lv8_expert_words.csv | Lv.8発展英単語（旧） |
| v2_lv8_expert_phrases | lv8_expert_phrases.csv | Lv.8発展英熟語（旧） |
| french_lv1_words | french_lv1_words.csv | フランス語入門単語 |
| french_lv2_words | french_lv2_words.csv | フランス語初級単語 |
| french_lv3_words | french_lv3_words.csv | フランス語中級単語 |
| portuguese_intro_words | portuguese_intro_words.csv | ポルトガル語入門単語 |
| portuguese_beginner_words | portuguese_beginner_words.csv | ポルトガル語初級単語 |
| portuguese_intermediate_words | portuguese_intermediate_words.csv | ポルトガル語中級単語 |

標準単語帳の命名ルール（2026-12-27決定）: 英語は試験対策のためレベル付き（`Lv.<n><段階>英単語/英熟語`）、その他の言語は「言語名＋入門単語／初級単語／中級単語／上級単語／発展単語」とする。このルールで中国語・フランス語の表示名を変更した（旧名はcatalogの `legacyNames` に保持）。既存ユーザーが旧名で投入済みの単語帳は改名せず、旧名でも同一の標準冊として判定するため、セットアップ再表示・重複投入は起きない。学習記録ZIPの完全一致判定は単語帳名を含まないため影響はない。Android / macOSのcatalog表示名（中国語基本単語）は現時点で変更しておらず、次回リリース時に揃えるか判断する。

フランス語3冊とポルトガル語3冊は現時点でWeb版catalogだけに追加し、Android / macOSのcatalogと投入挙動は変更しない（CSV資産自体は共通assetsに置く）。Web版は初回だけでなく、未判定の標準冊が追加された既存ユーザーにもセットアップ画面を1回表示する。完了・スキップ時に全catalogへ判定マーカーを記録するため、次にcatalogが増えるまで再表示しない。既存・自作単語帳は削除・上書き・改名せず、同名の自作単語帳がある標準冊は投入しない。2026-12-27にフランス語3冊のCSV内容を監査済み版へ差し替え（入門1000語・初級1000語・中級1061語）、ポルトガル語入門1000語・初級1000語・中級414語を追加した。フランス語は安定IDと表示名を維持するため、投入済みの既存単語帳は上書きされず、新規投入・管理画面からの追加時に新内容が使われる。ポルトガル語は新規IDのため既存ユーザーへセットアップが1回表示される。Androidは安定IDごとのSharedPreferencesキーで冊子単位の投入完了を記録する。macOSは `bundledCatalogVersion = 2` を保存し、旧 `bundledImportCompleted` は世代1として解釈する。v2移行では既存単語帳を削除せず、新しい表示名が未登録の標準冊子だけを追加する。世代2の完了後にユーザーが削除した標準単語帳は再生成しない。

2026-12-31に英語標準単語帳を入れ替えた（Web版）。従来のLv.1〜8英単語・英熟語16冊（`v2_*`）は表示名末尾に「（旧）」を付けた `isLegacy` 冊としてcatalogに残し、新規ユーザーには提示・投入しない。代わりに単熟語9冊（当時の中学入門〜高校上級＋発展）（`v3_en_*`、各1,000語・発展303語）を新規提示する。既存ユーザーには未判定の新規9冊があるためセットアップ画面が1回表示され、新規冊の表示（チェック）と旧冊の非表示（チェックを外す）をその場で選べる。旧冊は削除せず、非表示でも単語帳と学習履歴を保持し、管理画面で再表示できる。投入済み旧冊は「（旧）」付き名へ改名する（判定マーカーのgroupIdで特定できる冊は起動時、それ以外で旧名完全一致の冊はセットアップ／管理画面でのユーザー操作時）。自作単語帳は原則不干渉だが、旧標準名と完全一致する冊は旧冊として扱われる。Android / macOSのcatalogと投入挙動は今回変更しない（新CSV資産自体は共通assetsに置くため次回リリース時に揃えるか判断する）。OPFS保存先・DBスキーマ・CSV/ZIP形式は変更しない。

2027-01-01に英語単熟語9冊の表示名へ「英」を入れた（Web版）。「Lv.<n><段階>単熟語」から「Lv.<n><段階>英単熟語」への変更で、段階名（中学入門〜高校上級・発展）とレベル表記はそのまま。旧名はcatalogの `legacyNames` に保持し、投入済み冊は判定マーカーのgroupIdで特定できる場合に起動時に新名へ改名する（学習履歴保持）。自作単語帳は改名せず、ユーザーが自分で改名した投入済み冊もそのままにする。旧英単語・英熟語16冊（「（旧）」付き）の扱いは変えない。Android / macOSのcatalogは今回も変更しない。

2027-01-01に英語単熟語9冊の中身を差し替えた（Web版）。安定IDと表示名はそのままで、Lv.1〜8は各1,200語、Lv.9発展は1,846語、合計11,446語（従来は各1,000語・発展303語、合計8,303語）。catalogの `contentVersion` を2へ上げ、投入済み冊（判定マーカーのgroupIdで特定できる冊）は起動時に新CSVへ照合する。残る語は行と学習履歴を保持し（冊の間を移った語も履歴ごと移る）、訳・品詞・発音は新CSVに従い、新しい語は未学習で追加され、新内容に無い語は冊の中身として取り除かれる。同名の自作単語帳と旧英単語・英熟語16冊（「（旧）」付き）は触らない。辞退・削除済みの冊は再投入せず、後から追加した場合は新内容で投入され現在の `contentVersion` が記録される。全CSVの取得後に1トランザクションで照合するため、失敗時は旧内容と旧バージョンのまま次回起動で再試行する。Android / macOSのcatalogは今回も変更しない（新CSV資産は共通assetsに置く）。OPFS保存先・DBスキーマ・CSV/ZIP形式は変更しない。

Web版の設定「標準単語帳を管理」では、表示する標準単語帳を選べる（2026-12-27）。チェックが表示中を意味し、投入済みの冊はチェックを外すと非表示になる。非表示は削除ではなく、単語帳と学習履歴は保持され、サイドバーと結合ダイアログの一覧から外れるだけであり、チェックを入れ直せば履歴そのままで再表示される。未投入の冊はチェックで投入＋表示になる。表示状態は `app_meta` の `hidden.<安定ID>`（対象groupId）で持ち、DBスキーマは変更しない。非表示の冊は判定マーカー済みのためセットアップで再提示・再投入されない。同名の自作単語帳がある標準冊は自作優先で管理対象外とし、自作単語帳自体も表示切り替えの対象にしない。投入時に判定マーカーへgroupIdを記録するため、改名した投入済み冊も同一の標準冊として判定する。

## 8. 複数レコード操作

- CSVインポート: Web / Androidは解析完了後、groupとwordsをRoom transactionで登録
- グループ連結: 対象取得後、新groupと複製wordsをRoom transactionで登録
- セーブデータ復元: version検証後、全groupをRoom transactionでmergeまたは追加
- グループ削除: wordsとgroupをDAO transactionで削除
- 学習記録ZIP import: 全entryを検証後、完全一致groupへのmergeと新規group追加を単一Room transactionで実施

同名グループのバックアップ復元では、語句集合が完全一致するときだけ学習時刻と回数を比較して新しい成績を採用する。内容が異なる場合は連番付きの別グループとして追加し、既存データを破壊しない。

## 9. 学習記録ZIP

ZIP format identifierは `tango-pro-study-archive`、format versionは1とする。ルートの `manifest.json` が単語帳metadataと各entryのSHA-256を保持し、単語帳ごとに次の2ファイルを置く。

```text
manifest.json
groups/group-0001/words.csv
groups/group-0001/progress.json
```

`words.csv` はアプリ内部の4列をRFC 4180形式、UTF-8、LF、末尾改行ありで正規出力する。「CSV完全一致」はこの正規CSVの文字列一致であり、単語帳名、内部ID、作成日時は判定に含めない。行順、対象語、日本語訳、タグ、発音のいずれかが異なれば別単語帳である。

`progress.json` はCSV行番号、学習回数、直近正誤、直近学習時刻（epoch milliseconds）を保持する。CSVのSHA-256と行数が一致しない記録は拒否する。

統合規則は次のとおり。

1. 一方のみ `studyCount > 0` なら学習済み側を採用
2. 双方が学習済みなら大きい `studyCount` を保持
3. 直近正誤は `lastStudiedAt` が新しい側を採用
4. 同日時なら `studyCount` が大きい側、完全同値なら端末側を採用

安全制限は500冊、1冊100,000語、1 entry 64 MiB、総展開量256 MiB、最大1,001 file entryとする。危険path、重複名、未知entry、非UTF-8、symlink、hash不一致、非連続行番号、未知versionを登録前に拒否する。macOSはsystem `zipinfo` でcentral directoryを展開前検査し、`ditto`で一時directoryへ展開する。

完全な形式仕様は [docs/STUDY_ARCHIVE_FORMAT.md](docs/STUDY_ARCHIVE_FORMAT.md) を参照する。

## 10. 設定とバックアップ

AndroidのUI設定はSharedPreferences、単語帳と成績はRoomに保存する。WebのUI設定はorigin単位のlocalStorage、単語帳と成績はOPFS Room databaseに保存する。テーマ・TTS・音量・効果音・問題文字倍率・問題画面の配置モードはアプリ共通、出題設定は単語帳ID別である。シンプルモードはAndroid/macOSのアプリ共通設定であり、Webではシンプル表示を常時適用して切替設定を持たない（旧localStorageキー`simpleMode`は読まない）。音量は0.0〜1.0、問題数と文字倍率は有効候補へ丸め、壊れた設定値をCompose Sliderや `take()` に渡さない。

シンプルモードでも選択中カードと学習開始ボタンは常時表示する。進捗は1回以上学習した語の割合をバーと%で表し、出題設定は初期状態を閉じたDisclosure表示とする。通常モードは従来の3状態別件数・割合を維持する。Webのダッシュボードはこのシンプル表示を常時適用し、通常モードへの切替は提供しない。範囲・タグ指定はWeb / Androidで利用できる。Androidは`useRangeConstraint`有効時に絞り込んだ範囲だけの3状態内訳カードも追加表示する。macOSには範囲指定と範囲別カードを実装しない。

Webの単語帳ダッシュボードは、保存先案内の後に「開発者サイトを開く」と「Tango pro ホームページを開く」の2ボタンを置く。ダッシュボードのスクロール領域末尾に配置し、画面への固定や学習画面への追加は行わない。各ボタンの幅は利用可能幅以内かつ最大420dp、高さは48dp以上とし、狭幅では文字の折り返しを許す。開発者サイトは`https://yukiorita.pages.dev/`、Tango proホームは`https://yukiorita.pages.dev/projects/tango-pro/`を、いずれも`noopener,noreferrer`付きの新規タブで開いて元の学習画面を保持する。ボタン下に「新しいタブで開きます」と表示する。

Webの中立的なUI文字はライトテーマで黒、ダークテーマで白とする。削除・中断・不正解、学習状態など意味を持つ赤／緑／橙は状態色を維持する。Web学習画面は幅760dp以上の横長windowで問題／回答の2ペインとし、4択を2×2に配置する。15:9〜20:10のwindowでは答え合わせ後も「次へ →」をスクロールせず操作できることを回帰確認する。600dp未満のスマートフォンでは実効viewport高に合わせて問題カードと回答欄を圧縮し、答え合わせ後の「次へ →」を画面下部へ固定する。特に実効高さ700dp未満では外周余白・カード間隔・問題カード内余白を縮め、回答後は読み上げ案内を省いて結果表示を優先する（カードの読み上げ操作自体は維持）。文字サイズ100%の360×560 viewportで一般的な2行選択肢と長文の答え合わせ結果を初期表示内に収める。文字拡大やさらに低いviewportで収まらない場合はその内容だけをスクロールさせ、48dp以上の選択肢・「次へ」タップ領域を維持して主要操作を見切れさせない。

WebはCanvas描画でOSフォントへ確実にfallbackできないため、`scripts/build_web_unicode_font.py`で生成した`Tango Pro Unicode`を同梱する。Noto Sans SCを基礎に、拡張ラテン、数学記号、一般記号の不足glyphをOFLソースから追加し、日本語・簡体中国語・Latin／Greek／Cyrillic系言語と一般的な記号を同一フォントで描画する。CSVはUTF-8の原文を保存し、未収録文字を別文字へ置換しない。

Androidダッシュボードは680dp未満を狭幅として折返しを優先し、本文最大幅を1,000dpに制限する。学習画面は幅720dp以上かつ横長の場合に問題／回答の2ペイン、それ以外は縦積みスクロールとする。縦積み時の配置は設定の「問題画面の配置」で切り替える。「上寄せ」（既定、v2.0.0からの挙動）は内容を自然な高さで上から詰めてスクロール表示し、内容が短いと下部に余白が生まれる。「均等配置」（v1.2.1以前の挙動）は問題カードに`weight(1f)`を与えて残りの縦空間を埋め、回答欄を画面下部に固定する。この設定はAndroidの `quizArrangementMode`（SharedPreferences、既定値 `top_aligned`）で保存し、単語帳をまたいでアプリ共通で適用する。

AndroidのJSONセーブデータversion 1はグループ名、言語、語句、タグ、発音、学習回数、直近正誤、直近時刻を含む。UI設定とグループ順は含めない。未知のversionは拒否する。

学習記録ZIPを通常のプラットフォーム間移行形式とする。従来JSONはAndroid旧版との互換用として設定画面に残す。

Android Auto BackupではデータベースとSharedPreferencesを対象とする。端末移行前には明示的なJSON書き出しも推奨する。

## 11. macOS版

macOS版はSwiftUIの `TangoStore` が画面状態と業務処理を保持する。保存先JSONは一時ファイルを介したatomic writeで更新し、専用serial queueで競合を避ける。保存形式version 1以外はエラーとして読み込みを停止する。単語帳ごとの `studySettings` はoptionalとして追加し、v1.2.0以前のJSONを形式version変更なしで読み込める。

AndroidとCSV列、100,000件制限、学習状態、周回算出、組み込み17冊を合わせる。UUIDを内部IDに用いるため、Android Roomの数値IDとは相互変換しない。プラットフォーム間の成績移行は学習記録ZIPを用い、内部IDではなく正規CSVで対応付ける。

macOSの最小ウィンドウは680×500とし、ダッシュボードは縦積みScrollView、4択は利用幅620pt未満で1列、以上で2列とする。長い単語帳名は `ViewThatFits` で通常サイズ、80%サイズ＋末尾省略の順に評価する。

学習画面の配置はAndroidと同じ「上寄せ」「均等配置」の2種類を`quizArrangementMode`（設定 > 問題画面の配置、JSON保存、既定値 `evenFill`）で切り替える。「均等配置」（既定、既存の挙動）は問題カードの前後に`Spacer()`を置いて画面中央付近へ内容を寄せる。「上寄せ」は同じ`Spacer()`を外し、`frame(minHeight:alignment: .top)`で内容を上端から詰めて表示する。Androidの範囲・タグ指定機能はmacOSには存在せず、範囲別進捗カードもmacOSには実装しない。

## 12. ビルド、署名、検証

Androidの標準検証は `./gradlew test lint stageReleaseApk`。`stageReleaseApk` は署名済みrelease APKを `dist-android` に複製する。Release署名は `KEYSTORE_PATH`、`STORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` の環境変数で与え、鍵やパスワードをリポジトリへ置かない。

macOSは `macos/build_macos.sh` でuniversal app、`macos/package_dmg.sh` でDMGを作る。ローカル候補はad-hoc署名であり、公開時はDeveloper ID署名、Notarization、Gatekeeper確認が必要である。

Webは`bash scripts/run_web_tests.sh`でshared / archive / Room repository testとproduction buildを行う。`scripts/stage_web_for_pages.sh`がStudio Riziの`website/projects/tango-pro/web/`へsource mapを除いて同期し、content build ID、asset list、source commitを`build-info.json`へ固定する。公開pathは`/projects/tango-pro/web/`から変更しない。

詳細な手順と公開前チェックは [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) を参照する。

## 13. 既知の保留事項

- Androidのnamespace `com.example` は既存コード由来。applicationIdを変えずに段階的移行する計画が必要
- AndroidとmacOSの従来JSON形式は共通ではないが、v1.2.0以降は学習記録ZIPを共通形式とする
- Release署名・macOS Notarizationはローカル検証の範囲外
- WebのTier 1はChrome / Edge。Firefox / SafariのOPFS互換は正式保証外
- 依存関係の一括更新は回帰範囲が大きいためv2.0.0では行わず、別版で段階的に実施する

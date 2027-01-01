# Web版の開発・公開手順

## 構成

- `shared`: Android/Web共通のmodel、学習規則、回答正規化、CSV、組み込み単語帳catalog
- `webApp`: Kotlin/Wasm + Compose Multiplatform UI、Room 3 repository、PWA資産
- `sqliteWasmWorker`: AndroidX SQLite Web driverと`@sqlite.org/sqlite-wasm`を接続するWorker
- Web DB: `tango-pro.db`をSQLite WasmのOPFS VFSへ保存
- 公開URL: `https://studio-rizi.pages.dev/projects/tango-pro/web/`

AndroidのRoom 2 schema、applicationId、既存migrationは変更しない。macOS版はSwift/SwiftUIのままとし、3版の移行契約はCSVと学習記録ZIP format version 1である。

## 対応ブラウザ

Chrome / Edgeの現行安定版をTier 1とする。Kotlin/WasmGC、OPFS SyncAccessHandle、Web Worker、Web Locks、Web Cryptoが必要である。非対応ブラウザやprivate modeの永続性は保証しない。

Safari / Firefoxは機能検出で判定する（ブラウザ名では弾かない）。WasmGC・OPFS・Web Worker・SharedArrayBuffer（COOP/COEPによるクロスオリジン分離）が揃えば起動する。目安としてSafari 18.2以降（WasmGC対応）とFirefox最新版が該当する。不足する場合は起動画面で不足機能を明示し、読み込み中のまま止まらない。既知の差異:

- Safari 27.2（iOS 27.2の全ブラウザ含む）には、JSのrest/spread末尾呼び出しでWasm exportへ渡すfloat引数が壊れるWebKitバグ（329421 / 333250、Compose CMP-10986）があり、skikoのexportラッパーが全てその形のため画面が白くなる。`webApp/webpack.config.d/skiko-safari-tail-call.js`が最終bundleのラッパーをtry/catch形（末尾呼び出しにならない）へ書き換え、`scripts/verify_web_distribution.sh`が残存を検出したら公開を止める。あわせてWebGL描画が画面へ届かず白くなるWebKit 330307の回避として、Apple製WebKitでのみ`preserveDrawingBuffer: true`強制＋animation frame後の`gl.flush()`を`index.html`で行う。どちらも対応Safariに修正が入ったら削除する。起動失敗・60秒タイムアウト時は白画面のままにせず、起動画面に理由と再読み込みボタンを出す。

- Safariからホーム画面に追加したstandalone表示では、`viewport-fit=cover`と`apple-mobile-web-app-status-bar-style: black-translucent`により画面がステータスバー／Dynamic Islandとホームインジケータの下まで描画される。Compose Multiplatform 1.11のWebでは`WindowInsets`が常に0（ブラウザinsets対応は1.13の`enableBrowserWindowInsets`から）で、アプリ内の`safeContentPadding()`は効かないため、`index.html`のマウント先`#app`コンテナをCSS `env(safe-area-inset-*)`分だけ内側に寄せてinsetsを一度だけ消費する（`main.kt`は`ComposeViewport(viewportContainerId = "app")`）。これが無いと上部の単語帳バーがOSの上部バーに隠れて開けない（2027-01-01実機報告）。将来ブラウザinsetsを有効化する場合は二重に余白が入るため、コンテナ側のオフセットを外すこと。`scripts/verify_web_distribution.sh`がこの指定の欠落を検出したら公開を止める。
- Safariはホーム画面に追加していないサイトのストレージを一定期間で削除する場合がある（ITP）。学習記録ZIPの書き出しを案内する。
- iOS Safariの読み上げ・効果音はユーザー操作起点でないと再生されない場合がある。効果音はAudioContextを共有し、suspended時はresumeする。
- 読み上げ（Web Speech API）はブラウザ／OSの音声に依存する。ChromeのGoogleネットワーク音声はChromeブランド版のみで、Thorium等のChromiumフォークには含まれない。Linuxではspeech-dispatcher（espeak-ng等）と `--enable-speech-dispatcher` が無いと音声が1つも無い場合がある。音声が無い・再生が始まらない場合は、無言で失敗せずアプリ内に通知する（対象言語のvoiceが無い場合、onendのみでonstartが無い場合、speaking=trueのまま始まらない場合を含む）。設定画面の「読み上げ診断」でブラウザが公開する音声数・言語別voiceを確認でき、「読み上げテスト」で英語のテスト再生ができる。効果音（AudioContext）が鳴っても読み上げ音声があるとは限らない。熟語の空所を表す「～／〜」等のチルダ類は表示専用の記号で、そのまま渡すと「チルダ」と読まれるため、読み上げ文字列（`speechText`）では除去する。表示上の対象語・訳は変えない。
- 「最近間違えた単語」の流し聞きは、単語（単語帳の言語）→意味（日本語）の順に `speakAndWait` の完了を待って次へ進む。再生中はMedia Session（メタデータ＋再生/一時停止/停止/前へ/次へ）と無音オーディオのキープアライブ、Wake Lockを設定し、ロック画面操作とバックグラウンド継続をできる範囲で支える。ただしWeb Speech API自体のバックグラウンド挙動はブラウザ依存で、Android Chromeでは概ね継続する一方、iOS Safariは画面ロック時に停止する場合がある（アプリ側では回避不可）。音声が無い環境では流し聞き開始時に通知して停止する。
- ZIP読込の展開はDecompressionStream（Safari 16.4以降 / Firefox 113以降）を使う。無い場合はエラー表示になる。
- プライベートブラウズではOPFSやlocalStorageが使えず、起動できない・設定が保存されない場合がある。
- Android ChromeではURLバーの伸縮で`100dvh`のキャンバスが操作中にリサイズされ、タップ座標が描画位置からずれる場合がある。`index.html`でbodyを固定し、canvasに`touch-action:none`を指定して全タッチをアプリ側で処理する（スクロールはアプリ内のみ）。チェック行などは行全体を単一の`toggleable`（52dp以上）にし、入れ子のクリック対象による二重トグルを避ける。操作部品のタップ領域は原則48dp以上、低高さ（横向きスマホ等）ではセットアップ画面全体をスクロール可能にする。
- DuckDuckGo（Android）などAndroid WebViewベースのブラウザは、サイト分離がないためCOOP/COEPを返してもクロスオリジン分離にならず、SharedArrayBufferが使えない。現行のSQLite OPFS VFS（`OpfsDb`）はSharedArrayBuffer必須のため起動できず、ページ側の回避策はない。非対応画面で理由と対応ブラウザを案内し、URLコピーボタンを出す。SAB不要の`opfs-sahpool` VFSへの切替・フォールバックは、保存先・容量・単一タブ制約・既存データ移行を伴うため、導入する場合は計画と実機検証を先に行う。

同時に複数タブから同じOPFS databaseを開かない。`browser-bridge.js`のWeb Locks APIで最初のタブだけがwriter lockを保持し、2つ目は案内画面を表示する。

## GUIサイズ体系（2027-01-01統一）

文字・余白・部品高さは1つの体系で決め、画面ごとに生の数値を書かない（学習の問題文・選択肢だけは「問題文字サイズ」設定に追随するため例外）。定義は `WebApp.kt` のレイアウト定数と `TangoTheme` の typography が正本。

- 文字（sp）: 11 バッジ・タグ・凡例・ヒント／12 補足・注記・件数／14 標準本文・設定ラベル／15 ボタン・チップ・入力欄ラベル／16 一覧の主文字・カード見出し／18 強調数値／20 画面タイトル・ダイアログタイトル／22 ブランド「Tango pro」（全画面共通）／24 単語帳名・結果タイトル／40 スコア。行間は本文1.5倍・見出し約1.3倍。Material既定（未指定16sp等）は使わない。以前は未指定テキストが16sp、隣の明示テキストが12〜15spで、標準の文字サイズが部品の大きさと合っていなかった。
- 余白（dp）: 4／8／12／16／20／24 のみ。ページ左右20（学習の狭幅16）、カード内16、ダイアログ24、区切り12、項目間8、密着4。
- 部品高さ（dp）: チップ40、ボタン最小48（タップ下限。選択肢も48未満にしない）、主要ボタン52、一覧行52。
- 内容幅（dp）: 通常・学習720、単語一覧880、学習横並び1040、ダイアログ520。切替: 幅700以上で左レール、内容560以上で操作グリッド3列、学習は幅600未満がスマホ配置・640以上かつ横長で左右並び。高さ560未満（学習）・520未満（セットアップ）は圧縮／スクロールへ落とす。
- 学習画面の配分（固定部を引いた残りを問題カードと選択肢へ明示配分、次へボタン下部固定）と、Safari対策（try/catch書き換え、preserveDrawingBuffer/flush、safe-areaコンテナ、起動失敗案内）はこの体系の対象外で、従来どおり維持する。
- 検証は実ブラウザ・日本語ロケール・本番相当資産で、320×640／390×844／390×500／768×1024／1280×720／844×390横向き等の複数サイズと、セットアップ／ダッシュボード／単語帳一覧／学習（解答前・解答後）／設定の各状態を実際に表示・操作して確認する。Safari実機とAndroid実機は別途確認する。

## ローカル検証

```bash
bash scripts/run_web_tests.sh
```

このスクリプトはAndroid/Wasm共通test、Web archive validation、Room 3 repository contract test、外部リンクとWeb Speech bridgeのJavaScript回帰test、production distributionを実行する。非ASCIIのworkspace pathでKotlin/Wasm linkerが失敗する既知問題を避けるため、root Gradle scriptは該当時だけOSの一時directoryへbuild outputを移す。

ブラウザではCOOP / COEPを返すHTTP serverから起動し、最低限次を確認する。

1. 初回（空のDB）はセットアップ画面が出て、標準16冊（旧英語16冊は新規ユーザーに表示されない）を選択投入できる。既存ユーザーにも未判定の新規標準冊がある場合だけ1回表示され、完了・スキップ後は次のcatalog追加まで出ない。2026-12-31の英語入れ替えでは、新規単熟語9冊の表示と旧英単語・英熟語16冊（「（旧）」付き）の非表示をこの画面で選べる（旧冊は削除されず履歴保持、管理画面で再表示可）。既存・自作単語帳と学習履歴は変更せず、同名の自作単語帳がある標準冊は投入しない。断った単語帳は復活せず、後から設定・空状態の「標準単語帳を管理」で表示する標準単語帳を選べる（投入済みはチェックを外して非表示、入れ直して再表示。非表示でも単語帳と学習履歴は保持され、未投入はチェックで追加される）
2. 4択とタイピングで成績が更新され、再読込後も残る
3. CSV import時に単語帳名と言語を選べる
4. CSV / 学習記録ZIPを書き出し・読み戻せる
5. 2タブ目はdatabaseを開かない
6. 390×844、960×480、desktopで操作要素が欠けない
7. 日本語・簡体中国語が同梱Noto Sans SCで欠けない
8. シンプル表示（常時）、ライト／ダークのダッシュボード末尾に2つの外部リンクボタンがあり、正しいURLを新規タブで開いて元タブを保持する
9. TTSで指定localeのvoiceが選ばれ、voice一覧の遅延読込後も発声し、別言語voiceへ誤フォールバックしない
10. consoleにuncaught errorがない

## Studio Riziへstage

```bash
bash scripts/stage_web_for_pages.sh \
  /absolute/path/to/studio-rizi/website/projects/tango-pro/web
```

stage scriptはproduction bundleをbuildし、source mapを除外して同期し、全公開assetからcontent-derived build IDを作る。`build-info.json`へsource commit、build ID、base path、precache対象を記録し、同じIDをService Workerへ埋め込む。source treeがdirtyなら`sourceCommit`へ`-dirty`を付ける。公開commit確定後に再stageし、dirty表示のないbuildを公開する。

`studio-rizi/website/_headers`では `/projects/tango-pro/web/*` だけに次を指定する。

```text
Cross-Origin-Opener-Policy: same-origin
Cross-Origin-Embedder-Policy: require-corp
Cross-Origin-Resource-Policy: same-origin
X-Content-Type-Options: nosniff
```

`index.html`、`sw.js`、`build-info.json`は`no-cache`、content-hash付きWasmはimmutableとする。Service Workerのactivate処理はCache Storageの旧Tango Web cacheだけを削除し、OPFS、localStorage、Room dataを削除しない。

オフライン対応: Service Workerはinstall時にbuild-info.jsonの全資産（標準単語帳CSV・フォント・Wasm、SQLite Workerの`?vfs=opfs` / `?vfs=opfs-wl`両変種を含む）を資産ごとにリトライ付きでプリキャッシュする（1資産の失敗で全体を捨てない）。content-hash付きWasm/JSはcache-first、その他はnetwork-first→cacheフォールバック。activateでは旧`tango-pro-web-*` cacheだけを削除し、Composeのresource cache・OPFS・localStorageには触れない。保存先カードに「オフライン準備完了/準備中（件数・容量）」を表示し、不足分はオンライン時に補完取得する。一度読み込んで準備完了すれば、PWAとしてインストールした場合も含めオフラインで起動・学習できる（読み上げは端末内蔵voiceのみ）。

PWAインストール: manifest（192/512アイコン、standalone）とService Workerは既存資産。設定ダイアログの「アプリとしてインストール」は、`beforeinstallprompt`を捕捉できたChromium系、または`navigator.install()`（Chrome/Edge 158以降）がある環境でのみボタンを出す。Safariはどちらも無いため、共有メニューから「ホーム画面に追加」の案内文を表示する（apple-touch-iconとapple-mobile-web-app系metaは設定済み）。インストール済み（standalone表示）ではその旨を表示する。`navigator.storage.persist()`は起動時に要求し、結果を設定の保存先カードに表示する。

## studio-rizi側の検証

bundleの同期先は `oriyu90/studio-rizi` の `website/projects/tango-pro/web/`（Tango proは studio-rizi のプロジェクト第1号で、Web版の正規オリジンは studio-rizi.pages.dev）。`main` へのpushでCloudflare Pagesへ自動デプロイされる。yukiorita側の同じパスは studio-rizi へ301リダイレクトする。

公開後はread-onlyで次を確認する。

```bash
curl -I https://studio-rizi.pages.dev/projects/tango-pro/web/
curl -I https://studio-rizi.pages.dev/projects/tango-pro/web/sw.js
curl -s https://studio-rizi.pages.dev/projects/tango-pro/web/build-info.json
```

実際のWasm名は`build-info.json`から取得し、HTTP 200、`Content-Type: application/wasm`、COOP / COEP、ブラウザの`window.crossOriginIsolated === true`を確認する。

## ロールバック

Studio RiziのWeb bundleだけを直前の既知正常commitへ戻す。OPFSやlocalStorageを消すmigrationをService Workerへ入れない。DB schema変更が必要な場合はRoom migrationと旧bundle読込試験を先に追加し、単なるbundle rollbackで新schemaを壊さないことを確認する。

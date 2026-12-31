# Tango pro — Notice

Copyright (C) 2026 Yuki Orita.

Tango proはGNU General Public License Version 3.0で公開されています。ライセンス全文は [LICENSE](LICENSE) を参照してください。

## 免責事項 / Disclaimer of liability

本ソフトウェアは完全に「現状のまま（AS IS）」提供され、明示・黙示を問わず、商品性、特定目的への適合性、その他一切の保証を行いません。本ソフトウェアの動作、使用、使用不能、データの消失、破損、またはそれに関連して生じた直接的、間接的、偶発的、特殊的、結果的損害について、権利者および開発者は一切の責任を負いません。すべて利用者の自己責任で利用してください。

This software is provided “AS IS”, without warranty of any kind, express or implied, including merchantability, fitness for a particular purpose, and noninfringement. In no event shall the authors or copyright holders be liable for any claim, damages, or other liability arising from the software or its use.

## 主な第三者ライブラリ

本アプリは次のオープンソースライブラリを利用しており、それぞれのライセンスが適用されます。

- Android Jetpack、Jetpack Compose、Material Design 3、Room — Apache License 2.0、The Android Open Source Project / Google LLC
- Compose Multiplatform、Kotlin Standard Library、Coroutines、Serialization — Apache License 2.0、JetBrains s.r.o.およびKotlin Project contributors
- Room 3、AndroidX SQLite WebおよびSQLite Web Worker参照実装 — Apache License 2.0、The Android Open Source Project
- SQLite Wasm (`@sqlite.org/sqlite-wasm`) — SQLite Public Domain dedication
- SFX Kit by Wyzowl（Web版の効果音6点） — CC0 1.0 Universal。詳細は `webApp/src/wasmJsMain/resources/sounds/README.md`
- Noto Sans SC — SIL Open Font License 1.1、Adobe / Noto contributors。ライセンス全文は `webApp/src/commonMain/composeResources/font/OFL.txt`

`sqliteWasmWorker/worker/worker.js` はAndroidXのWeb Worker test implementationを基に、OPFS検査、エラー処理、テスト用in-memory接続を加えています。ファイル先頭のApache License 2.0表示を参照してください。

依存関係の正確なバージョンは `gradle/libs.versions.toml` を参照してください。

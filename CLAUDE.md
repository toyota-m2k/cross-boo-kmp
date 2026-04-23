このファイルは、本リポジトリで Claude Code (claude.ai/code) が作業する際のガイドラインを提供します。

## 概要

CrossBoo は Kotlin Multiplatform + Compose Multiplatform を用いた動画プレイヤーアプリで、**Android / iOS / Desktop (JVM) / Web (JS + Wasm)** を対象とする。Gradle サブプロジェクトは単一で `:composeApp` のみ。

- Kotlin 2.3.0、Compose Multiplatform 1.10.0、JVM ターゲット 21(Android は compileSdk 36 / minSdk 33)。
- ルートパッケージ: `io.github.toyota32k.kmp.crossboo`。

## よく使うコマンド

Windows では `.\gradlew.bat`、それ以外では `./gradlew` を使用。いずれもリポジトリのルートで実行する。

- Desktop 実行(ホットリロード開発): `./gradlew :composeApp:run`
- Android デバッグ APK: `./gradlew :composeApp:assembleDebug`
- Web(Wasm、推奨): `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`
- Web(JS フォールバック): `./gradlew :composeApp:jsBrowserDevelopmentRun`
- iOS: `iosApp/` を Xcode で開いて実行する。
- テスト(common): `./gradlew :composeApp:allTests`(テストは `commonTest` にのみ宣言されており、実質的な内容はまだない)。
- Desktop のネイティブ配布物(Dmg / Msi / Deb): `./gradlew :composeApp:packageDistributionForCurrentOS`

## ソースセット構成(直感に反する点)

`composeApp/build.gradle.kts` の `sourceSets` では、標準的な KMP 構成に加えて **2 つの中間ソースセット**を定義している。プラットフォーム依存コードをどこに置くかを判断する際に重要。

```
commonMain
├── nonWebMain                    (jvm + android + ios; js/wasm は含まない)
│   ├── jvmAndroidMain            (jvm + android のみ; Java 相互運用 OK)
│   │   ├── jvmMain
│   │   └── androidMain
│   └── iosMain → iosArm64Main, iosSimulatorArm64Main
└── webMain                       (js + wasm)
    ├── jsMain
    └── wasmJsMain
```

- `nonWebMain`: Chaintech の `compose-multiplatform-media-player` を配置する場所(Web では動作しないため)。
- `jvmAndroidMain`: Desktop と Android で共有する純粋な JVM / Java コード(例: `LogUtil.kt`)。
- Desktop 専用の重量級ライブラリ(JavaFX、JavaCV)は `jvmMain` に置く。
- 中間ソースセットに Kotlin ファイルを追加する場合、`composeApp/src/<セット名>/kotlin/...` 配下に配置する必要がある。

## プレイヤーアーキテクチャ(直感に反する点)

`IPlayerManager`(`view/player/PlayerManager.kt`)が共通インターフェース。各プラットフォームは `expect fun createPlayerManager()` を通じて独自の実装を提供する。実装は **3 種類**あり、現在の actual は以下のように使い分けられている。

| プラットフォーム | actual の戻り値 | 使用ライブラリ |
|---|---|---|
| Desktop (jvm) | `JvmPlayerManager` | JavaFX `MediaPlayer` + `JFXPanel` + `SwingPanel` |
| Android | `CommonPlayerManager` | kdroidfilter `composemediaplayer` |
| iOS | `CommonPlayerManager` | kdroidfilter `composemediaplayer` |
| Web (js/wasm) | `CommonPlayerManager` | kdroidfilter `composemediaplayer` |

`NonWebPlayerManager`(Chaintech)は `nonWebMain` に配線されているが、現在どの actual からも選択されていない。代替実装として保持されている状態。各実装のソースファイル冒頭に既知の問題(シーク品質、VLC 依存、スライダー更新の挙動など)がコメントで記載されているので、切り替える前に必ず確認すること。

Web の `PlayerManager.web.kt` には `createCommonPlayerManager(source)` 内で未定義の `source` を参照している箇所があり、**Web ビルドは現時点でこの行が原因で壊れている**。

## 依存性注入 (Koin)

- エントリポイント: `AppKoinModule.kt` の `appInitKoin { ... }`。各プラットフォームの `main` / `MainActivity` / `MainViewController` / `CrossBooApplication` から呼ばれる。
- プラットフォーム固有バインディングは 3 つの `expect fun ...(): Module` ファクトリで供給:
  - `platformLoggerModule()` — ロガー
  - `pfStoreModule()` — `IPfStore`(ファイル / ディレクトリピッカー、filekit のラッパー)
  - `settingsModule()` — `multiplatform-settings` の `Settings`
- `AppSettings` は `Settings` を使った単一クラスで、`util/SettingsDelegate.kt` の `SettingsDelegate` を経由する。このデリゲートは **プロパティ名をストレージキーとして使用する**ため、プロパティ名を変更すると旧キーの値が静かに孤立する点に注意。

## ファイル抽象化

`kmp/file/PfFile.kt` の `IPfFile` / `IPfDirectory` / `IPfStore` は filekit の `PlatformFile` をラップする。`IPfStore.isSupportDirectory` は Desktop / Android(true)と Web / iOS(false — ファイルピッカー必須)を区別する。`serialize()` はプラットフォーム固有の文字列を返し、`AppSettings.targetFolder` で永続化、`pf.deserialize(...)` で復元する。

## JavaFX パッケージングの罠(Desktop のみ)

`composeApp/build.gradle.kts` は JavaFX のネイティブプラットフォーム成果物を自動選択する:

- デフォルト(開発時): 現在の OS のネイティブ(`win` / `mac` / `linux`)のみを含める。開発ビルドを大幅に小さくするため。
- `package*` や `*Distribution*` タスクを実行するとき、**または** `-Pjavafx.include.all.platforms=true` を指定したときは、3 OS すべてのネイティブがバンドルされる。
- `gradle.properties` では `javafx.include.all.platforms=false` に設定されている。マルチ OS 配布物を作る目的でなければ `true` のままコミットしないこと。

## コードベースで観察されるコーディング規約

- コメントは全体を通じて日本語が使われている。既存のコメントはそのまま残し、新しいコメントは周囲のファイルのスタイルに合わせて英語または日本語で書く。
- ロギングは `UtLog("<tag>", parent, "<omissiveNamespace>")` を経由する。ライブラリコード内では `println` ではなくこのパターンを使う。
- `Seconds` は値クラスで、`Int.seconds` / `Int.ms` のヘルパを持つ(`model/Range.kt` 周辺を参照)。時間を扱うときは生の数値ではなく `Seconds` を優先する。
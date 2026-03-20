import org.gradle.kotlin.dsl.api
import org.gradle.kotlin.dsl.implementation
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.material.icons.extended)
            implementation(libs.adaptive)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.kotlinx.serialization.json)

            implementation("io.github.vinceglb:filekit-core:0.13.0")
            implementation("io.github.vinceglb:filekit-dialogs:0.13.0")
            implementation("io.github.vinceglb:filekit-dialogs-compose:0.13.0")

            api(libs.kdroid.player)

            // 設定値保存用
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.no.arg)
            // プレイリスト保存用（オプション: DataStore を使う場合）
        }

        // web (js/wasm) 以外 (jvm/android/ios)
        val nonWebMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation("network.chaintech:compose-multiplatform-media-player:1.0.53")
            }
        }
        // java (jvm/android)
        val jvmAndroidMain by creating {
            dependsOn(nonWebMain)
        }
        jvmMain {
            dependsOn(jvmAndroidMain)
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutinesSwing)
                // jvmAndroidMain に入れるべきか悩みどころ。
                // 当面、動画編集機能は デスクトップ版のみ対応予定なので、こちらに入れる。
                implementation("org.bytedeco:javacv-platform:1.5.13")

                val javaFxVersion = "21.0.2"

                // プロパティで全プラットフォームを含めるかどうかを制御
                var includeAllPlatforms = project.findProperty("javafx.include.all.platforms")?.toString()?.toBoolean() ?: false

                if (!includeAllPlatforms) {
                    // 実行中のタスクを確認して自動判定
                    includeAllPlatforms || gradle.startParameter.taskNames.any {
                        it.contains("package", ignoreCase = true) || it.contains("Distribution", ignoreCase = true)
                    }
                }

                val platforms = if (includeAllPlatforms) {
                    // フラグによる指定または、配布タスク実行時: 全プラットフォーム
                    println("JavaFX: Including all platforms for distribution")
                    listOf("win", "mac", "linux")
                } else {
                    // 開発時: 現在のプラットフォームのみ
                    val osName = System.getProperty("os.name").lowercase()
                    val platform = when {
                        osName.contains("win") -> "win"
                        osName.contains("mac") -> "mac"
                        osName.contains("linux") -> "linux"
                        else -> throw GradleException("Unsupported OS: $osName")
                    }
                    println("JavaFX: Including only current platform: $platform")
                    listOf(platform)
                }

                listOf("base", "graphics", "controls", "media", "swing").forEach { module ->
                    platforms.forEach { platform ->
                        implementation("org.openjfx:javafx-$module:$javaFxVersion:$platform")
                    }
                }
            }
        }
        androidMain {
            dependsOn(jvmAndroidMain)
            dependencies {
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.androidx.activity.compose)
                api(libs.koin.android)
            }
        }
        iosMain {
            dependsOn(nonWebMain)
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }
        webMain {
            dependsOn(commonMain.get())
//            dependencies {
//                implementation("org.jetbrains.kotlinx:kotlinx-html-js:0.11.0")
//                implementation("org.jetbrains.kotlin-wrappers:kotlin-browser:1.0.0-pre.835")
//            }
        }
        jsMain {
            dependsOn(webMain.get())
        }
        wasmJsMain {
            dependsOn(webMain.get())
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "io.github.toyota32k.kmp.crossboo"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "io.github.toyota32k.kmp.crossboo"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "io.github.toyota32k.kmp.crossboo.MainKt"

        // JVMの引数を追加
        jvmArgs += listOf(
            // エラーログを詳細に出力
            "-XX:+PrintGCDetails",
            "-XX:+UnlockDiagnosticVMOptions",
            // クラッシュ時にヒープダンプを作成
            "-XX:+HeapDumpOnOutOfMemoryError",
            "-XX:HeapDumpPath=./crash-dump.hprof",
            // エラーログファイルを作成
            "-XX:ErrorFile=./hs_err_pid%p.log",
            // スタックトレースを詳細に表示
            "-XX:+ShowCodeDetailsInExceptionMessages",
            // デバッグ情報を有効化
            "-XX:+PrintCommandLineFlags"
        )
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "io.github.toyota32k.kmp.crossboo"
            packageVersion = "1.0.0"
        }
    }
}
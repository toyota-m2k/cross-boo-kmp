package io.github.toyota32k.kmp.crossboo.di

import com.russhwolf.settings.Settings
import com.russhwolf.settings.StorageSettings
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun settingsModule(): Module = module {
    single<Settings> {
        // Wasm では外部 JavaScript 関数を使用して localStorage にアクセス
        StorageSettings()
    }
}
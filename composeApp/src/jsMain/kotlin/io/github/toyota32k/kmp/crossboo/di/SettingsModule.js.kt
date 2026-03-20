package io.github.toyota32k.kmp.crossboo.di

import com.russhwolf.settings.Settings
import com.russhwolf.settings.StorageSettings
import kotlinx.browser.localStorage
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun settingsModule(): Module = module {
    single<Settings> {
        StorageSettings(localStorage)
    }
}
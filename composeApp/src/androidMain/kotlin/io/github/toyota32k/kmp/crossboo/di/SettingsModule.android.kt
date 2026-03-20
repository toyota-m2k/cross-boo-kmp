package io.github.toyota32k.kmp.crossboo.di

import android.content.Context
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun settingsModule(): Module = module {
    single<Settings> {
        val context: Context = androidContext()
        val sharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        SharedPreferencesSettings(sharedPreferences)
    }
}

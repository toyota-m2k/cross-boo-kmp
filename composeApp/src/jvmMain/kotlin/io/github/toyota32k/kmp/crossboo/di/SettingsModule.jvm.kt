package io.github.toyota32k.kmp.crossboo.di

import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module
import java.util.prefs.Preferences

actual fun settingsModule(): Module = module {
    single<Settings> {
        val preferences = Preferences.userRoot().node("io.github.toyota32k.kmp.crossboo")
        PreferencesSettings(preferences)
    }
}

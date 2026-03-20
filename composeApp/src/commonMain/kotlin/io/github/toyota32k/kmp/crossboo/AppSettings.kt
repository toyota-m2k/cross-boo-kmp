package io.github.toyota32k.kmp.crossboo

import com.russhwolf.settings.Settings
import io.github.toyota32k.kmp.util.SettingsDelegate

class AppSettings(private val settings: Settings) {
    val delegate = SettingsDelegate(settings)
    var targetFolder: String? by delegate.prefNullable()
}

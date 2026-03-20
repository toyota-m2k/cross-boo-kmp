package io.github.toyota32k.kmp.crossboo

import io.github.toyota32k.kmp.crossboo.di.settingsModule
import io.github.toyota32k.kmp.file.pfStoreModule
import io.github.toyota32k.kmp.util.platformLoggerModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.module

val appModule = module {
//    includes(platformLoggerModule())
    single { AppSettings(get()) }
}

fun appInitKoin(appDeclaration: KoinApplication.() -> Unit) {
    startKoin {
        appDeclaration()
        modules(
            platformLoggerModule(),
            pfStoreModule(),
            settingsModule(),
            appModule)
    }
}
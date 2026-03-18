package io.github.toyota32k.kmp.crossboo

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class CrossBooApplication: Application() {
    override fun onCreate() {
        super.onCreate()

        appInitKoin {
            androidLogger()
            androidContext(this@CrossBooApplication)
        }
    }
}
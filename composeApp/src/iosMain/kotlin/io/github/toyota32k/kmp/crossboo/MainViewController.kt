package io.github.toyota32k.kmp.crossboo

import androidx.compose.ui.window.ComposeUIViewController
import org.koin.core.logger.Level
import org.koin.core.logger.PrintLogger

fun MainViewController() {
    appInitKoin {
        logger(PrintLogger(Level.INFO))
    }
    ComposeUIViewController { App() }
}
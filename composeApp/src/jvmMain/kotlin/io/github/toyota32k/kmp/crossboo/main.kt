package io.github.toyota32k.kmp.crossboo

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.toyota32k.kmp.util.ConsoleEncoding
import org.koin.core.logger.Level
import org.koin.core.logger.PrintLogger

fun main() = application {
    // exitApplication への参照を保持
    val exitApp = ::exitApplication

    // グローバル例外ハンドラを設定
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        System.err.println("=".repeat(80))
        System.err.println("FATAL ERROR in thread: ${thread.name}")
        System.err.println("=".repeat(80))
        throwable.printStackTrace(System.err)
        System.err.println("=".repeat(80))
        exitApp()
    }
    ConsoleEncoding.fix()
    appInitKoin {
        logger(PrintLogger(Level.INFO))
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "CrossBoo",
    ) {
        App()
    }
}
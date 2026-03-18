package io.github.toyota32k.kmp.crossboo

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import org.koin.core.logger.EmptyLogger

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    appInitKoin {
        logger(EmptyLogger())
    }
    ComposeViewport {
        App()
    }
}
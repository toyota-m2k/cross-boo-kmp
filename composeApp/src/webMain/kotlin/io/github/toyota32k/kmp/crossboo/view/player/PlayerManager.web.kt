package io.github.toyota32k.kmp.crossboo.view.player

actual fun createPlayerManager(): IPlayerManager {
    return createCommonPlayerManager(source)
}
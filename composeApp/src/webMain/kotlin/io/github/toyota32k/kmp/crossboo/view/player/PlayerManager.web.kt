package io.github.toyota32k.kmp.crossboo.view.player

import io.github.toyota32k.kmp.boo.bookmp.model.IMediaItem
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterList

actual fun createPlayerManager(): IPlayerManager {
    return createCommonPlayerManager(source)
}
package io.github.toyota32k.kmp.crossboo.model

import io.github.toyota32k.kmp.file.IPfDirectory

interface IMediaSource {
    val mediaList: List<IMediaItem>
}
interface ILocalMediaSource : IMediaSource {
    val parent: IPfDirectory?
}

object EmptyMediaSource : IMediaSource {
    override val mediaList: List<IMediaItem> = emptyList()
}
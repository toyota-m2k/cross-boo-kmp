package io.github.toyota32k.kmp.crossboo.model

import io.github.toyota32k.kmp.file.IPfDirectory
import io.github.toyota32k.kmp.file.IPfStore
import io.github.vinceglb.filekit.dialogs.FileKitType
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.collections.isNullOrEmpty

class MediaSource(override val mediaList: List<IMediaItem>) : IMediaSource {
    private class LocalMediaSource(ms: MediaSource, override val parent: IPfDirectory?) : ILocalMediaSource, IMediaSource by ms

    companion object:KoinComponent {
        private val videoExtensions = setOf("mp4", "mkv", "mov", "avi", "webm")
        suspend fun getLocalSource(): ILocalMediaSource? {
            val pf: IPfStore = get()
            val directory: IPfDirectory?
            val list = if (pf.isSupportDirectory) {
                directory = pf.pickDirectory("Video Files")
                directory?.children
            } else {
                directory = null
                pf.pickFiles("Video Files", FileKitType.Video)
            }?.filter {
                !it.isDirectory && videoExtensions.contains(it.extension)
            }?.map {
                MediaFileItem(it.name, it.nameWithoutExtension, it)
            }
            if (list.isNullOrEmpty()) {
                return null
            }
            return LocalMediaSource(MediaSource(list), directory)
        }

        fun listLocalFilesIn(path: String): ILocalMediaSource? {
            val pf: IPfStore = get()
            val file = pf.deserialize(path) ?: return null
            val list = if (file is IPfDirectory) {
                file.children
            } else {
                listOf(file)
            }.filter {
                !it.isDirectory && videoExtensions.contains(it.extension)
            }.map {
                MediaFileItem(it.name, it.nameWithoutExtension, it)
            }
            if (list.isEmpty()) {
                return null
            }
            return LocalMediaSource(MediaSource(list), file as? IPfDirectory)
        }
    }
}
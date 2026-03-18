package io.github.toyota32k.kmp.file

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.isDirectory
import io.github.vinceglb.filekit.list
import io.github.vinceglb.filekit.path
import org.koin.core.module.Module
import org.koin.dsl.module

class JvmPfStore(override val isSupportDirectory: Boolean=true) : IPfStore {
    class JvmPfFile(override val platformFile: PlatformFile) : IPfFile {
        override val path: String
            get() = platformFile.path
    }
    class JvmPfDirectory(override val platformFile: PlatformFile) : IPfDirectory {
        override val path: String
            get() = platformFile.path

        override val children: List<IPfFile>
            get() {
                if (!platformFile.isDirectory()) return emptyList()
                var result: List<IPfFile>? = null
                platformFile.list { list->
                    result = list.map { if(it.isDirectory()) JvmPfDirectory(it) else JvmPfFile(it) }
                }
                return result ?: emptyList()
            }
    }
    override suspend fun pickDirectory(title:String): IPfDirectory? {
        val dir = FileKit.openDirectoryPicker(title) ?: return null
        return JvmPfDirectory(dir)
    }

    override suspend fun pickFiles(title:String, type: FileKitType): List<IPfFile>? {
        return FileKit.openFilePicker(type, mode = FileKitMode.Multiple(), title,) ?.map {
            JvmPfFile(it)
        }
    }
}

actual fun pfStoreModule(): Module = module {
    single<IPfStore> { JvmPfStore() }
}
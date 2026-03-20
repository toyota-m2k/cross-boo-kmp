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

class IOSPfStore(override val isSupportDirectory: Boolean=true) : IPfStore {
    abstract class IOSAbsPfFile(override val platformFile: PlatformFile, override val isDirectory: Boolean) : IPfFile {
        override val path: String
            get() = platformFile.path
        override fun serialize(): String {
            return platformFile.path
        }
    }
    class IOSPfFile(platformFile: PlatformFile) : IOSAbsPfFile(platformFile, false)

    class IOSPfDirectory(platformFile: PlatformFile) : IOSAbsPfFile(platformFile, true), IPfDirectory {
        override val children: List<IPfFile>
            get() {
                if (!platformFile.isDirectory()) return emptyList()
                var result: List<IPfFile>? = null
                platformFile.list { list->
                    result = list.map { if(it.isDirectory()) IOSPfDirectory(it) else IOSPfFile(it) }
                }
                return result ?: emptyList()
            }
    }
    override suspend fun pickDirectory(title:String): IPfDirectory? {
        val dir = FileKit.openDirectoryPicker() ?: return null
        return IOSPfDirectory(dir)
    }

    override suspend fun pickFiles(title:String, type: FileKitType): List<IPfFile>? {
        return FileKit.openFilePicker(type, mode = FileKitMode.Multiple() ) ?.map {
            IOSPfFile(it)
        }
    }

    override fun deserialize(serializedString: String): IPfFile {
        return PlatformFile(serializedString).run {
            if (isDirectory()) {
                IOSPfDirectory(this)
            } else {
                IOSPfDirectory(this)
            }
        }

    }
}

actual fun pfStoreModule(): Module = module {
    single { IOSPfStore() }
}

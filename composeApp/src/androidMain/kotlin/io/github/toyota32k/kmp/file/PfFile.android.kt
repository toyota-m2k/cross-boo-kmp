package io.github.toyota32k.kmp.file

import android.content.Intent
import android.net.Uri
import io.github.toyota32k.kmp.util.UtLog
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.context
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.isDirectory
import io.github.vinceglb.filekit.list
import io.github.vinceglb.filekit.path
import org.koin.core.module.Module
import org.koin.dsl.module

class AndroidPfStore(override val isSupportDirectory: Boolean=true) : IPfStore {
    abstract class AndroidPfAbsFile(override val platformFile: PlatformFile, override val isDirectory: Boolean) : IPfFile {
        override val path: String
            get() = platformFile.path
        override fun serialize(): String {
            (platformFile.androidFile as? AndroidFile.UriWrapper)?.apply {
                FileKit.context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            return platformFile.path
        }
    }

    class AndroidPfFile(platformFile: PlatformFile) : AndroidPfAbsFile(platformFile,false)

    val logger = UtLog("Android:FileStore", null, "io.github.toyota32k.kmp.file.")

    class AndroidPfDirectory(platformFile: PlatformFile) : AndroidPfAbsFile(platformFile, true), IPfDirectory {
        override val children: List<IPfFile>
            get() {
                if (!platformFile.isDirectory()) return emptyList()
                var result: List<IPfFile>? = null
                platformFile.list { list->
                    result = list.map { if(it.isDirectory()) AndroidPfDirectory(it) else AndroidPfFile(it) }.toList()
                }
                return result ?: emptyList()
            }
    }
    override suspend fun pickDirectory(title:String): IPfDirectory? {
        val dir = FileKit.openDirectoryPicker() ?: return null
        return AndroidPfDirectory(dir)
    }

    override suspend fun pickFiles(title:String, type: FileKitType): List<IPfFile>? {
        return FileKit.openFilePicker(type, mode = FileKitMode.Multiple()) ?.map {
            AndroidPfFile(it)
        }
    }

    override fun deserialize(serializedString: String): IPfFile? {
        return try {
            PlatformFile(serializedString).run {
                if (isDirectory()) {
                    AndroidPfDirectory(this)
                } else {
                    AndroidPfFile(this)
                }
            }
        } catch(e:Throwable) {
            logger.error(e)
            null
        }
    }
}

actual fun pfStoreModule(): Module = module {
    single<IPfStore> { AndroidPfStore() }
}

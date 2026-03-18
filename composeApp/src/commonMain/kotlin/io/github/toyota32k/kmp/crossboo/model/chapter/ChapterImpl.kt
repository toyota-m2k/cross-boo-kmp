package io.github.toyota32k.kmp.boo.bookmp.model.chapter

import io.github.toyota32k.kmp.util.UtLog
import kotlinx.serialization.Serializable

@Serializable
data class Chapter(
    override val position: Float,
    override val label: String = "",
    override val skip: Boolean = false
) : IChapter {
    constructor(src:IChapter, position:Float=src.position, label:String=src.label, skip:Boolean=src.skip):this(src.position, src.label, src.skip)
    companion object {
        val logger = UtLog("Chapter", null, "io.github.toyota32k.kmp.boo.bookmp.model.")
        val zero = Chapter(0f)
    }
}

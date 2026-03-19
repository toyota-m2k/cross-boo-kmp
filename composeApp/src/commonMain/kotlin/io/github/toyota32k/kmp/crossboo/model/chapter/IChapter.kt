package io.github.toyota32k.kmp.crossboo.model.chapter

import io.github.toyota32k.kmp.crossboo.model.Range
import io.github.toyota32k.kmp.crossboo.model.Seconds
import kotlinx.coroutines.flow.StateFlow

interface IChapter {
    val position: Seconds
    val label:String
    val skip:Boolean
}

data class NeighborChapter(val prev:Int, val hit:Int, val next:Int) {
    companion object {
        val empty = NeighborChapter(-1,-1,-1)
    }
    private fun getChapterAt(index:Int, chapters:List<IChapter>):IChapter? {
        if(index<0||chapters.size<=index) return null
        return chapters[index]
    }
    fun getPrevChapter(chapterList:IChapterList):IChapter? {
        return getChapterAt(prev, chapterList.chapters)
    }
    fun getHitChapter(chapterList:IChapterList) :IChapter? {
        return getChapterAt(hit, chapterList.chapters)
    }
    fun getNextChapter(chapterList:IChapterList):IChapter? {
        return getChapterAt(next, chapterList.chapters)
    }
}

interface IRangeSource {
    /**
     * 有効な範囲リストを取得
     */
    fun enabledRanges(trimming: Range = Range.Companion.empty) : List<Range>

    /**
     * 無効な範囲リストを取得
     */
    fun disabledRanges(trimming: Range = Range.Companion.empty) : List<Range>
}

interface IChapterList : IRangeSource {
    val chapters:List<IChapter>
//    val duration: Seconds

    fun setup(duration: Seconds)
    fun clear()
    fun normalize(position: Seconds, min: Float=0f, max: Float=1f): Float
    fun unnormalize(position: Float, min: Float=0f, max: Float=1f): Seconds

    fun prev(current: Seconds) : IChapter?
    fun next(current: Seconds) : IChapter?
    fun getChapterAround(position: Seconds):IChapter?
    fun getNeighborChapters(pivot: Seconds): NeighborChapter

    fun indexOf(position: Seconds):Int
    val isEmpty:Boolean
        get() = chapters.isEmpty() || (chapters.size==1 && chapters[0].position==Seconds.zero && !chapters[0].skip)

    val isNotEmpty:Boolean get() = !isEmpty

    fun adjustWithEnabledRanges(enabledRanges:List<Range>):List<IChapter>

    fun listSnapshot(): IChapterListSnapshot

    object Empty : IChapterList, IRangeSource {
        override val chapters: List<IChapter>
            get() = emptyList()

        override fun setup(duration: Seconds) {
        }

        override fun clear() {
        }
        override fun normalize(position: Seconds, min: Float, max: Float): Float {
            return 0f
        }
        override fun unnormalize(position: Float, min: Float, max: Float): Seconds {
            return Seconds.zero
        }

        override fun prev(current: Seconds): IChapter? {
            return null
        }

        override fun next(current: Seconds): IChapter? {
            return null
        }


        override fun getChapterAround(position: Seconds): IChapter? {
            return null
        }

        override fun enabledRanges(trimming: Range): List<Range> {
            return emptyList()
        }

        override fun disabledRanges(trimming: Range): List<Range> {
            return emptyList()
        }

        override fun getNeighborChapters(pivot: Seconds): NeighborChapter {
            return NeighborChapter.empty
        }

        override fun indexOf(position: Seconds): Int {
            return -1
        }

        override fun adjustWithEnabledRanges(enabledRanges:List<Range>):List<IChapter> {
            return emptyList()
        }

        override fun listSnapshot(): IChapterListSnapshot {
            return object : IChapterListSnapshot {
                override val chapters: List<IChapter> = emptyList()
                override val rangeSource: IRangeSource = this@Empty
            }
        }
    }
}

fun IChapterList.indexOf(chapter: IChapter):Int
        = indexOf(chapter.position)
fun IChapterList.chapterAt(index:Int): IChapter? {
    if(index<0 || chapters.size<=index) return null
    return chapters[index]
}
fun IChapterList.chapterOn(position:Seconds):IChapter? {
    val i = indexOf(position)
    if(i<0) return null
    return chapterAt(i)
}

interface IMutableChapterList : IChapterList {
    fun initChapters(chapters:List<IChapter>)

    /**
     * チャプターを挿入
     *
     * @param position  挿入位置
     * @param label チャプター名（任意）
     * @param skip false: スキップしない / true:スキップする / null: 挿入位置の状態を継承
     * @return  true: 挿入した / 挿入できなかった
     */
    fun addChapter(position: Seconds, label:String="", skip:Boolean?=null):Boolean

    /**
     * チャプターの属性を変更
     *
     * @param position  挿入位置
     * @param label チャプター名 / nullなら変更しない
     * @param skip false: スキップしない / true:スキップする / null: 変更しない
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない、or 属性が変化しない）
     */
    fun updateChapter(position: Seconds, label:String?=null, skip:Boolean?=null):Boolean
    fun updateChapterAt(index:Int, label: String?, skip:Boolean?=null):Boolean

    /**
     * チャプターを削除する
     * @param index 削除するチャプターのindex
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない　or 削除禁止の先頭チャプター）
     */
    fun removeChapterAt(index:Int):Boolean

    val flow: StateFlow<IChapterListSnapshot>
//    val modifiedListener: Listeners<Unit>
//
    fun invalidate()
}

fun IMutableChapterList.addChapter(chapter:IChapter):Boolean
        = addChapter(chapter.position, chapter.label, chapter.skip)
fun IMutableChapterList.updateChapter(chapter:IChapter, label:String?=null, skip:Boolean?=null):Boolean
        = updateChapter(chapter.position, label, skip)
fun IMutableChapterList.updateChapter(chapter:IChapter):Boolean
        = updateChapter(chapter.position, chapter.label, chapter.skip)

fun IMutableChapterList.skipChapter(position:Seconds, skip: Boolean):Boolean {
    return updateChapter(position, null, skip)
}
fun IMutableChapterList.skipChapter(chapter: IChapter, skip: Boolean):Boolean
        = skipChapter(chapter.position, skip)

fun IMutableChapterList.removeChapter(position:Seconds):Boolean {
    val index = indexOf(position)
    if(index<=0) return false       // index 0 は削除禁止
    return removeChapterAt(index)
}


interface IChapterListSnapshot {
    val chapters:List<IChapter>
    val rangeSource: IRangeSource
}
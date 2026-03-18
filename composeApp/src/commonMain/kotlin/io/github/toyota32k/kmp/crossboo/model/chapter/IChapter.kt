package io.github.toyota32k.kmp.boo.bookmp.model.chapter

import io.github.toyota32k.kmp.boo.bookmp.model.Range
import kotlinx.coroutines.flow.StateFlow

interface IChapter {
    val position:Float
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
    fun enabledRanges(trimming: Range = Range.Companion.empty, duration: Float) : List<Range>
    fun disabledRanges(trimming: Range = Range.Companion.empty, duration:Float) : List<Range>
}

interface IChapterList : IRangeSource {
    val chapters:List<IChapter>
    fun prev(current:Float) : IChapter?
    fun next(current:Float) : IChapter?
    fun getChapterAround(position:Float):IChapter?
    fun getNeighborChapters(pivot:Float): NeighborChapter

    fun indexOf(position:Float):Int
    val isEmpty:Boolean
        get() = chapters.isEmpty() || (chapters.size==1 && chapters[0].position==0f && !chapters[0].skip)

    val isNotEmpty:Boolean get() = !isEmpty

    fun adjustWithEnabledRanges(enabledRanges:List<Range>):List<IChapter>

    fun listSnapshot(): IChapterListSnapshot

    object Empty : IChapterList, IRangeSource {
        override val chapters: List<IChapter>
            get() = emptyList()

        override fun prev(current: Float): IChapter? {
            return null
        }

        override fun next(current: Float): IChapter? {
            return null
        }


        override fun getChapterAround(position: Float): IChapter? {
            return null
        }

        override fun enabledRanges(trimming: Range, duration: Float): List<Range> {
            return emptyList()
        }

        override fun disabledRanges(trimming: Range, duration:Float): List<Range> {
            return emptyList()
        }

        override fun getNeighborChapters(pivot: Float): NeighborChapter {
            return NeighborChapter.empty
        }

        override fun indexOf(position: Float): Int {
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
fun IChapterList.chapterOn(position:Float):IChapter? {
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
    fun addChapter(position: Float, label:String="", skip:Boolean?=null):Boolean

    /**
     * チャプターの属性を変更
     *
     * @param position  挿入位置
     * @param label チャプター名 / nullなら変更しない
     * @param skip false: スキップしない / true:スキップする / null: 変更しない
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない、or 属性が変化しない）
     */
    fun updateChapter(position: Float, label:String?=null, skip:Boolean?=null):Boolean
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

fun IMutableChapterList.skipChapter(position:Float, skip: Boolean):Boolean {
    return updateChapter(position, null, skip)
}
fun IMutableChapterList.skipChapter(chapter: IChapter, skip: Boolean):Boolean
        = skipChapter(chapter.position, skip)

fun IMutableChapterList.removeChapter(position:Float):Boolean {
    val index = indexOf(position)
    if(index<=0) return false       // index 0 は削除禁止
    return removeChapterAt(index)
}


interface IChapterListSnapshot {
    val chapters:List<IChapter>
    val rangeSource: IRangeSource
}
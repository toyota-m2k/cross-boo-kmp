package io.github.toyota32k.kmp.boo.bookmp.model.chapter

import io.github.toyota32k.kmp.boo.bookmp.model.Range
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.boo.bookmp.model.isNullOrEmpty
import io.github.toyota32k.kmp.util.UtSortedList
import io.github.toyota32k.kmp.util.onTrue
import io.github.toyota32k.utils.UtSorter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlin.math.abs

open class ChapterList(list: List<IChapter>) : IChapterList {
    protected val sortedList = UtSortedList(
        list as? MutableList<IChapter> ?: list.toMutableList(),
        actionOnDuplicate = UtSorter.ActionOnDuplicate.REJECT,
        comparator = ::chapterComparator
    )
    private val workPosition = UtSorter.Position()
    protected val workChapter = DmyChapter()  // 検索用のダミー
    protected class DmyChapter:IChapter {
        override var position: Float = 0f
        override val label: String = ""
        override val skip: Boolean = false
        fun at(p:Float) : IChapter {
            position = p
            return this
        }
    }

    companion object {
        fun chapterComparator(x:IChapter, y:IChapter):Int {
            val d = x.position - y.position
            return if(d<0) -1 else if(d>0) 1 else 0
        }
        val logger = Chapter.logger
        var MIN_CHAPTER_INTERVAL = 0.5f // チャプターとチャプターの間隔の最小値（500ms） ... 利用者側から設定できるようvarにしておく
    }

    init {
        // 先頭チャプターは必ず存在し削除できないこととする。
        if(sortedList.isEmpty() || sortedList[0].position>0f) {
            sortedList.add(Chapter.zero)
        }
    }


    override val chapters: List<IChapter>
        get() = sortedList


    fun reset() {
        sortedList.clear()
        sortedList.add(Chapter.zero)  // 先頭チャプターは必ず存在し削除できないこととする。
    }

    fun serialize(): String {
        val list:List<Chapter> = sortedList.map { it as? Chapter ?: Chapter(it) }
        return Json.encodeToString(list)
    }

    fun deserialize(json:String?) {
        if(json.isNullOrEmpty()) {
            reset()
            return
        }
        try {
            val list = Json.decodeFromString<List<Chapter>>(json)
            sortedList.clear()
            sortedList.addAll(list)
            if(sortedList.isEmpty() || sortedList[0].position>0) {
                sortedList.add(Chapter.zero)
            }
        } catch(e:Throwable) {
            logger.error(e)
            reset()
        }
    }

    override fun prev(current: Float): IChapter? {
        sortedList.sorter.findPosition(workChapter.at(current), workPosition)
        return if(0<=workPosition.prev&&workPosition.prev<sortedList.size) sortedList[workPosition.prev] else null
    }

    override fun next(current: Float): IChapter? {
        sortedList.sorter.findPosition(workChapter.at(current), workPosition)
        return if(0<=workPosition.next&&workPosition.next<sortedList.size) sortedList[workPosition.next] else null
    }

    fun NeighborChapter.prevChapter():IChapter? {
        return if(0<=prev&&prev<sortedList.size) sortedList[prev] else null
    }
    fun NeighborChapter.nextChapter():IChapter? {
        return if(0<=next&&next<sortedList.size) sortedList[next] else null
    }
    fun NeighborChapter.hitChapter():IChapter? {
        return if(0<=hit&&hit<sortedList.size) sortedList[hit] else null
    }

    override fun getNeighborChapters(pivot:Float): NeighborChapter {
        val count:Int = sortedList.size
        fun clipIndex(index:Int):Int {
            return if(index in 0 until count) index else -1
        }
        for (i in 0 until count) {
            if(pivot == sortedList[i].position) {
                // ヒットした
                return NeighborChapter(i-1, i, clipIndex(i + 1))
            }
            if(pivot<sortedList[i].position) {
                return NeighborChapter(i-1, -1, i)
            }
        }
        return NeighborChapter(count-1,-1,-1)
    }
    override fun indexOf(position: Float): Int {
        return sortedList.sorter.find(workChapter.at(position))
    }

    override fun getChapterAround(position:Float):IChapter? {
        val neighbor = getNeighborChapters(position)
        neighbor.hitChapter()?.apply {
            return this
        }
        neighbor.prevChapter()?.apply {
            return this
        }
        //throw java.lang.IllegalStateException("no chapters around $position")
        return null
    }

    fun enabledRangesNoTrimming(duration:Float) = sequence {
        var skipping = false
        var checking = 0f
        for(r in sortedList) {
            if(skipping != r.skip) {
                if(r.skip) {
                    // enabled --> disabled at r.position
                    skipping = true
                    if (checking < r.position) {
                        yield(Range(checking.seconds, r.position.seconds))
                        checking = r.position
                    }
                } else {
                    // disabled --> enabled at r.position
                    skipping = false
                    checking = r.position
                }
            }
        }
        if(!skipping) {
            yield(Range(checking.seconds, duration.seconds))
        }
    }

    private fun enabledRangesWithTrimming(trimming: Range, duration:Float) = sequence {
        for(r in enabledRangesNoTrimming(duration)) {
            if(r.end>0 && r.end < trimming.start) {
                // 有効領域 r が、trimming.start によって無効化されるのでスキップ
                //   s         e
                //   |--- r ---|
                // ...............|--- trimming ---
                continue
            } else if(trimming.end>0L && trimming.end<r.start) {
                // 有効領域 r が、trimming.end によって無効化されるのでスキップ
                //                                    s         e
                //                                    |--- r ---|
                // ...............|--- trimming ---|....
                continue
            } else if (r.start <trimming.start) {
                // 有効領域 r の後半が trimming 範囲と重なる
                //   s         e
                //   |--- r ---|
                // ......| --- trimming ---|
                if(r.end>0 && trimming.contains(r.end)) {
                    yield(Range(trimming.s, r.e))
                }
                // trimming 範囲全体が、有効領域 rに含まれる
                //   s         e
                //   |--- r --------------------|
                // ......| --- trimming ---|
                else {
                    yield(trimming)
                }
            } else { // trimming.start < r.start
                // 有効領域 r の前半が trimming の範囲と重なる
                //                   s         e
                //                   |--- r ---|
                // ......| --- trimming ---|
                if(trimming.end>0L && r.contains(trimming.e)) {
                    yield(Range(r.s, trimming.e))
                }
                // 有効範囲 r 全体が　trimming範囲に含まれる
                //           s         e
                //           |--- r ---|
                // ......| --- trimming ---|
                else {
                    yield(r)
                }
            }
        }
    }

    private fun enabledRangesSub(trimming: Range?, duration:Float): Sequence<Range> {
        return if(trimming.isNullOrEmpty()) {
            enabledRangesNoTrimming(duration)
        } else {
            enabledRangesWithTrimming(trimming, duration)
        }
    }

    private fun disabledRangesSub(enabledRanges:List<Range>, duration:Float)= sequence {
        var checking = 0f
        for(r in enabledRanges) {
            if(checking<r.start) {
                yield(Range(checking.seconds, r.s))
            }
            checking = r.end
            if(checking==0f) {
                return@sequence // 残りは最後まで有効（これ以降、無効領域はない）
            }
        }
        yield(Range(checking.seconds, duration.seconds))
    }

    inner class RangeCache: IRangeSource {
        private var mEnabledRange:List<Range>? = null
        private var mDisabledRange:List<Range>? = null
        private var mTrimming: Range = Range.empty
        private var mDuration: Float = 0f

        fun invalidate() {
            mEnabledRange = null
            mDisabledRange = null
            mTrimming = Range.empty
        }

        override fun enabledRanges(trimming: Range, duration:Float):List<Range> {
            if(mTrimming!==trimming||duration!=mDuration) {
                mEnabledRange = null
                mDisabledRange = null
                mTrimming = trimming
                mDuration = duration
            }
            return mEnabledRange ?: enabledRangesSub(trimming, duration).toList().apply { mEnabledRange = this }
        }

        override fun disabledRanges(trimming: Range, duration: Float):List<Range> {
            if(mTrimming!==trimming||duration!=mDuration) {
                mEnabledRange = null
                mDisabledRange = null
                mTrimming = trimming
                mDuration = duration
            }
            return mDisabledRange ?: disabledRangesSub(this@RangeCache.enabledRanges(trimming,duration),duration).toList().apply { mDisabledRange = this }
        }
    }
    protected val rangeCache by lazy { RangeCache() }

    override fun enabledRanges(trimming: Range, duration:Float) :List<Range> {
        return rangeCache.enabledRanges(trimming, duration)
    }

    override fun disabledRanges(trimming: Range, duration: Float): List<Range> {
        return rangeCache.disabledRanges(trimming, duration)
    }

    override fun adjustWithEnabledRanges(enabledRanges: List<Range>): List<IChapter> {
        // result: addChapterのロジックを利用するため、MutableChapterListを使う
        val list = MutableChapterList()

        // まず、enabledRangesのソースとなったChapterを復元する。
        // ただし、enabledRangesは、converterによって補正されている可能性があるので、ある程度の threshold (1.5secとした）内で最も近いものを探す。
        fun closestChapterAt(pos:Float):IChapter? {
            var delta = Float.MAX_VALUE
            var candidate:IChapter? = null
            for(c in chapters) {
                if(!c.skip) {
                    val d = abs(c.position-pos)
                    if(d<delta) {
                        delta = d
                        candidate = c
                    }
                }
            }
            return if(delta<1500) candidate else null
        }
        val consumedChapters = mutableSetOf<IChapter>()
        var start = 0f
        for(r in enabledRanges) {
            val cs = closestChapterAt(r.start)
            val ce = closestChapterAt(r.end)
            list.addChapter(start, cs?.label?:"", false)
            if(cs!=null) consumedChapters.add(cs)
            if(ce!=null) consumedChapters.add(ce)
            if(r.end<=0L) break
            start += (r.end - r.start)
        }

        // enabledRangesと関係のない真のChapterを復元する
        for(c in chapters) {
            if(!c.skip && !consumedChapters.contains(c)) {
                start = 0f
                for(r in enabledRanges) {
                    if(r.contains(c.position)) {
                        list.addChapter(start+c.position-r.start, c.label, false)
                        break
                    }
                    if(r.end<=0f) break
                    start += (r.end - r.start)
                }
            }
        }
        return list.chapters
    }
    class ListSnapshot (override val chapters:List<IChapter>, override val rangeSource: IRangeSource) : IChapterListSnapshot
    override fun listSnapshot(): IChapterListSnapshot {
        return ListSnapshot( chapters, rangeCache)
    }
}

class MutableChapterList(initialList:List<IChapter> = emptyList()) : ChapterList(initialList), IMutableChapterList {
    private var flowSource: MutableStateFlow<IChapterListSnapshot>? = null
    override val flow: StateFlow<IChapterListSnapshot>
        get() {
            return flowSource ?: MutableStateFlow(listSnapshot()).apply { flowSource = this }
        }

    override fun initChapters(chapters: List<IChapter>) {
        sortedList.clear()
        chapters.forEach {
            addChapter(it.position, it.label, it.skip)
        }
        invalidate()
    }

    /**
     * チャプターを挿入
     *
     * @param position  挿入位置
     * @param label チャプター名（任意）
     * @param skip false: スキップしない / true:スキップする / null: 挿入位置の状態を継承
     * @return  true: 挿入した / 挿入できなかった
     */
    override fun addChapter(position:Float, label:String, skip:Boolean?):Boolean {
        val neighbor = getNeighborChapters(position)
        if(neighbor.hit==0 && position == 0f) {
            sortedList[0] = Chapter(0f, label, skip?:false)
        }
        if(neighbor.hit>0) {
            return false
        }
        if(neighbor.prevChapter()?.let{ position - it.position < MIN_CHAPTER_INTERVAL } == true) {
            return false
        }
        if(neighbor.nextChapter()?.let { it.position - position < MIN_CHAPTER_INTERVAL } == true ) {
            return false
        }
        return sortedList.add(Chapter(position,label,skip?:neighbor.prevChapter()?.skip?:false)).onTrue(::invalidate)
    }

    /**
     * チャプターの属性を変更
     *
     * @param position  挿入位置
     * @param label チャプター名 / nullなら変更しない
     * @param skip false: スキップしない / true:スキップする / null: 変更しない
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない、or 属性が変化しない）
     */
    override fun updateChapter(position:Float, label:String?, skip:Boolean?):Boolean {
        val index = indexOf(position)
        return updateChapterAt(index, label, skip)
    }
    override fun updateChapterAt(index:Int, label:String?, skip:Boolean?):Boolean {
        if(index<0||sortedList.size<=index) return false
        if(label==null && skip==null) return false
        val chapter = sortedList[index]
        if((label==null || chapter.label == label) && (skip!=null && chapter.skip == skip)) return false
        return sortedList.replace(Chapter(chapter.position, label?:chapter.label, skip?:chapter.skip)).onTrue(::invalidate)
    }

    /**
     * チャプターを削除する
     * @param index 削除するチャプターのindex
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない　or 削除禁止の先頭チャプター）
     */
    override fun removeChapterAt(index: Int): Boolean {
        if(index<=0||sortedList.size<=index) return false
        sortedList.removeAt(index)
        invalidate()
        return true
    }

    /**
     * 変更イベントを発行
     */
    override fun invalidate() {
        rangeCache.invalidate()
        flowSource?.apply {
            value = listSnapshot()
        }
    }
}
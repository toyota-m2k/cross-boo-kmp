package io.github.toyota32k.kmp.crossboo.model.chapter

import io.github.toyota32k.kmp.crossboo.model.Range
import io.github.toyota32k.kmp.crossboo.model.Seconds
import io.github.toyota32k.kmp.crossboo.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.crossboo.model.isNullOrEmpty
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
    protected var duration: Seconds = Seconds.zero
    override fun setup(duration: Seconds) {
        this.duration = duration
    }

    override fun clear() {
        duration = Seconds.zero
        sortedList.clear()
        sortedList.add(Chapter.Companion.zero)
    }

    override fun normalize(position: Seconds, min: Float, max: Float): Float {
        if (!rangeValidation) return 0f
        return (position.sec * (max - min) / duration.sec + min).coerceIn(min, max)
    }
    override fun unnormalize(position: Float, min: Float, max: Float): Seconds {
        if (!rangeValidation) return Seconds.zero
        return ((position - min) * duration.sec / (max - min)).seconds
    }

    protected val rangeValidation:Boolean
        get() = duration>Seconds.zero

    private val workPosition = UtSorter.Position()
    protected val workChapter = DmyChapter()  // 検索用のダミー
    protected class DmyChapter: IChapter {
        override var position: Seconds = Seconds.zero
        override val label: String = ""
        override val skip: Boolean = false
        fun at(p: Seconds) : IChapter {
            position = p
            return this
        }
    }

    companion object {
        fun chapterComparator(x: IChapter, y: IChapter):Int {
            val d = x.position - y.position
            return if(d<Seconds.zero) -1 else if(d>Seconds.zero) 1 else 0
        }
        val logger = Chapter.Companion.logger
        var MIN_CHAPTER_INTERVAL = 0.5f // チャプターとチャプターの間隔の最小値（500ms） ... 利用者側から設定できるようvarにしておく
    }

    init {
        // 先頭チャプターは必ず存在し削除できないこととする。
        if(sortedList.isEmpty() || sortedList[0].position>Seconds.zero) {
            sortedList.add(Chapter.Companion.zero)
        }
    }


    override val chapters: List<IChapter>
        get() = sortedList


    fun reset() {
        sortedList.clear()
        sortedList.add(Chapter.Companion.zero)  // 先頭チャプターは必ず存在し削除できないこととする。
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
            if(sortedList.isEmpty() || sortedList[0].position>Seconds.zero) {
                sortedList.add(Chapter.Companion.zero)
            }
        } catch(e:Throwable) {
            logger.error(e)
            reset()
        }
    }

    override fun prev(current: Seconds): IChapter? {
        sortedList.sorter.findPosition(workChapter.at(current), workPosition)
        return if(0<=workPosition.prev&&workPosition.prev<sortedList.size) sortedList[workPosition.prev] else null
    }

    override fun next(current: Seconds): IChapter? {
        sortedList.sorter.findPosition(workChapter.at(current), workPosition)
        return if(0<=workPosition.next&&workPosition.next<sortedList.size) sortedList[workPosition.next] else null
    }

    fun NeighborChapter.prevChapter(): IChapter? {
        return if(0<=prev&&prev<sortedList.size) sortedList[prev] else null
    }
    fun NeighborChapter.nextChapter(): IChapter? {
        return if(0<=next&&next<sortedList.size) sortedList[next] else null
    }
    fun NeighborChapter.hitChapter(): IChapter? {
        return if(0<=hit&&hit<sortedList.size) sortedList[hit] else null
    }

    override fun getNeighborChapters(pivot: Seconds): NeighborChapter {
        val count:Int = sortedList.size
        fun clipIndex(index:Int):Int {
            return if(index in 0 until count) index else -1
        }
        for (i in 0 until count) {
            if(pivot == sortedList[i].position) {
                // ヒットした
                return NeighborChapter(i - 1, i, clipIndex(i + 1))
            }
            if(pivot<sortedList[i].position) {
                return NeighborChapter(i - 1, -1, i)
            }
        }
        return NeighborChapter(count - 1, -1, -1)
    }
    override fun indexOf(position: Seconds): Int {
        return sortedList.sorter.find(workChapter.at(position))
    }

    override fun getChapterAround(position: Seconds): IChapter? {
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

    private fun enabledRangesNoTrimming() = sequence {
        var skipping = false
        var checking = Seconds.zero
        for(r in sortedList) {
            if(skipping != r.skip) {
                if(r.skip) {
                    // enabled --> disabled at r.position
                    skipping = true
                    if (checking < r.position) {
                        yield(Range(checking, r.position))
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
            yield(Range(checking, duration))
        }
    }

    private fun enabledRangesWithTrimming(trimming: Range) = sequence {
        for(r in enabledRangesNoTrimming()) {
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

    private fun enabledRangesSub(trimming: Range?): Sequence<Range> {
        return if(trimming.isNullOrEmpty()) {
            enabledRangesNoTrimming()
        } else {
            enabledRangesWithTrimming(trimming)
        }
    }

    private fun disabledRangesSub(enabledRanges:List<Range>)= sequence {
        var checking = Seconds.zero
        for(r in enabledRanges) {
            if(checking<r.start) {
                yield(Range(checking, r.s))
            }
            checking = r.e
            if(checking==Seconds.zero) {
                return@sequence // 残りは最後まで有効（これ以降、無効領域はない）
            }
        }
        yield(Range(checking, duration))
    }

    protected inner class RangeCache: IRangeSource {
        private var mEnabledRange:List<Range>? = null
        private var mDisabledRange:List<Range>? = null
        private var mTrimming: Range = Range.empty
        private var mDuration: Seconds = Seconds.zero

        fun invalidate() {
            mEnabledRange = null
            mDisabledRange = null
            mTrimming = Range.empty
        }

        override fun enabledRanges(trimming: Range):List<Range> {
            if(mTrimming!=trimming && duration != mDuration) {
                mEnabledRange = null
                mDisabledRange = null
                mTrimming = trimming
                mDuration = duration
            }
            return mEnabledRange ?: enabledRangesSub(trimming).toList().apply { mEnabledRange = this }
        }

        override fun disabledRanges(trimming: Range):List<Range> {
            if(mTrimming!==trimming||duration!=mDuration) {
                mEnabledRange = null
                mDisabledRange = null
                mTrimming = trimming
                mDuration = duration
            }
            return mDisabledRange ?: disabledRangesSub(this@RangeCache.enabledRanges(trimming)).toList().apply { mDisabledRange = this }
        }
    }
    protected val rangeCache by lazy { RangeCache() }

    override fun enabledRanges(trimming: Range) :List<Range> {
        if (!rangeValidation) return emptyList()
        return rangeCache.enabledRanges(trimming)
    }

    override fun disabledRanges(trimming: Range): List<Range> {
        if (!rangeValidation) return emptyList()
        return rangeCache.disabledRanges(trimming)
    }

    override fun adjustWithEnabledRanges(enabledRanges: List<Range>): List<IChapter> {
        if (!rangeValidation) return emptyList()
        // result: addChapterのロジックを利用するため、MutableChapterListを使う
        val list = MutableChapterList()

        // まず、enabledRangesのソースとなったChapterを復元する。
        // ただし、enabledRangesは、converterによって補正されている可能性があるので、ある程度の threshold (1.5secとした）内で最も近いものを探す。
        fun closestChapterAt(pos: Seconds): IChapter? {
            var delta = Float.MAX_VALUE
            var candidate: IChapter? = null
            for(c in chapters) {
                if(!c.skip) {
                    val d = abs(c.position.sec-pos.sec)
                    if(d<delta) {
                        delta = d
                        candidate = c
                    }
                }
            }
            return if(delta<1500) candidate else null
        }
        val consumedChapters = mutableSetOf<IChapter>()
        var start = Seconds.zero
        for(r in enabledRanges) {
            val cs = closestChapterAt(r.s)
            val ce = closestChapterAt(r.e)
            list.addChapter(start, cs?.label?:"", false)
            if(cs!=null) consumedChapters.add(cs)
            if(ce!=null) consumedChapters.add(ce)
            if(r.end<=0L) break
            start += (r.e - r.s)
        }

        // enabledRangesと関係のない真のChapterを復元する
        for(c in chapters) {
            if(!c.skip && !consumedChapters.contains(c)) {
                start = Seconds.zero
                for(r in enabledRanges) {
                    if(r.contains(c.position)) {
                        list.addChapter(start+c.position-r.s, c.label, false)
                        break
                    }
                    if(r.end<=0f) break
                    start += (r.e - r.s)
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

    override fun setup(duration: Seconds) {
        super.setup(duration)
        invalidate()
    }

    override fun clear() {
        super.clear()
        invalidate()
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
    override fun addChapter(position: Seconds, label:String, skip:Boolean?):Boolean {
        val neighbor = getNeighborChapters(position)
        if(neighbor.hit==0 && position.isZero) {
            sortedList[0] = Chapter(Seconds.zero, label, skip ?: false)
            return true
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
        return sortedList.add(Chapter(position, label, skip ?: neighbor.prevChapter()?.skip ?: false)).onTrue(::invalidate)
    }

    /**
     * チャプターの属性を変更
     *
     * @param position  挿入位置
     * @param label チャプター名 / nullなら変更しない
     * @param skip false: スキップしない / true:スキップする / null: 変更しない
     * @return true: 変更した / false: 変更しなかった（チャプターが存在しない、or 属性が変化しない）
     */
    override fun updateChapter(position: Seconds, label:String?, skip:Boolean?):Boolean {
        val index = indexOf(position)
        return updateChapterAt(index, label, skip)
    }
    override fun updateChapterAt(index:Int, label:String?, skip:Boolean?):Boolean {
        if(index<0||sortedList.size<=index) return false
        if(label==null && skip==null) return false
        val chapter = sortedList[index]
        if((label==null || chapter.label == label) && (skip!=null && chapter.skip == skip)) return false
        return sortedList.replace(Chapter(chapter.position, label ?: chapter.label, skip ?: chapter.skip)).onTrue(::invalidate)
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
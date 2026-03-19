package io.github.toyota32k.kmp.boo.bookmp.model

import io.github.toyota32k.kmp.boo.bookmp.model.Seconds.Companion.ms
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds.Companion.us
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds.Companion.zero
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract
import kotlin.jvm.JvmInline

data class RangeMS(val startMs: Long, val endMs: Long)
data class RangeUS(val startUs: Long, val endUs: Long)
data class RangeS(val start: Float, val end: Float)

@JvmInline
value class Seconds(val sec: Float) : Comparable<Seconds> {
    val ms: Long get() = (this@Seconds.sec *1000f).toLong()
    val us: Long get() = (this@Seconds.sec *1000_000f).toLong()

    override fun compareTo(other: Seconds): Int {
        return this.sec.compareTo(other.sec)
    }
    operator fun compareTo(other: Float): Int {
        return this.sec.compareTo(other)
    }
    operator fun minus(other: Seconds): Seconds {
        return Seconds(this.sec - other.sec)
    }
    operator fun minus(other: Float): Seconds {
        return Seconds(this.sec - other)
    }
    operator fun plus(other: Seconds): Seconds {
        return Seconds(this.sec + other.sec)
    }
    operator fun plus(other: Float): Seconds {
        return Seconds(this.sec + other)
    }
    operator fun times(other: Float): Seconds {
        return Seconds(this.sec * other)
    }
    operator fun div(other: Float): Seconds {
        return Seconds(this.sec / other)
    }

    companion object {
        val Long.ms:Seconds get() = Seconds(this/1000f)
        val Long.us:Seconds get() = Seconds(this/1000_000f)
        val Float.s:Seconds get() = Seconds(this)
        val Double.s:Seconds get() = Seconds(this.toFloat())
        val zero = Seconds(0f)
    }

    private val seconds:Int get() = (ms/1000).toInt().mod(60)
    private val minutes:Int get() = (ms/1000/60).toInt().mod(60)
    private val hours: Int get() = (ms/1000/60/60).toInt()
    private val milliseconds:Int get() = (ms%1000).toInt()

    // HH:MM:SS    00:00:00
    fun formatH() : String {
        return "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\""
    }
    fun formatHm() : String {
        return "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
    }
    // MM:SS   00:00:00
    fun formatM() : String {
        return "${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\""
    }
    // MM:SS:MS    00:00:000
    fun formatMm() : String {
        return "${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
    }
    // SS MS/10  00 00
    fun formatS(format:String="%02d\" %02d") : String {
        return "${seconds.toString().padStart(2, '0')}\" ${(milliseconds/10).toString().padStart(2, '0')}"
    }
    // SS MS    00 000
    fun formatSm() : String {
        return "${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
    }
    fun formatAuto(max:Seconds? = null) : String {
        val ref = max ?: this
        return when {
            ref.hours>0 -> formatH()
            ref.minutes>0 -> formatM()
            else-> formatS()
        }
    }

//    val time:Time get() = Time(this)
//
//    @JvmInline
//    value class Time(val totalMilliseconds: Long) {
//        constructor(s: Seconds) : this(s.ms)
//        val seconds: Long
//            get() = (totalMilliseconds / 1000) % 60
//
//        val minutes: Long
//            get() = (totalMilliseconds / 1000 / 60) % 60
//
//        val hours: Long
//            get() = (totalMilliseconds / 1000 / 60 / 60)
//
//        val milliseconds: Long
//            get() = totalMilliseconds % 1000
//        // HH:MM:SS    00:00:00
//        fun formatH() : String {
//            return "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\""
//        }
//        fun formatHm() : String {
//            return "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
//        }
//        // MM:SS   00:00:00
//        fun formatM() : String {
//            return "${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\""
//        }
//        // MM:SS:MS    00:00:000
//        fun formatMm() : String {
//            return "${minutes.toString().padStart(2, '0')}'${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
//        }
//        // SS MS/10  00 00
//        fun formatS(format:String="%02d\" %02d") : String {
//            return "${seconds.toString().padStart(2, '0')}\" ${(milliseconds/10).toString().padStart(2, '0')}"
//        }
//        // SS MS    00 000
//        fun formatSm() : String {
//            return "${seconds.toString().padStart(2, '0')}\" ${milliseconds.toString().padStart(3, '0')}"
//        }
//        fun formatAuto() : String {
//            return when {
//                hours>0 -> formatH()
//                minutes>0 -> formatM()
//                else-> formatS()
//            }
//        }
//    }
}

data class Range (val s: Seconds, val e:Seconds) {
    val start get() = s.sec
    val end get() = e.sec

    /**
     * pos が start-end 内に収まるようクリップする
     */
    fun clamp(pos:Float) : Float {
        return pos.coerceIn(start, end)
    }
    fun clamp(pos:Seconds) : Float {
        return pos.sec.coerceIn(start, end)
    }

    fun contains(pos:Float):Boolean {
        return pos in start..<end
    }
    fun contains(pos:Seconds):Boolean {
        return pos.sec in start..<end
    }

    val isEmpty:Boolean get() = start>=end
    companion object {
        val empty = Range(zero,zero)

        /**
         * end = 0 で「最後まで」を表している Rangeに、duration の値をセットする
         */

        fun clamp(r:Range?, pos:Float):Float {
            return r?.clamp(pos) ?: pos
        }

        fun fromRangeMS(range: RangeMS):Range {
            return Range(range.startMs.ms, range.endMs.ms)
        }
        fun fromRangeUS(range: RangeUS):Range {
            return Range(range.startUs.us, range.endUs.us)
        }
    }
    fun asRangeMs():RangeMS {
        return RangeMS(s.ms, e.ms)
    }
    fun asRangeUs():RangeUS {
        return RangeUS(s.us, e.us)
    }
}

fun Range?.clamp(pos:Float):Float {
    return Range.clamp(this, pos)
}
@OptIn(ExperimentalContracts::class)
fun Range?.isNullOrEmpty():Boolean {
    contract {
        returns(false) implies (this@isNullOrEmpty != null)
    }
    return this==null || this.isEmpty
}

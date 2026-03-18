package io.github.toyota32k.kmp.util

inline fun Boolean.onTrue(fn:()->Unit):Boolean {
    if(this) {
        fn()
    }
    return this
}
inline fun Boolean.onFalse(fn:()->Unit):Boolean {
    if(!this) {
        fn()
    }
    return this
}

inline fun <R> Boolean.letOnTrue(fn:()->R) : R? {
    return if(this) {
        fn()
    } else {
        null
    }
}

inline fun <R> Boolean.letOnFalse(fn:()->R) : R? {
    return if(!this) {
        fn()
    } else {
        null
    }
}

fun String?.contentOrDefault(fn:()->String) : String {
    return if(this.isNullOrEmpty()) fn() else this
}
fun String?.contentOrDefault(def:String) : String {
    return if(this.isNullOrEmpty()) def else this
}

/**
 * Builder のチェーンの中に条件分岐を入れたいとき用
 * Some.Builder()
 *  .foo()
 *  .bar()
 *  .conditional(flag) { baz() }
 *  .apply( if(flag) baz() }
 *  .qux()
 */
fun <T> T.conditional(condition:Boolean, fn:T.()->Unit):T {
    if(condition) {
        fn()
    }
    return this
}

fun <T> T.conditional(condition:Boolean, onTrue:T.()->Unit, onFalse:T.()->Unit):T {
    if(condition) {
        onTrue()
    } else {
        onFalse()
    }
    return this
}
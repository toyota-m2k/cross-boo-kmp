package io.github.toyota32k.kmp.util

interface IDisposable {
    fun dispose()
}

fun <T> IDisposable.use(fn:()->T):T {
    return try {
        fn()
    } finally {
        dispose()
    }
}
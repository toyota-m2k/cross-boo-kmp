package io.github.toyota32k.kmp.crossboo

import io.github.toyota32k.kmp.util.platform

class Greeting {
    private val platform = platform()

    fun greet(): String {
        return "Hello, ${platform.name}!"
    }
}
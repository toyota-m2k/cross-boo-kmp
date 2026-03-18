package io.github.toyota32k.kmp.util

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun platform(): Platform = JVMPlatform()
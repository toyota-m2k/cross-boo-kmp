package io.github.toyota32k.kmp.util

actual fun platform(): Platform = object: Platform {
    override val name = "iOS"
//    override val name: String = "iOS " + UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}
package io.github.toyota32k.kmp.util

import com.russhwolf.settings.Settings
import com.russhwolf.settings.get
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class SettingsDelegate(val settings: Settings) {
    inline fun <reified T:Any> pref(default: T) = object : ReadWriteProperty<Any, T> {
        override fun getValue(thisRef: Any, property: KProperty<*>): T {
            val key = property.name
            return settings.get<T>(key) ?: default
        }
        override fun setValue(thisRef: Any, property: KProperty<*>, value: T) {
            val key = property.name
            when (T::class) {
                Int::class -> settings.putInt(key,value as Int)
                Long::class -> settings.putLong(key,value as Long)
                String::class -> settings.putString(key,value as String)
                Float::class -> settings.putFloat(key,value as Float)
                Double::class -> settings.putDouble(key,value as Double)
                Boolean::class -> settings.putBoolean(key,value as Boolean)
                else -> throw IllegalArgumentException("Invalid type!")
            }
        }
    }

    inline fun <reified T:Any> prefNullable() = object : ReadWriteProperty<Any, T?> {
        override fun getValue(thisRef: Any, property: KProperty<*>): T? {
            val key = property.name
            return settings.get<T>(key)
        }
        override fun setValue(thisRef: Any, property: KProperty<*>, value: T?) {
            val key = property.name
            if (value==null) {
                settings.remove(key)
            } else {
                when (T::class) {
                    Int::class -> settings.putInt(key, value as Int)
                    Long::class -> settings.putLong(key, value as Long)
                    String::class -> settings.putString(key, value as String)
                    Float::class -> settings.putFloat(key, value as Float)
                    Double::class -> settings.putDouble(key, value as Double)
                    Boolean::class -> settings.putBoolean(key, value as Boolean)
                    else -> throw IllegalArgumentException("Invalid type!")
                }
            }
        }
    }

}
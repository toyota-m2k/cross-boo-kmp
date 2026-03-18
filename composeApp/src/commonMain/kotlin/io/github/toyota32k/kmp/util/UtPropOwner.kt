package io.github.toyota32k.kmp.util

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

interface IUtPropOwner {
    val <T> Flow<T>.mutable: MutableStateFlow<T>
        get() = this as MutableStateFlow<T>
    val <T> State<T>.mutable: MutableState<T>
        get() = this as MutableState<T>
}

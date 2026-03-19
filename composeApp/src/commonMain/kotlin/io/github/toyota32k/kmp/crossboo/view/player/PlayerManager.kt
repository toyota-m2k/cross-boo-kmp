package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.toyota32k.kmp.boo.bookmp.model.IMediaItem
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterList
import io.github.toyota32k.kmp.util.IDisposable

enum class PlayerState {
    IDLE,
    LOADING,
    PAUSED,
    PLAYING,
    ERROR,
}
interface IPlayerManager: IDisposable {
    fun togglePlay()
    fun play()
    fun pause()
    fun seekTo(position: Seconds)
    val currentPosition: Seconds
    val status: PlayerState
    val duration: Seconds

    // Slider Value : Normalized Value in 0..1000
    val seekPosition: Float // 0..1000
    fun sliderSeeking(pos: Float)
    fun sliderSought()

    @Composable
    fun Player(
        modifier: Modifier = Modifier,
        source:IMediaItem,
        overlay: @Composable () -> Unit = {}
    )
}

expect fun createPlayerManager(): IPlayerManager


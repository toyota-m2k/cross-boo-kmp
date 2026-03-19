package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.Seconds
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


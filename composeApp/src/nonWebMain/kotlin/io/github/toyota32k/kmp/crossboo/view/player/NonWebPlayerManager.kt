package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import chaintech.videoplayer.host.MediaPlayerEvent
import chaintech.videoplayer.host.MediaPlayerHost
import chaintech.videoplayer.model.PlayerSpeed
import chaintech.videoplayer.model.ScreenResize
import chaintech.videoplayer.model.VideoPlayerConfig
import chaintech.videoplayer.ui.video.VideoPlayerComposable
import io.github.toyota32k.kmp.crossboo.model.IMediaFileItem
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.IMediaRemoteItem
import io.github.toyota32k.kmp.crossboo.model.Seconds
import io.github.toyota32k.kmp.crossboo.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.util.UtLog

/**
 * Chaintech版 VideoPlayerComposable を利用するプレーヤークラス
 * https://github.com/Chaintech-Network/ComposeMultiplatformMediaPlayer
 * - シークは、kdroidfilter版より、いくぶんマシ
 * - ただ、再生時に１秒ごとにしかスライダー位置が更新されない (onEvent) ... かなりダサい
 * - こんなときタイマーでリアルタイムにシーク位置を更新するのが常套手段だが、currentPosition的なプロパティが internal になっている。なんでじゃ
 * - desktop 版で、VLCが要求される。ありがちだが製品搭載は躊躇する
 */
class NonWebPlayerManager : IPlayerManager {
    val logger = UtLog("NonWebPlayer", null, "io.github.toyota32k.kmp.crossboo.view.player.")
    override var status by mutableStateOf(PlayerState.IDLE)
    override var duration by mutableStateOf(Seconds.zero) // derivedStateOf { playerStateRef.metadata.duration?.ms ?: Seconds.zero }
    override var currentPosition by mutableStateOf(Seconds.zero)

    val playerHost = MediaPlayerHost(
        autoPlay = true,
        isMuted = false,
        initialSpeed = PlayerSpeed.X1,
        initialVideoFitMode = ScreenResize.FIT,
        startTimeInSeconds = 0f,
        isLooping = false,
    ).apply {
        onEvent = { event ->
            when (event) {
//                is MediaPlayerEvent.BufferChange -> {
//                    logger.debug("BufferChange: ${event.isBuffering}")
//                    if (event.isBuffering) {
//                        status = PlayerState.LOADING
//                    }
//                }
                is MediaPlayerEvent.PauseChange -> {
                    // 予想を裏切り、Auto Play の場合、初回再生時にPauseChangeが来ない。
                    // LOADINGとPLAYING の区別がつかない。
                    logger.debug("PauseChange: ${event.isPaused}")
                    if (event.isPaused) {
                        status = PlayerState.PAUSED
                    } else {
                        status = PlayerState.PLAYING
                    }
                }
                is MediaPlayerEvent.CurrentTimeChange -> {
//                    logger.debug("CurrentTimeChange: ${event.currentTime}")
                    currentPosition = event.currentTime.seconds
                }
                is MediaPlayerEvent.TotalTimeChange -> {
                    duration = event.totalTime.seconds
                }
//                is MediaPlayerEvent.FullScreenChange -> TODO()
//                is MediaPlayerEvent.MediaEnd -> TODO()
//                is MediaPlayerEvent.MuteChange -> TODO()
//                is MediaPlayerEvent.PIPChange -> TODO()
                else -> {
//                    logger.debug("$event")
                }
            }
        }
    }

    override fun togglePlay() {
        playerHost.togglePlayPause()
    }

    override fun play() {
        playerHost.play()
    }

    override fun pause() {
        playerHost.pause()
    }

    override fun seekTo(position: Seconds) {
        playerHost.seekTo(position.sec)
    }

    override val seekPosition: Float by derivedStateOf {
        if (duration <= Seconds.zero) {
            0f
        } else {
            (currentPosition.sec * 1000f) / duration.sec
        }
    }

    private var seeking = false
    private var playingBeforeSeeking = false
    override fun sliderSeeking(pos: Float) {
        if (!seeking) {
            playingBeforeSeeking = status == PlayerState.PLAYING
            seeking = true
            pause()
        }
        val time = (pos*duration.sec/1000f).seconds
        currentPosition = time
        seekTo(time)
    }

    override fun sliderSought() {
        if (seeking) {
            seeking = false
            if (playingBeforeSeeking) {
                play()
            }
        }
    }

    @Composable
    override fun Player(modifier: Modifier, source: IMediaItem, overlay: @Composable (() -> Unit)) {
        LaunchedEffect(source) {
            playerHost.apply {
                status = PlayerState.PLAYING
                if (source is IMediaRemoteItem) {
                    logger.debug(source.url)
                    loadUrl(source.url)
                } else if (source is IMediaFileItem && source.file.hasPath) {
                    logger.debug(source.file.path)
                    loadUrl(source.file.path)
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            VideoPlayerComposable(
                modifier = Modifier
                    .fillMaxSize(),
                playerHost = playerHost,
                playerConfig = VideoPlayerConfig(
                    showControls = false,
                    isSeekBarVisible = false,
                    isAutoHideControlEnabled = false,
                    enableResumePlayback = false,
                    showControlsOverride = false,
                )
            )
            Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        // タップされたときの処理
                        playerHost.togglePlayPause()
                    }
                )
            })
            Box(modifier=Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
                overlay()
            }
        }
    }

    override fun dispose() {
    }
}

fun createNonWebPlayerManager() : IPlayerManager {
    return NonWebPlayerManager()
}
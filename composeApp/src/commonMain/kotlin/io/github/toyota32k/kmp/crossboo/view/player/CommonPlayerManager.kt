package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.kdroidfilter.composemediaplayer.VideoPlayerError
import io.github.kdroidfilter.composemediaplayer.VideoPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerSurface
import io.github.kdroidfilter.composemediaplayer.createVideoPlayerState
import io.github.kdroidfilter.composemediaplayer.rememberVideoPlayerState
import io.github.toyota32k.kmp.crossboo.model.IMediaFileItem
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.IMediaRemoteItem
import io.github.toyota32k.kmp.crossboo.model.Seconds
import io.github.toyota32k.kmp.crossboo.model.Seconds.Companion.ms
import io.github.toyota32k.kmp.crossboo.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.util.IUtPropOwner
import io.github.toyota32k.kmp.util.UtLog

/**
 * kdroidfilter.composemediaplayer を利用するプレーヤークラス
 * https://github.com/kdroidFilter/ComposeMediaPlayer
 *
 * - Web (JS) を含む全プラットフォームに対応
 * - スライダーによるシークがクソ ... 特に Desktop ではほとんど使い物にならない
 * - Androidはそこそこ動くが、再生を停止した状態だと、シークしても currentTime が変化しないので、表示が更新されない。
 * - Desktop (Windows) だと、初回再生時にsurfaceが更新されず真っ黒のままになる。ウィンドウをリサイズすると再生が始まる。
 */

class CommonPlayerManager : IPlayerManager, IUtPropOwner {
    companion object {
        val logger = UtLog("Player", null, "io.github.toyota32k.kmp.crossboo.view.player.")
    }
    override fun togglePlay() {
        if (playerStateRef.isPlaying) pause() else play()
    }

    override fun play() {
        playerStateRef.play()
    }

    override fun pause() {
        playerStateRef.pause()
    }

    override fun seekTo(position: Seconds) {
        playerStateRef.seekTo(position.sec)
        if (duration>Seconds.zero) {
            playerStateRef.sliderPos = position.sec * 1000f / duration.sec
        }
    }
    private lateinit var playerStateRef: VideoPlayerState

    override val currentPosition by derivedStateOf { playerStateRef.currentTime.seconds }
    override var duration by mutableStateOf(Seconds.zero) // derivedStateOf { playerStateRef.metadata.duration?.ms ?: Seconds.zero }
    override var status by mutableStateOf(PlayerState.IDLE)

    override val seekPosition by derivedStateOf { playerStateRef.sliderPos }
    override fun sliderSeeking(pos: Float) {
        playerStateRef.sliderPos = pos
        playerStateRef.userDragging = true
    }
    override fun sliderSought() {
        playerStateRef.userDragging = false
        playerStateRef.seekTo(playerStateRef.sliderPos)
        logger.debug("finish at ${playerStateRef.sliderPos}")
    }


    @Composable
    override fun Player(modifier: Modifier, source:IMediaItem, overlay: @Composable () -> Unit) {
        val playerState = rememberVideoPlayerState()
        playerStateRef = playerState

        LaunchedEffect(playerState.error) {
            val error = playerState.error ?: return@LaunchedEffect
            val msg = when (error) {
                is VideoPlayerError.CodecError -> "Codec: " + error.message
                is VideoPlayerError.NetworkError -> "Network: " + error.message
                is VideoPlayerError.UnknownError -> "Unknown: " + error.message
                is VideoPlayerError.SourceError -> "Source: " + error.message
            }
            logger.error("Error detected: $msg")
            playerState.clearError()
            status = PlayerState.ERROR
        }
        LaunchedEffect(playerState.isPlaying, playerState.isLoading) {
            if (playerState.isPlaying) {
                status = PlayerState.PLAYING
                duration = playerState.metadata.duration?.ms ?: Seconds.zero
            }
            else if (playerState.isLoading) {
                status = PlayerState.LOADING
            }
            else if (status!= PlayerState.ERROR) {
                status = PlayerState.PAUSED
            }
//            logger.debug { "status: $status" }
        }
        LaunchedEffect(source) {
            when (source) {
                is IMediaRemoteItem -> {
                    playerState.openUri(source.url)
                }
                is IMediaFileItem -> {
                    playerState.openFile(source.file.platformFile)
                }
                else -> throw IllegalStateException("Unsupported source type: ${source::class.simpleName}")
            }
        }

        VideoPlayerSurface(
            modifier = modifier,
            playerState = playerState,
            overlay = overlay
        )
    }

    override fun dispose() {
    }
}

fun createCommonPlayerManager() : IPlayerManager {
    return CommonPlayerManager()
}
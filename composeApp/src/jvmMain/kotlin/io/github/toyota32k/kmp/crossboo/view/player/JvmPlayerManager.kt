package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.toyota32k.kmp.crossboo.model.IMediaFileItem
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.IMediaRemoteItem
import io.github.toyota32k.kmp.crossboo.model.Seconds
import io.github.toyota32k.kmp.crossboo.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.util.UtLog
import javafx.application.Platform
import javafx.embed.swing.JFXPanel
import javafx.scene.Scene
import javafx.scene.layout.StackPane
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import javafx.scene.media.MediaView
import javafx.util.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import javax.swing.SwingUtilities

class JvmPlayerManager : IPlayerManager {
    val logger = UtLog("JvmPlayer", null, "io.github.toyota32k.kmp.crossboo.view.player.")

    override var status by mutableStateOf(PlayerState.IDLE)
    override var duration by mutableStateOf(Seconds.zero)
    override var currentPosition by mutableStateOf(Seconds.zero)

    private var mediaPlayer: MediaPlayer? = null
    private var seeking = false
    private var playingBeforeSeeking = false

    override fun togglePlay() {
        mediaPlayer?.let {
            if (it.status == MediaPlayer.Status.PLAYING) {
                pause()
            } else {
                play()
            }
        }
    }

    override fun play() {
        mediaPlayer?.play()
    }

    override fun pause() {
        mediaPlayer?.pause()
    }

    override fun seekTo(position: Seconds) {
        mediaPlayer?.seek(Duration.seconds(position.sec.toDouble()))
    }

    override val seekPosition: Float by derivedStateOf {
        if (duration <= Seconds.zero) {
            0f
        } else {
            (currentPosition.sec * 1000f) / duration.sec
        }
    }

    override fun sliderSeeking(pos: Float) {
        if (!seeking) {
            playingBeforeSeeking = status == PlayerState.PLAYING
            seeking = true
            pause()
        }
        val time = (pos * duration.sec / 1000f).seconds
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
    override fun Player(
        modifier: Modifier,
        source: IMediaItem,
        overlay: @Composable () -> Unit
    ) {
        var jfxPanel: JFXPanel? by remember { mutableStateOf(null) }

        DisposableEffect(source) {
            // JavaFX の初期化
            SwingUtilities.invokeLater {
                val panel = JFXPanel()
                jfxPanel = panel

                Platform.runLater {
                    val url = when (source) {
                        is IMediaRemoteItem -> source.url
                        is IMediaFileItem -> if (source.file.hasPath) {
                            File(source.file.path).toURI().toString()
                        } else null
                        else -> null
                    }

                    url?.let { createMediaPlayer(it, panel) }
                }
            }

            onDispose {
                Platform.runLater {
                    mediaPlayer?.stop()
                    mediaPlayer?.dispose()
                    mediaPlayer = null
                }
            }
        }

        // 位置を定期的に更新
        LaunchedEffect(mediaPlayer) {
            while (isActive && mediaPlayer != null) {
                Platform.runLater {
                    mediaPlayer?.let { player ->
                        if (!seeking) {
                            currentPosition = player.currentTime.toSeconds().toFloat().seconds
                        }
                    }
                }
                delay(100) // 100ms ごとに更新
            }
        }

        Column(modifier.fillMaxSize()) {

            Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Blue)) {
                jfxPanel?.let { panel ->
                    SwingPanel(
                        background = Color.Black,
                        modifier = Modifier.fillMaxSize(),
                        factory = { panel }
                    )
                }

            }
            Box(modifier = Modifier.fillMaxWidth()) {
                overlay()
            }
        }
    }

    private fun createMediaPlayer(url: String, jfxPanel: JFXPanel) {
        try {
            logger.debug("Loading: $url")

            val media = Media(url)
            val player = MediaPlayer(media)

            player.setOnReady {
                duration = player.totalDuration.toSeconds().toFloat().seconds
                logger.debug("Ready: duration=${duration}")
                status = PlayerState.PAUSED
                player.play()
            }

            player.setOnPlaying {
                logger.debug("Playing")
                status = PlayerState.PLAYING
            }

            player.setOnPaused {
                logger.debug("Paused")
                status = PlayerState.PAUSED
            }

            player.setOnEndOfMedia {
                logger.debug("EndOfMedia")
                status = PlayerState.PAUSED
            }

            player.setOnError {
                logger.error("Error: ${player.error}")
                status = PlayerState.ERROR
            }

            player.setOnStalled {
                logger.debug("Stalled")
                status = PlayerState.LOADING
            }

            val mediaView = MediaView(player)
            val root = StackPane()
            root.children.add(mediaView)

            // MediaView のサイズをシーンに合わせる
            mediaView.fitWidthProperty().bind(root.widthProperty())
            mediaView.fitHeightProperty().bind(root.heightProperty())
            mediaView.isPreserveRatio = true

            val scene = Scene(root)
            jfxPanel.scene = scene

            mediaPlayer = player

        } catch (e: Exception) {
            logger.error(e,"Failed to create media player")
            status = PlayerState.ERROR
        }
    }

    override fun dispose() {
        Platform.runLater {
            mediaPlayer?.stop()
            mediaPlayer?.dispose()
            mediaPlayer = null
        }
    }
}

fun createJvmPlayerManager(): IPlayerManager {
    return JvmPlayerManager()
}
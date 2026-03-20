package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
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
import java.util.concurrent.CountDownLatch
import javax.swing.SwingUtilities

class JvmPlayerManager : IPlayerManager {
    val logger = UtLog("JvmPlayer", null, "io.github.toyota32k.kmp.crossboo.view.player.")

    override var status by mutableStateOf(PlayerState.IDLE)
    override var duration by mutableStateOf(Seconds.zero)
    override var currentPosition by mutableStateOf(Seconds.zero)

    private var mediaPlayer: MediaPlayer? by mutableStateOf(null)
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
        var initializationError by remember { mutableStateOf<String?>(null) }

        DisposableEffect(source) {
            logger.debug("DisposableEffect: Initializing player for source: $source")

            status = PlayerState.LOADING
            initializationError = null
            
            // 前のプレーヤーがあれば dispose を待つ
//            val oldPlayer = mediaPlayer
//            if (oldPlayer != null) {
//                logger.debug("Disposing old player")
//                val disposeLatch = CountDownLatch(1)
//                Platform.runLater {
//                    try {
//                        oldPlayer.stop()
//                        oldPlayer.dispose()
//                        logger.debug("Old player disposed")
//                    } catch (e: Exception) {
//                        logger.error(e, "Error disposing old player")
//                    } finally {
//                        disposeLatch.countDown()
//                    }
//                }
//                mediaPlayer = null
//                // dispose の完了を待つ（最大1秒）
//                try {
//                    disposeLatch.await(1, java.util.concurrent.TimeUnit.SECONDS)
//                } catch (e: InterruptedException) {
//                    logger.warn("Dispose wait interrupted")
//                }
//            }

            // JavaFX の初期化
            SwingUtilities.invokeLater {
                try {
                    logger.debug("Creating JFXPanel")
                    val panel = jfxPanel ?: JFXPanel()

//                    Platform.runLater {
//                        val emptyRoot = StackPane()
//                        panel.scene = Scene(emptyRoot)
//                        logger.debug("Empty scene set")
//                    }

                    // JFXPanel が作成されたことを State に反映
                    // jfxPanel = panel
                    logger.debug("JFXPanel created successfully")

                    // JavaFX スレッドでメディアプレーヤーを作成
                    Platform.runLater {
                        try {
                            mediaPlayer?.apply {
                                stop()
                                dispose()
                                mediaPlayer = null
                            }
                            logger.debug("Platform.runLater: Starting media player initialization")

                            val url = when (source) {
                                is IMediaRemoteItem -> {
                                    logger.debug("Remote source: ${source.url}")
                                    source.url
                                }
                                is IMediaFileItem -> {
                                    if (source.file.hasPath) {
                                        val file = File(source.file.path)
                                        if (!file.exists()) {
                                            val error = "File does not exist: ${file.absolutePath}"
                                            logger.error(error)
                                            initializationError = error
                                            status = PlayerState.ERROR
                                            return@runLater
                                        }
                                        if (!file.canRead()) {
                                            val error = "File is not readable: ${file.absolutePath}"
                                            logger.error(error)
                                            initializationError = error
                                            status = PlayerState.ERROR
                                            return@runLater
                                        }
                                        val fileUrl = file.toURI().toString()
                                        logger.debug("Local file: $fileUrl")
                                        fileUrl
                                    } else {
                                        val error = "File path is not available"
                                        logger.error(error)
                                        initializationError = error
                                        status = PlayerState.ERROR
                                        return@runLater
                                    }
                                }
                                else -> {
                                    val error = "Unsupported media source type: ${source::class.simpleName}"
                                    logger.error(error)
                                    initializationError = error
                                    status = PlayerState.ERROR
                                    return@runLater
                                }
                            }

                            if (jfxPanel==null) {
                                jfxPanel = panel
                            }
                            createMediaPlayer(url, panel)
                        } catch (e: Exception) {
                            logger.error(e, "Error in Platform.runLater")
                            initializationError = e.message ?: "Unknown error"
                            status = PlayerState.ERROR
                        }
                    }
                } catch (e: Exception) {
                    logger.error(e, "Error creating JFXPanel")
                    initializationError = e.message ?: "Failed to create JFXPanel"
                    status = PlayerState.ERROR
                }
            }

            onDispose {
                logger.debug("onDispose: Cleaning up player")
                Platform.runLater {
                    try {
                        mediaPlayer?.stop()
                        mediaPlayer?.dispose()
                        mediaPlayer = null
                        logger.debug("Player disposed successfully")
                    } catch (e: Exception) {
                        logger.error(e, "Error in onDispose")
                    }
                }
            }
        }

        // 位置を定期的に更新
        LaunchedEffect(mediaPlayer) {
            while (isActive && mediaPlayer != null) {
                Platform.runLater {
                    mediaPlayer?.let { player ->
                        if (!seeking) {
                            currentPosition = player.currentTime.toSeconds().seconds
                        }
                    }
                }
                delay(100) // 100ms ごとに更新
            }
            logger.info("LaunchedEffect (watching playing position): Exiting")
        }

        Column(modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black)) {
                jfxPanel?.let { panel ->
                    SwingPanel(
                        background = Color.Black,
                        modifier = Modifier.fillMaxSize(),
                        factory = { panel }
                    )
                } ?: run {
                    // JFXPanel が null の場合のフォールバック表示
                    Box(Modifier.fillMaxSize().background(Color.DarkGray))
                }

                // エラー表示
                initializationError?.let { error ->
                    Box(Modifier.fillMaxSize().background(Color.Red.copy(alpha = 0.8f))) {
                        // エラーメッセージを表示する UI を追加できます
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                overlay()
            }
        }
    }

    private fun createMediaPlayer(url: String, jfxPanel: JFXPanel) {
        try {
            logger.debug("createMediaPlayer: Loading URL: $url")

            val media = Media(url)
            val player = MediaPlayer(media)

            // エラーハンドリングを先に設定
            player.setOnError {
                val error = player.error
                logger.error("MediaPlayer Error: ${error?.type} : ${error?.message}")
                logger.error("Error details: $error")
                status = PlayerState.ERROR
            }

            player.setOnReady {
                duration = player.totalDuration.toSeconds().toFloat().seconds
                logger.debug("Ready: duration=$duration")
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

            player.setOnStalled {
                logger.debug("Stalled")
                status = PlayerState.LOADING
            }

            player.setOnHalted {
                logger.warn("Halted")
                status = PlayerState.ERROR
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
            logger.debug("MediaPlayer created successfully")

        } catch (e: Exception) {
            logger.error(e, "Failed to create media player")
            status = PlayerState.ERROR
            throw e
        }
    }

    override fun dispose() {
        logger.debug("dispose() called")
        Platform.runLater {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.dispose()
                mediaPlayer = null
                logger.debug("Disposed successfully")
            } catch (e: Exception) {
                logger.error(e, "Error in dispose()")
            }
        }
    }
}

fun createJvmPlayerManager(): IPlayerManager {
    return JvmPlayerManager()
}
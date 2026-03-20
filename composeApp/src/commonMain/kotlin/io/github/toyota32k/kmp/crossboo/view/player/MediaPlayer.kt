package io.github.toyota32k.kmp.crossboo.view.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.Seconds
import io.github.toyota32k.kmp.crossboo.model.chapter.IChapterEditor
import io.github.toyota32k.kmp.crossboo.model.chapter.IChapterList
import io.github.toyota32k.kmp.crossboo.model.chapter.IMutableChapterList
import io.github.toyota32k.kmp.crossboo.model.chapter.addChapterAndDisableBefore
import io.github.toyota32k.kmp.crossboo.model.chapter.removeNextChapter
import io.github.toyota32k.kmp.crossboo.model.chapter.removePreviousChapter
import io.github.toyota32k.kmp.crossboo.model.chapter.toggleSkip
import io.github.toyota32k.kmp.crossboo.view.ChapterSlider
import io.github.toyota32k.kmp.crossboo.view.ControlPanelButtons
import io.github.toyota32k.kmp.crossboo.view.ControlPanelCommand
import io.github.toyota32k.kmp.crossboo.view.player.CommonPlayerManager.Companion.logger

@Composable
fun MediaPlayer(modifier: Modifier, source: IMediaItem, chapterList: IChapterList) {
    val playerManager = remember { createPlayerManager() }
    DisposableEffect(source) {
        onDispose {
            playerManager.dispose()
        }
    }
    LaunchedEffect(playerManager.duration) {
        chapterList.setup(playerManager.duration)
    }

    val isFullscreen by remember { mutableStateOf(false) }
    playerManager.Player(modifier, source) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Regular UI
                // 下部コントロールバー
//                var seekingByUser: Seconds? by remember { mutableStateOf(null) }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(8.dp)
                ) {
                    ControlPanelButtons(
                        modifier = Modifier.fillMaxWidth(),
                        isPlaying = playerManager.status == PlayerState.PLAYING,
                        isFullscreen = isFullscreen,
                        mutableChapter = chapterList is IMutableChapterList,
                        tint = Color.White,
                        onCommand = { command ->
                            val currentSliderTime: Seconds = chapterList.unnormalize(playerManager.seekPosition, 0f, 1000f)

                            when (command) {
                                ControlPanelCommand.TogglePlay -> {
                                    playerManager.togglePlay()
                                }

                                ControlPanelCommand.JumpToPreviousChapter -> {
                                    chapterList.prev(currentSliderTime)?.apply {
                                        playerManager.seekTo(position)
                                    }
                                }

                                ControlPanelCommand.JumpToNextChapter -> {
                                    chapterList.next(currentSliderTime)?.apply {
                                        playerManager.seekTo(position)
                                    }
                                }

                                ControlPanelCommand.ToggleFullscreen -> {
                                    // not implemented yet.
                                    logger.warn("fullscreen mode is not implemented yet.")
                                }

                                else -> {
                                    if (chapterList is IChapterEditor) {
                                        when (command) {
                                            ControlPanelCommand.AddChapter -> {
                                                chapterList.addChapter(currentSliderTime)
                                            }

                                            ControlPanelCommand.AddChapterAndDisableAfter -> {
                                                chapterList.addChapter(currentSliderTime, skip = true)
                                            }

                                            ControlPanelCommand.AddChapterAndDisableBefore -> {
                                                chapterList.addChapterAndDisableBefore(currentSliderTime)
                                            }

                                            ControlPanelCommand.ToggleChapterBlocked -> {
                                                chapterList.toggleSkip(currentSliderTime)
                                            }

                                            ControlPanelCommand.RemoveNextChapter -> {
                                                chapterList.removeNextChapter(currentSliderTime)
                                            }

                                            ControlPanelCommand.RemovePreviousChapter -> {
                                                chapterList.removePreviousChapter(currentSliderTime)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                    )
                    // シークバーを追加
                    logger.verbose { "sliderPos: ${playerManager.seekPosition}" }
                    ChapterSlider(
                        value = playerManager.seekPosition,
                        valueRange = 0f..1000f,
                        onValueChange = { newValue ->
                            playerManager.sliderSeeking(newValue)
                            logger.debug { "seeking: $newValue" }
                        },
                        onValueChangeFinished = {
                            playerManager.sliderSought()
                            logger.verbose { "sought" }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        chapterList = chapterList,
                    )


                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 再生・一時停止ボタン
                        IconButton(onClick = {
                            playerManager.togglePlay()
                        }) {
                            Icon(
                                imageVector = if (playerManager.status == PlayerState.PLAYING) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = "${playerManager.currentPosition.formatAuto(playerManager.duration)} / ${playerManager.duration.formatAuto()}",
                            color = Color.White
                        )

//                        Column {
//                            Text("sliderPos: ${playerState.sliderPos}", color = Color.Yellow)
//                            Text("currentPosition: ${playerState.currentTime}", color = Color.Yellow)
//                            Text("duration: ${playerState.metadata.duration}", color = Color.Yellow)
//                        }                        // ここに再生時間（00:00 / 05:00）などを追加するのもアリです
                    }
                }
            }
        }
}
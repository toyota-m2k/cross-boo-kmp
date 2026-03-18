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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.toyota32k.kmp.boo.bookmp.model.IMediaItem
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds
import io.github.toyota32k.kmp.boo.bookmp.model.Seconds.Companion.seconds
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterEditor
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterList
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IMutableChapterList
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.addChapterAndDisableBefore
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.removeNextChapter
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.removePreviousChapter
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.toggleSkip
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
    val isFullscreen by remember { mutableStateOf(false) }
    playerManager.Player(modifier, source) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Regular UI
                // 下部コントロールバー
                var seekingByUser: Seconds? by remember { mutableStateOf(null) }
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
                            when (command) {
                                ControlPanelCommand.TogglePlay -> {
                                    playerManager.togglePlay()
                                }

                                ControlPanelCommand.JumpToPreviousChapter -> {
                                    val currentPos = playerManager.currentPosition.sec
                                    chapterList.prev(currentPos)?.apply {
                                        playerManager.seekTo(position.seconds)
                                    }
                                }

                                ControlPanelCommand.JumpToNextChapter -> {
                                    val currentPos = playerManager.currentPosition.sec
                                    chapterList.next(currentPos)?.apply {
                                        playerManager.seekTo(position.seconds)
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
                                                chapterList.addChapter(playerManager.currentPosition.sec)
                                            }

                                            ControlPanelCommand.AddChapterAndDisableAfter -> {
                                                chapterList.addChapter(playerManager.currentPosition.sec, skip = true)
                                            }

                                            ControlPanelCommand.AddChapterAndDisableBefore -> {
                                                chapterList.addChapterAndDisableBefore(playerManager.currentPosition.sec)
                                            }

                                            ControlPanelCommand.ToggleChapterBlocked -> {
                                                chapterList.toggleSkip(playerManager.currentPosition.sec)
                                            }

                                            ControlPanelCommand.RemoveNextChapter -> {
                                                chapterList.removeNextChapter(playerManager.currentPosition.sec)
                                            }

                                            ControlPanelCommand.RemovePreviousChapter -> {
                                                chapterList.removePreviousChapter(playerManager.currentPosition.sec)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                    )
                    // シークバーを追加
                    ChapterSlider(
                        value = (seekingByUser ?: playerManager.currentPosition).sec,
                        valueRange = 0f..1000f,
                        onValueChange = { newValue ->
                            seekingByUser = newValue.seconds
                            logger.verbose { "seeking: $newValue" }
                        },
                        onValueChangeFinished = {
                            val pos = seekingByUser ?: playerManager.currentPosition
                            playerManager.seekTo(pos)
                            seekingByUser = null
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
                            text = "${playerManager.currentPosition.time.formatAuto()} / ${playerManager.duration.time.formatAuto()}",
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
package io.github.toyota32k.kmp.crossboo.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import crossboo.composeapp.generated.resources.Res
import crossboo.composeapp.generated.resources.ic_expand_right
import crossboo.composeapp.generated.resources.ic_marker
import crossboo.composeapp.generated.resources.ic_skip_marker
import org.jetbrains.compose.resources.painterResource

enum class ControlPanelCommand {
    TogglePlay,
    AddChapter,
    AddChapterAndDisableAfter,
    AddChapterAndDisableBefore,
    RemoveNextChapter,
    RemovePreviousChapter,
    ToggleChapterBlocked,
    JumpToNextChapter,
    JumpToPreviousChapter,
    ToggleFullscreen,
}

@Composable
fun ControlPanelButtons(
    modifier: Modifier = Modifier,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    mutableChapter: Boolean,
    tint: Color = Color.White,
    onCommand: (ControlPanelCommand) -> Unit,
    ) {
    Row(modifier) {
        Row {
            // 再生・一時停止ボタン
            IconButton(onClick = {
                onCommand(ControlPanelCommand.TogglePlay)
            }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = tint
                )
            }
            IconButton(onClick = {
                onCommand(ControlPanelCommand.JumpToPreviousChapter)
            }) {
                Icon(
                    //painter = painterResource(Res.drawable.ic_prev_chapter),
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Jump to Previous Chapter",
                    tint = tint,
                )
            }
            IconButton(onClick = {
                onCommand(ControlPanelCommand.JumpToNextChapter)
            }) {
                Icon(
//                    painter = painterResource(Res.drawable.ic_prev_chapter),
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Jump to Next Chapter",
                    tint = tint,
//                    modifier = Modifier.rotate(180f)
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Row(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                if (mutableChapter) {
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.AddChapter)
                    }) {
                        Icon(
                            modifier = Modifier.size(18.dp),
                            painter = painterResource(Res.drawable.ic_marker),
                            contentDescription = "Add Chapter",
                            tint = tint
                        )
                    }
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.ToggleChapterBlocked)
                    }) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            imageVector = Icons.Default.Block,
                            contentDescription = "Block Chapter",
                            tint = tint
                        )
                    }
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.AddChapterAndDisableBefore)
                    }) {
                        Icon(
                            modifier = Modifier.size(18.dp),
                            painter = painterResource(Res.drawable.ic_skip_marker),
                            contentDescription = "Add Disabled Chapter",
                            tint = tint
                        )
                    }
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.AddChapterAndDisableAfter)
                    }) {
                        Icon(
                            modifier = Modifier.size(18.dp).scale(-1f,1f),
                            painter = painterResource(Res.drawable.ic_skip_marker),
                            contentDescription = "Add Disabled Chapter",
                            tint = tint
                        )
                    }
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.RemovePreviousChapter)
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_expand_right),
                            contentDescription = "Remove Previous Chapter",
                            tint = tint,
                            modifier = Modifier.rotate(180f).size(16.dp)
                        )
                    }
                    IconButton(onClick = {
                        onCommand(ControlPanelCommand.RemoveNextChapter)
                    }) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            painter = painterResource(Res.drawable.ic_expand_right),
                            contentDescription = "Remove Next Chapter",
                            tint = tint
                        )
                    }
                }
            }
        }
        Row {
            Row {
                IconButton(
                    onClick = {
                        onCommand(ControlPanelCommand.ToggleFullscreen)
                    }
                ) {
                    Icon(
                        imageVector = if(isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Toggle Fullscreen",
                        tint = tint
                    )
                }

            }
        }
    }


}

@Preview
@Composable
fun ControlPanelButtonsPreview() {
    MaterialTheme {
        ControlPanelButtons(
            isPlaying = false,
            isFullscreen = false,
            mutableChapter = true,
            onCommand = {}
            )
    }
}

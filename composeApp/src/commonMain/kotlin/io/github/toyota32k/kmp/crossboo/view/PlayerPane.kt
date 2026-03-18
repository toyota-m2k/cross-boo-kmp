package io.github.toyota32k.kmp.crossboo.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.toyota32k.kmp.boo.bookmp.model.IMediaItem
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.ChapterEditor
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterEditor
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterList
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IMutableChapterList
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.addChapterAndDisableBefore
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.removeNextChapter
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.removePreviousChapter
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.toggleSkip
import io.github.toyota32k.kmp.crossboo.view.player.MediaPlayer
import io.github.toyota32k.kmp.util.UtLog
import io.github.toyota32k.kmp.util.platform

private val logger = UtLog("Player", null, "io.github.toyota32k.kmp.boo.bookmp.ui")

@Composable
fun PlayerPane(
    videoItem: IMediaItem?,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // プレーヤーの状態を保持

    // JVM版で発生する不具合（再生を開始しても描画が更新されない）を回避するためのパッチ
    val isJvm = platform().isJvm

    var chapterList: IChapterList by remember(videoItem) { mutableStateOf(if(videoItem!=null) ChapterEditor() else IChapterList.Empty) }

    Box(modifier = modifier.background(Color.Black)) {
        if (videoItem != null) {
            MediaPlayer(
                modifier = Modifier.fillMaxSize(),
                source = videoItem,
                chapterList = chapterList
            )
        } else {
            Text(
                text = "動画を選択してください",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
//        Text(
//            text ="loading=${playerState.isLoading} playing=${playerState.isPlaying}",
//            color = Color.White,
//            modifier = Modifier.align(Alignment.TopStart).background(Color.Black)
//            )

        // ハンバーガーメニューボタン
        if (showMenuButton) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
            }
        }
    }
}


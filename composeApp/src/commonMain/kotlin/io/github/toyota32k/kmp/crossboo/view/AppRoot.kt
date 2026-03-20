package io.github.toyota32k.kmp.crossboo.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import io.github.toyota32k.kmp.crossboo.AppSettings
import io.github.toyota32k.kmp.crossboo.model.EmptyMediaSource
import io.github.toyota32k.kmp.crossboo.model.IMediaItem
import io.github.toyota32k.kmp.crossboo.model.IMediaSource
import io.github.toyota32k.kmp.crossboo.model.MediaSource
import io.github.toyota32k.kmp.util.UtLog
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val adaptiveInfo = currentWindowAdaptiveInfo()
    var isListVisible by remember { mutableStateOf(true) }
    val isWideScreen = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    // ドロワーの状態管理（OpenかClosedか）
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var selectedVideo by remember { mutableStateOf<IMediaItem?>(null) }
    var mediaSource by remember { mutableStateOf<IMediaSource>(EmptyMediaSource)}
    val logger = UtLog("Root", null, "io.github.toyota32k.kmp.boo.bookmp.ui")
    val appSettings: AppSettings = koinInject()

    LaunchedEffect(isWideScreen) {
        if (isWideScreen && drawerState.isOpen) {
            // ワイド画面になった、かつドロワーが開いていたら閉じる
            drawerState.close()
        }
    }
    LaunchedEffect(Unit) {
        if (appSettings.targetFolder!=null) {
            val src = MediaSource.listLocalFilesIn(appSettings.targetFolder!!)
            if (src!=null) {
                mediaSource = src
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isWideScreen, // ワイド画面ではスワイプ無効
        drawerContent = {
            // ここに VideoListPane を置く
            ModalDrawerSheet {
                ItemListPane(mediaSource=mediaSource, selectedVideo = selectedVideo, modifier = Modifier.fillMaxSize(),
                    onVideoClick = { videoItem ->
                        selectedVideo = videoItem
                    },
                    onAddVideo = {
                        scope.launch {
                        }
                    },
                    onClearAll = {
                        mediaSource = EmptyMediaSource
                    })
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Cross Boo Player") },
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch {
                                if (isWideScreen) {
                                    isListVisible = !isListVisible // Wide時は変数を切り替え
                                } else {
                                    drawerState.open() // Narrow時はドロワーを開く
                                }
                            }
                        }) {
                            Icon(Icons.Default.Menu, contentDescription = "メニュー")
                        }             // モバイル（非ワイド）時のみメニューボタンを表示
                    }
                )
            }
        ) { innerPadding ->
            // innerPadding を使うことで、TopBar と被らない位置にコンテンツを配置できる
            Box(Modifier.padding(innerPadding)) {
                if (isWideScreen) {
                    // デスクトップなら「ドロワー」ではなく、自前で Row で並べる
                    Row {
// リスト部分をアニメーション化
                        AnimatedVisibility(
                            visible = isListVisible,
                            enter = expandHorizontally() + fadeIn(), // 横に広がりながらフェードイン
                            exit = shrinkHorizontally() + fadeOut()  // 横に縮みながらフェードアウト
                        ) {
                            ItemListPane(
                                mediaSource=mediaSource,
                                selectedVideo = selectedVideo,
                                modifier = Modifier.width(300.dp).fillMaxHeight(),
                                onVideoClick = { videoItem ->
                                    selectedVideo = videoItem
                                },
                                onAddVideo = {
                                    scope.launch {
                                        val src = MediaSource.getLocalSource()
                                        if (src!=null) {
                                            mediaSource = src
                                            appSettings.targetFolder = src.parent?.path
                                        }
                                    }
                                },
                                onClearAll = {
                                    mediaSource = EmptyMediaSource
                                })
                        }
                        PlayerPane(modifier = Modifier.weight(1f).fillMaxHeight(), videoItem = selectedVideo, showMenuButton = !isWideScreen,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            })
                    }
                } else {
                    // スマホならプレーヤーのみ（リストはドロワーで出てくる）
                    PlayerPane(modifier = Modifier.fillMaxSize(), videoItem = selectedVideo, showMenuButton = !isWideScreen,
                        onMenuClick = {
                            scope.launch { drawerState.open() }
                        })
                }
            }
        }
    }
}

@Preview
@Composable
fun AppRootPreview() {
    MaterialTheme {
        AppRoot()
    }
}

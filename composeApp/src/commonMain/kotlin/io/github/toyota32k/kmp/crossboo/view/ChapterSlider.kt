package io.github.toyota32k.kmp.crossboo.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IChapterList
import io.github.toyota32k.kmp.boo.bookmp.model.chapter.IMutableChapterList
import io.github.toyota32k.kmp.util.UtLog

val logger = UtLog("Slider", null,"io.github.toyota32k.kmp.crossboo.")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterSlider(
    modifier: Modifier = Modifier,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    chapterList: IChapterList,
    onValueChange: (Float) -> Unit = {},
    onValueChangeFinished: () -> Unit = {},
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier,
        track = { sliderState ->
            CustomChapterTrack(
                sliderState = sliderState,
                chapterList = chapterList,
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomChapterTrack(
    sliderState: SliderState,
    chapterList: IChapterList
) {
    if (chapterList !is IMutableChapterList) return
    val chapterInfo by chapterList.flow.collectAsState()
//    val chapterInfo by (chapterList as? IMutableChapterList)?.flow?.collectAsState() ?: mutableStateOf(chapterList.listSnapshot())
            // if (chapterList is IMutableChapterList) chapterList.flow.collectAsState() else mutableStateOf(chapterList.listSnapshot())
    key(chapterInfo) {
        logger.debug("CustomChapterTrack: ${chapterInfo.chapters.size}")
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            val trackWidth = size.width
            val trackHeight = size.height
            val trackBarBaseY = trackHeight - 4.dp.toPx() // トラックバーのベース位置
            val min = sliderState.valueRange.start
            val max = sliderState.valueRange.endInclusive
            if (max - min < 0.01f) return@Canvas // 値の範囲が小さすぎる場合は描画しない

            drawLine(
                color = Color.Gray,
                start = Offset(0f, trackBarBaseY),
                end = Offset(trackWidth, trackBarBaseY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Butt
            )

            // 各チャプターの範囲を描画
            chapterInfo.rangeSource.enabledRanges(duration = max).forEach { range ->
                val startX = trackWidth * range.start / max
                val endX = trackWidth * range.end / max

                drawLine(
                    color = Color.Blue,
                    start = Offset(startX, trackBarBaseY),
                    end = Offset(endX, trackBarBaseY),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            // チャプター位置のピンを描画
            val path = PathParser().parsePathString("M 12 22L 4.5 3.71 5.21 3 12 6 18.79 3 19.5 3.71 12 22Z").toPath()
            val bounds = path.getBounds()
            val scale = 16.dp.toPx() / bounds.width
            val iconWidth = bounds.width * scale
            val iconHeight = bounds.height * scale
            chapterInfo.chapters.forEach { chapter ->
                val x = trackWidth * (chapter.position / max).coerceIn(0f, 1f)

                translate(
                    left = x - iconWidth / 2,
                    top = trackBarBaseY - 3.dp.toPx() - iconHeight
                ) {
                    scale(scale, scale, pivot = Offset(bounds.width / 2, bounds.height / 2)) {
                        drawPath(path = path, color = Color.Green, style = Fill)
                    }
                }
            }

        }
    }
}

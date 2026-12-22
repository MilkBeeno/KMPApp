package com.hlc.kmpapp.auth.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.hlc.kmpapp.SystemBackHandler
import com.hlc.kmpapp.auth.domain.AvatarCrop
import com.hlc.kmpapp.auth.domain.CropPixels
import com.hlc.kmpapp.designsystem.components.KmpNavBar
import com.hlc.kmpapp.designsystem.components.KmpTextButton
import com.hlc.kmpapp.designsystem.foundation.KmpSize
import com.hlc.kmpapp.designsystem.theme.KmpTheme
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.crop_done
import com.hlc.kmpapp.resources.crop_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** 把选中的图片裁成正方形：拖动移动，双指缩放。 */
@Composable
internal fun AvatarCropScreen(
    image: ImageBitmap,
    onDone: (ImageBitmap) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val crop = remember(image) { AvatarCrop(image.width, image.height) }
    var window by remember(image) { mutableStateOf(crop.initial()) }
    SystemBackHandler(enabled = true, onBack = onCancel)
    Surface(modifier = modifier.fillMaxSize(), color = KmpTheme.colors.surface.canvas) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.safeDrawingPadding()) {
            // 完成按钮放在顶栏：横屏时图片占满高度，放在下面会被挤出屏幕
            KmpNavBar(title = stringResource(Res.string.crop_title), onBack = onCancel) {
                KmpTextButton(
                    label = stringResource(Res.string.crop_done),
                    onClick = { onDone(image.cropped(crop.pixels(window), crop.outputSide(window))) },
                    modifier = Modifier.testTag(AuthTestTags.CROP_DONE),
                )
            }
            Canvas(
                Modifier
                    // 正方形，边长取可用宽度和剩余高度里较小的
                    .weight(1f, fill = false)
                    .widthIn(max = KmpSize.Form.maxWidth)
                    .aspectRatio(1f)
                    .clipToBounds()
                    .pointerInput(crop) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            // 屏幕上的一个像素对应原图的多少像素
                            val scale = window.side / size.width
                            window = crop.transform(window, pan.x * scale, pan.y * scale, zoom)
                        }
                    },
            ) {
                val source = crop.pixels(window)
                drawImage(
                    image = image,
                    srcOffset = IntOffset(source.left, source.top),
                    srcSize = IntSize(source.side, source.side),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
    }
}

/** 取出 [source] 这一块，缩放到边长 [outputSide]。 */
internal fun ImageBitmap.cropped(source: CropPixels, outputSide: Int): ImageBitmap {
    val output = ImageBitmap(outputSide, outputSide)
    Canvas(output).drawImageRect(
        image = this,
        srcOffset = IntOffset(source.left, source.top),
        srcSize = IntSize(source.side, source.side),
        dstSize = IntSize(outputSide, outputSide),
        paint = Paint().apply { filterQuality = FilterQuality.High },
    )
    return output
}

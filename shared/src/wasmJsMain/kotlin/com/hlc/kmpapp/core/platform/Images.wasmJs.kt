@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.hlc.kmpapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import kotlin.io.encoding.Base64

/** 用浏览器的文件选择框。 */
@Composable
internal actual fun rememberImagePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        {
            pickImageAsJpegBase64(PICKED_IMAGE_MAX_SIDE, JPEG_QUALITY / PERCENT) { base64 ->
                currentOnPicked(Base64.decode(base64))
            }
        }
    }
}

internal actual fun ImageBitmap.encodeToJpeg(quality: Int): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, quality)?.bytes ?: ByteArray(0)

/**
 * 让用户选一张图，由浏览器解码、按拍摄方向转正、缩小后转成 JPEG，以 Base64 交回。
 * 取消选择或图片读不出来时不回调。
 */
private fun pickImageAsJpegBase64(maxSide: Int, quality: Double, onPicked: (String) -> Unit): Unit = js(
    """{
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/*';
        input.onchange = async () => {
            const file = input.files && input.files[0];
            if (!file) return;
            try {
                const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
                const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
                const canvas = document.createElement('canvas');
                canvas.width = Math.max(1, Math.round(bitmap.width * scale));
                canvas.height = Math.max(1, Math.round(bitmap.height * scale));
                const context = canvas.getContext('2d');
                // JPEG 没有透明通道，透明处垫白
                context.fillStyle = '#fff';
                context.fillRect(0, 0, canvas.width, canvas.height);
                context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
                onPicked(canvas.toDataURL('image/jpeg', quality).split(',')[1]);
            } catch (e) {
                // 不是浏览器能解码的图片
            }
        };
        input.click();
    }""",
)

private const val PERCENT = 100.0

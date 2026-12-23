package com.hlc.kmpapp.auth.domain

import kotlin.math.min
import kotlin.math.roundToInt

/** 裁剪框在原图上的位置：中心点和边长，单位是原图的像素。 */
internal data class CropWindow(val centerX: Float, val centerY: Float, val side: Float)

/** 裁剪框取整后的位置，保证落在图片里。 */
internal data class CropPixels(val left: Int, val top: Int, val side: Int)

/** 头像裁剪的几何计算：裁剪框始终是正方形，并且不会超出图片。 */
internal class AvatarCrop(private val imageWidth: Int, private val imageHeight: Int) {
    private val maxSide = min(imageWidth, imageHeight).toFloat()
    private val minSide = maxSide / MAX_ZOOM

    /** 居中、尽可能大。 */
    fun initial(): CropWindow = CropWindow(imageWidth / 2f, imageHeight / 2f, maxSide)

    /**
     * 拖动和缩放后的裁剪框。
     *
     * @param panX 手指的位移，已换算成原图像素；图片跟着手指走，所以裁剪框往反方向移。
     * @param zoom 大于 1 是放大图片，也就是裁剪框变小。
     */
    fun transform(window: CropWindow, panX: Float, panY: Float, zoom: Float): CropWindow {
        val side = (window.side / zoom).coerceIn(minSide, maxSide)
        val half = side / 2
        return CropWindow(
            centerX = (window.centerX - panX).coerceIn(half, imageWidth - half),
            centerY = (window.centerY - panY).coerceIn(half, imageHeight - half),
            side = side,
        )
    }

    /** 分别取整可能让右边或下边多出一个像素，所以先定边长，再把左上角夹回图片里。 */
    fun pixels(window: CropWindow): CropPixels {
        val side = window.side.roundToInt().coerceIn(1, min(imageWidth, imageHeight))
        return CropPixels(
            left = (window.centerX - side / 2f).roundToInt().coerceIn(0, imageWidth - side),
            top = (window.centerY - side / 2f).roundToInt().coerceIn(0, imageHeight - side),
            side = side,
        )
    }

    /** 输出图片的边长：不放大，也不超过 [OUTPUT_MAX_SIDE]。 */
    fun outputSide(window: CropWindow): Int = min(OUTPUT_MAX_SIDE, window.side.roundToInt()).coerceAtLeast(1)

    companion object {
        const val OUTPUT_MAX_SIDE: Int = 1024
        private const val MAX_ZOOM = 4f
    }
}

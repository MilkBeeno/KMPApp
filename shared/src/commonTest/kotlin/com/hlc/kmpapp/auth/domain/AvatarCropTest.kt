package com.hlc.kmpapp.auth.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class AvatarCropTest {
    private val crop = AvatarCrop(imageWidth = 4000, imageHeight = 3000)

    @Test
    fun startsCenteredAndAsLargeAsPossible() {
        assertEquals(CropWindow(2000f, 1500f, 3000f), crop.initial())
        assertEquals(CropPixels(left = 500, top = 0, side = 3000), crop.pixels(crop.initial()))
    }

    @Test
    fun windowNeverLeavesTheImage() {
        val right = crop.transform(crop.initial(), panX = -10_000f, panY = -10_000f, zoom = 1f)
        assertEquals(CropWindow(2500f, 1500f, 3000f), right)

        val left = crop.transform(crop.initial(), panX = 10_000f, panY = 10_000f, zoom = 1f)
        assertEquals(CropWindow(1500f, 1500f, 3000f), left)
    }

    @Test
    fun draggingMovesTheWindowAgainstTheFinger() {
        val zoomed = crop.transform(crop.initial(), 0f, 0f, zoom = 2f)

        val moved = crop.transform(zoomed, panX = 100f, panY = -50f, zoom = 1f)

        assertEquals(CropWindow(1900f, 1550f, 1500f), moved)
    }

    @Test
    fun zoomIsLimitedBothWays() {
        assertEquals(750f, crop.transform(crop.initial(), 0f, 0f, zoom = 100f).side)
        assertEquals(3000f, crop.transform(crop.initial(), 0f, 0f, zoom = 0.01f).side)
    }

    @Test
    fun roundedPixelsStayInsideOddSizedImages() {
        val odd = AvatarCrop(imageWidth = 1001, imageHeight = 1001)
        val corner = odd.transform(odd.initial(), panX = -10_000f, panY = -10_000f, zoom = 2f)

        val pixels = odd.pixels(corner)

        assertEquals(1001, pixels.left + pixels.side)
        assertEquals(1001, pixels.top + pixels.side)
    }

    @Test
    fun outputIsNeverUpscaledOrLargerThanTheLimit() {
        assertEquals(1024, crop.outputSide(crop.initial()))
        assertEquals(750, crop.outputSide(crop.transform(crop.initial(), 0f, 0f, zoom = 100f)))
        assertEquals(300, AvatarCrop(300, 500).let { it.outputSide(it.initial()) })
    }
}

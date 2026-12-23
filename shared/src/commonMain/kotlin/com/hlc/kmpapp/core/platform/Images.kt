package com.hlc.kmpapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * 记住一个从相册选图的入口，返回的函数用来打开系统的选图界面。
 *
 * [onPicked] 收到的是转正并缩小过的 JPEG（最长边不超过 [PICKED_IMAGE_MAX_SIDE]）；
 * 用户取消或图片读不出来时不回调。三端都只从相册选，不需要相册权限。
 */
@Composable
internal expect fun rememberImagePicker(onPicked: (ByteArray) -> Unit): () -> Unit

/** 编码成 JPEG。 */
internal expect fun ImageBitmap.encodeToJpeg(quality: Int = JPEG_QUALITY): ByteArray

internal const val PICKED_IMAGE_MAX_SIDE: Int = 2048
internal const val JPEG_QUALITY: Int = 90

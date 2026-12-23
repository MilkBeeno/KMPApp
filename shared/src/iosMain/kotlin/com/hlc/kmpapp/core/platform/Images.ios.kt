package com.hlc.kmpapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIRectFill
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

/** 用系统的 PHPicker，不需要相册权限。 */
@Composable
internal actual fun rememberImagePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    // 选择器只弱引用它的代理，所以代理要由这里一直拿着
    val delegate = remember { PickerDelegate { currentOnPicked(it) } }
    return remember(delegate) {
        {
            val configuration = PHPickerConfiguration().apply {
                filter = PHPickerFilter.imagesFilter
                selectionLimit = 1
            }
            val picker = PHPickerViewController(configuration)
            picker.delegate = delegate
            // 点的时候才找当前显示的界面：界面测试里没有宿主控制器，组合时去取会失败
            topViewController()?.presentViewController(picker, animated = true, completion = null)
        }
    }
}

internal actual fun ImageBitmap.encodeToJpeg(quality: Int): ByteArray =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, quality)?.bytes ?: ByteArray(0)

private class PickerDelegate(private val onPicked: (ByteArray) -> Unit) :
    NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val provider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return
        provider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
            val bytes = data?.let(::normalized) ?: return@loadDataRepresentationForTypeIdentifier
            dispatch_async(dispatch_get_main_queue()) { onPicked(bytes) }
        }
    }
}

/** 当前窗口里最上面那个界面。 */
private fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }
    var top = window?.rootViewController
    while (true) top = top?.presentedViewController ?: return top
}

/** 重新画一遍：UIKit 会按拍摄方向转正，顺便缩小到最长边不超过上限。 */
@OptIn(ExperimentalForeignApi::class)
private fun normalized(data: NSData): ByteArray? {
    val image = UIImage.imageWithData(data) ?: return null
    val (width, height) = image.size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) return null
    val scale = minOf(1.0, PICKED_IMAGE_MAX_SIDE / maxOf(width, height))
    val size = CGSizeMake(width * scale, height * scale)
    UIGraphicsBeginImageContextWithOptions(size, true, 1.0)
    val bounds = CGRectMake(0.0, 0.0, width * scale, height * scale)
    // JPEG 没有透明通道，透明处垫白
    UIColor.whiteColor.setFill()
    UIRectFill(bounds)
    image.drawInRect(bounds)
    val redrawn = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return redrawn?.let { UIImageJPEGRepresentation(it, JPEG_QUALITY / PERCENT) }?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).also { bytes ->
    if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
}

private const val PERCENT = 100.0

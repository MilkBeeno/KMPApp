package com.hlc.kmpapp

import androidx.compose.runtime.Composable

/** 处理系统返回：Android 返回键与手势、iOS 边缘右滑、浏览器后退。嵌套时最内层启用的那个生效。 */
@Composable
internal expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)

package com.hlc.kmpapp

actual fun platformName(): String = "Android ${android.os.Build.VERSION.RELEASE}"

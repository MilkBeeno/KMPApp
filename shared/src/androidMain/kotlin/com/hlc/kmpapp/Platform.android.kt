package com.hlc.kmpapp

internal actual fun platformName(): String = "Android ${android.os.Build.VERSION.RELEASE}"

internal actual fun platformRequiresSignIn(): Boolean = false

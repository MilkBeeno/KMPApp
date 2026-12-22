package com.hlc.kmpapp

import platform.UIKit.UIDevice

internal actual fun platformName(): String =
    "${UIDevice.currentDevice.systemName} ${UIDevice.currentDevice.systemVersion}"

internal actual fun platformRequiresSignIn(): Boolean = false

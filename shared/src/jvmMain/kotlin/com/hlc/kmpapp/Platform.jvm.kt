package com.hlc.kmpapp

internal actual fun platformName(): String = "${System.getProperty("os.name")} (Desktop)"

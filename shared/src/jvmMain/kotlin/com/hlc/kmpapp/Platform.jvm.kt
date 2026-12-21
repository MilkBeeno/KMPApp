package com.hlc.kmpapp

actual fun platformName(): String = "${System.getProperty("os.name")} (Desktop)"

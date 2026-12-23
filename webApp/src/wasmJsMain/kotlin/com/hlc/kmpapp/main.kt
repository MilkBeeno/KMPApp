package com.hlc.kmpapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
public fun main(): Unit {
    val container = createAppContainer()
    ComposeViewport { App(container) }
}

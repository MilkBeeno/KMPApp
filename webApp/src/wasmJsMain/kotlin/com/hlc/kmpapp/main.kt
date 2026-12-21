package com.hlc.kmpapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
public fun main(): Unit {
    ComposeViewport { App() }
}

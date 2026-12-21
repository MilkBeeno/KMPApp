package com.hlc.kmpapp

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

public fun main(): Unit = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "KMPApp",
        state = rememberWindowState(width = INITIAL_WINDOW_WIDTH, height = INITIAL_WINDOW_HEIGHT),
    ) { App() }
}

private val INITIAL_WINDOW_WIDTH = 900.dp
private val INITIAL_WINDOW_HEIGHT = 640.dp

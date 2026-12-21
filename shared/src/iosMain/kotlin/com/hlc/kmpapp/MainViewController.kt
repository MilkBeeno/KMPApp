package com.hlc.kmpapp

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Creates the shared Compose controller for the SwiftUI host. Call on the main thread. */
public fun MainViewController(): UIViewController = ComposeUIViewController { App() }

package com.hlc.kmpapp

import androidx.compose.ui.window.ComposeUIViewController
import com.hlc.kmpapp.core.storage.platformStores
import platform.UIKit.UIViewController

private val container by lazy { AppContainer(platformStores()) }

/** Creates the shared Compose controller for the SwiftUI host. Call on the main thread. */
public fun MainViewController(): UIViewController = ComposeUIViewController { App(container) }

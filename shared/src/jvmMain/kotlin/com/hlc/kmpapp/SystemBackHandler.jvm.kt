package com.hlc.kmpapp

import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back action on this platform; screens provide their own back button.
}

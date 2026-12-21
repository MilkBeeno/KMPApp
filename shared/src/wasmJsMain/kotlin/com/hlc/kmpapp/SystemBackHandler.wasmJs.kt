package com.hlc.kmpapp

import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Browser history is not used for in-app navigation; screens provide a back button.
}

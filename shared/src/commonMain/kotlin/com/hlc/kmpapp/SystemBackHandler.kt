package com.hlc.kmpapp

import androidx.compose.runtime.Composable

/** Handles the platform back action while [enabled]; a no-op on platforms without one. */
@Composable
internal expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)

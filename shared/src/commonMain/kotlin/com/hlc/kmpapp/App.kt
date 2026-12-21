package com.hlc.kmpapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hlc.kmpapp.counter.Counter
import com.hlc.kmpapp.designsystem.gallery.DesignSystemGalleryScreen
import com.hlc.kmpapp.ui.AppTheme
import com.hlc.kmpapp.ui.HomeScreen

/** Shared application entry point for Android, iOS, and Web hosts. */
@Composable
public fun App(modifier: Modifier = Modifier): Unit {
    var count by rememberSaveable { mutableIntStateOf(Counter.INITIAL) }
    var showDesignSystem by rememberSaveable { mutableStateOf(false) }
    SystemBackHandler(enabled = showDesignSystem) { showDesignSystem = false }
    AppTheme {
        if (showDesignSystem) {
            DesignSystemGalleryScreen(onBack = { showDesignSystem = false }, modifier = modifier)
        } else {
            HomeScreen(
                count = count,
                platform = platformName(),
                onIncrement = { count = Counter.increment(count) },
                onReset = { count = Counter.reset() },
                onOpenDesignSystem = { showDesignSystem = true },
                modifier = modifier,
            )
        }
    }
}

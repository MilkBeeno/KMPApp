package com.hlc.kmpapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun App() {
    var count by rememberSaveable { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF5266D6))) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF5F6FC)) {
            Column(
                modifier = Modifier.safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("KMPApp", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(12.dp))
                Text("One codebase. Three platforms.", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Running on ${platformName()}")
                Spacer(Modifier.height(32.dp))
                Card {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Shared UI is ready", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { count++ }) { Text("Clicked $count times") }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("com.hlc.kmpapp", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

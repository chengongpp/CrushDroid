package com.crushdroid

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.crushdroid.ui.CrushApp

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "CrushDroid — Crush 1.0.0 Client",
        state = rememberWindowState(width = 1120.dp, height = 780.dp),
    ) {
        CrushApp()
    }
}

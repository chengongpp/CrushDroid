package com.crushdroid

import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.crushdroid.ui.CrushApp
import javax.imageio.ImageIO

fun main() = application {
    val windowIcon = Thread.currentThread().contextClassLoader
        ?.getResourceAsStream("crushdroid_icon.png")
        ?.use { ImageIO.read(it) }
        ?.toPainter()

    Window(
        onCloseRequest = ::exitApplication,
        title = "CrushDroid — Crush 1.0.0 Client",
        icon = windowIcon,
        state = rememberWindowState(width = 1120.dp, height = 780.dp),
    ) {
        CrushApp()
    }
}

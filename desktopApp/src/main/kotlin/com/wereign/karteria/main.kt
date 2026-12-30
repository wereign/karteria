package com.wereign.karteria

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.wereign.karteria.data.openKarteriaStore

fun main() {
    val store = openKarteriaStore()
    application {
        // Phone-sized until the desktop app gets its own layout.
        val window = rememberWindowState(size = DpSize(420.dp, 800.dp))
        Window(onCloseRequest = ::exitApplication, state = window, title = APP_NAME) {
            App(store)
        }
    }
}

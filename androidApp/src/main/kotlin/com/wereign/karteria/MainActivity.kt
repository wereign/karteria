package com.wereign.karteria

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        styleSystemBars(isDark = true)
        super.onCreate(savedInstanceState)
        val store = (application as KarteriaApplication).store
        setContent { App(store, onDarkChange = ::styleSystemBars) }
    }

    /** Light icons on the dark theme and dark icons on the light one, whatever the phone's own theme is. */
    private fun styleSystemBars(isDark: Boolean) {
        val style = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

package com.wereign.karteria

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wereign.karteria.pages.Page

class KarteriaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        styleSystemBars(isDark = true)
        super.onCreate(savedInstanceState)
        val app = application as KarteriaApplication
        // A restored activity already knows which page it was on.
        val onAccount = savedInstanceState == null && intent.getBooleanExtra(ON_ACCOUNT, false)
        val startPage = if (onAccount) Page.Account else Page.Workout
        setContent { App(app.store, app.icon, startPage, onDarkChange = ::styleSystemBars) }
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

    companion object {
        private const val ON_ACCOUNT = "onAccount"

        /**
         * For just before the icon changes. Android closes a window that was opened from the launcher entry
         * being turned off, so this replaces it with one opened from the activity itself, on the same page.
         */
        fun stayOpenOnAccount(context: Context) {
            val activity = ComponentName(context, KarteriaActivity::class.java)
            val oldWindows = context.getSystemService(ActivityManager::class.java).appTasks
                .filter { it.taskInfo?.baseIntent?.component != activity }
            if (oldWindows.isEmpty()) return
            context.startActivity(
                // The same as from the launcher, so tapping the icon later returns to this window.
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(activity)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION,
                    )
                    .putExtra(ON_ACCOUNT, true),
            )
            oldWindows.forEach { it.finishAndRemoveTask() }
        }
    }
}

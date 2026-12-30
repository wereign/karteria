package com.wereign.karteria

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PageContent
import com.wereign.karteria.pages.PhoneLayout
import com.wereign.karteria.ui.KarteriaTheme

const val APP_NAME = "kartería"

/** [onDarkChange] is told whether the app is dark, at the start and whenever that changes. */
@Composable
fun App(
    store: KarteriaStore,
    icon: LauncherIcon? = null,
    startPage: Page = Page.Workout,
    onDarkChange: (Boolean) -> Unit = {},
) {
    LaunchedEffect(store) { store.addStarterExercises() }

    // Draw nothing until the settings are read, so the app never flashes in the wrong theme.
    val settings by store.settings.collectAsState(initial = null)
    val theme = settings?.theme ?: return

    KarteriaTheme(theme) {
        val isDark = KarteriaTheme.colors.isDark
        LaunchedEffect(isDark) { onDarkChange(isDark) }
        PhoneLayout(startPage = startPage) { page -> PageContent(page, icon) }
    }
}

package com.wereign.karteria

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.rememberNavController
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.library.LibraryNavigation
import com.wereign.karteria.library.LibraryPage
import com.wereign.karteria.library.WorkoutPage
import com.wereign.karteria.library.library
import com.wereign.karteria.library.libraryScreens
import com.wereign.karteria.library.rememberLibraryActions
import com.wereign.karteria.pages.AccountPage
import com.wereign.karteria.pages.HistoryPage
import com.wereign.karteria.pages.Page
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

    // Draw nothing until everything is read, so the app never flashes empty or in the wrong theme.
    val library = remember(store) { store.library() }.collectAsState(initial = null)
    val theme by remember(library) { derivedStateOf { library.value?.settings?.theme } }

    KarteriaTheme(theme ?: return) {
        val isDark = KarteriaTheme.colors.isDark
        LaunchedEffect(isDark) { onDarkChange(isDark) }
        val controller = rememberNavController()
        val navigation = remember(controller) { LibraryNavigation(controller) }
        val libraryActions = rememberLibraryActions(store, navigation)
        val screens: NavGraphBuilder.() -> Unit =
            remember(store, library, navigation) { { libraryScreens(store, library, navigation) } }
        PhoneLayout(controller, startPage, screens) { page ->
            when (page) {
                Page.Workout -> library.value?.let { data -> WorkoutPage(data, onOpen = { navigation.openRoutine(it.id) }) }
                Page.History -> HistoryPage()
                Page.Library -> library.value?.let { LibraryPage(it, libraryActions) }
                Page.Account -> AccountPage(icon)
            }
        }
    }
}

package com.wereign.karteria.pages

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.shrinkWhenPressed

private val BAR_HEIGHT = 76.dp

/**
 * The pages with a navigation bar below. Back goes to Workout first, and from there leaves the app.
 * [screens] are opened on top of a page. They use the whole window, without the bar.
 */
@Composable
fun PhoneLayout(
    navController: NavHostController = rememberNavController(),
    startPage: Page = Page.Workout,
    screens: NavGraphBuilder.() -> Unit = {},
    pageContent: @Composable (Page) -> Unit,
) {
    val current by navController.currentBackStackEntryAsState()
    val route = current?.destination?.route ?: Page.Workout.route
    val selected = Page.entries.find { it.route == route }

    Column(Modifier.fillMaxSize().background(KarteriaTheme.colors.background)) {
        NavHost(
            navController = navController,
            startDestination = Page.Workout.route,
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            // Pages switch instantly. The back gesture has its own transitions, and by default Android
            // shrinks the old page towards the centre.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            predictivePopEnterTransition = { EnterTransition.None },
            predictivePopExitTransition = { ExitTransition.None },
        ) {
            for (page in Page.entries) {
                screen(page.route) { Box(Modifier.fillMaxSize().aboveKeyboard()) { pageContent(page) } }
            }
            screens()
        }
        if (selected != null) NavigationBar(selected, onSelect = navController::open)
    }

    // Opened on top of Workout, so back still goes there.
    LaunchedEffect(Unit) { if (startPage != Page.Workout) navController.open(startPage) }
}

/** Switching shows both screens for a moment, so each one hides what is behind it. */
internal fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    Box(Modifier.fillMaxSize().background(KarteriaTheme.colors.background)) { content(entry) }
}

/** The keyboard first covers the navigation bar, and only what it covers beyond that needs room. */
@Composable
private fun Modifier.aboveKeyboard() = consumeWindowInsets(WindowInsets.navigationBars)
    .consumeWindowInsets(PaddingValues(bottom = BAR_HEIGHT))
    .imePadding()

/** Keeps only Workout underneath, and saves the state of the page being left. */
private fun NavHostController.open(page: Page) = navigate(page.route) {
    popUpTo(Page.Workout.route) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun NavigationBar(selected: Page, onSelect: (Page) -> Unit) {
    val colors = KarteriaTheme.colors
    Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT - 1.dp).padding(horizontal = 8.dp).selectableGroup(),
        ) {
            for (page in Page.entries) {
                NavigationItem(page, page == selected, onClick = { onSelect(page) })
            }
        }
    }
}

@Composable
private fun NavigationItem(page: Page, selected: Boolean, onClick: () -> Unit) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val content = if (selected) colors.onPrimary else colors.ink
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .shrinkWhenPressed(interactions)
            .focusOutline(interactions, Shapes.button)
            .clip(Shapes.button)
            .background(if (selected) colors.primary else Color.Transparent)
            .selectable(selected, interactions, indication = null, role = Role.Tab, onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 18.dp),
    ) {
        // The visible label names the selected item, so only the others need a name on the icon.
        Icon(page.icon, contentDescription = page.title.takeUnless { selected }, tint = content)
        if (selected) Text(page.title, color = content, style = KarteriaTheme.type.label, maxLines = 1)
    }
}

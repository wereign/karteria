package com.wereign.karteria.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wereign.karteria.LauncherIcon
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.Spacing

/** The main pages, in the order they are listed. */
enum class Page(val route: String, val title: String, val icon: ImageVector, internal val emptyText: String) {
    Workout("workout", "Workout", KarteriaIcons.Workout, "Your routines will show up here."),
    History("history", "History", KarteriaIcons.History, "Finished workouts will show up here."),
    Library("library", "Library", KarteriaIcons.Library, "Your exercises will show up here."),
    Account("account", "Account", KarteriaIcons.Account, "Your settings will show up here."),
}

/**
 * A page without any navigation around it, so phone and laptop layouts can share it.
 * [icon] is only there on devices that can recolour the app's icon.
 */
@Composable
fun PageContent(page: Page, icon: LauncherIcon? = null) {
    Column(Modifier.fillMaxSize().padding(Spacing.page), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        Text(page.title, style = KarteriaTheme.type.h1, modifier = Modifier.semantics { heading() })
        if (page == Page.Account && icon != null) {
            Text("Settings", style = KarteriaTheme.type.h3, modifier = Modifier.semantics { heading() })
            IconSetting(icon)
        } else {
            Text(page.emptyText, color = KarteriaTheme.colors.muted)
        }
    }
}

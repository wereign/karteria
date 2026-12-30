package com.wereign.karteria.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.wereign.karteria.LauncherIcon
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.Spacing

/** The main pages, in the order they are listed. */
enum class Page(val route: String, val title: String, val icon: ImageVector) {
    Workout("workout", "Workout", KarteriaIcons.Workout),
    History("history", "History", KarteriaIcons.History),
    Library("library", "Library", KarteriaIcons.Library),
    Account("account", "Account", KarteriaIcons.Account),
}

@Composable
internal fun PageTitle(page: Page) = SectionTitle(page.title, style = KarteriaTheme.type.h1)

@Composable
internal fun HistoryPage() = SimplePage(Page.History) {
    Text("Finished workouts will show up here.", color = KarteriaTheme.colors.muted)
}

/** [icon] is only there on devices that can recolour the app's icon. */
@Composable
internal fun AccountPage(icon: LauncherIcon?) = SimplePage(Page.Account) {
    if (icon == null) {
        Text("Your settings will show up here.", color = KarteriaTheme.colors.muted)
    } else {
        SectionTitle("Settings")
        IconSetting(icon)
    }
}

@Composable
private fun SimplePage(page: Page, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(Spacing.page), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        PageTitle(page)
        content()
    }
}

@Composable
internal fun WorkoutPage() = SimplePage(Page.Workout) {
    Text("No routines yet. Create one in the Library.", color = KarteriaTheme.colors.muted)
}

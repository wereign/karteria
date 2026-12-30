package com.wereign.karteria

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.Settings
import com.wereign.karteria.data.Theme
import com.wereign.karteria.data.openTestStore
import com.wereign.karteria.pages.Page
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.time.Clock
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** Renders every page and screen at phone size to build/look, for checking by eye. */
@OptIn(ExperimentalTestApi::class)
class PageSheet {
    private val icon = object : LauncherIcon {
        override val staysRed = true
        override fun change(staysRed: Boolean) = Unit
    }

    @Test
    fun renderEveryPageInBothThemes() {
        for (theme in listOf(Theme.Dark, Theme.Light)) render(theme.name.lowercase(), theme, fontScale = 1f)
    }

    @Test
    fun renderWithVeryLargeText() = render("large-text", Theme.Dark, fontScale = 1.8f)

    private fun render(suffix: String, theme: Theme, fontScale: Float) {
        val directory = Files.createTempDirectory("karteria-look").toFile()
        val store = openTestStore(File(directory, "look.db"), Clock.System)
        try {
            runBlocking {
                store.save(Settings(theme = theme))
                store.addStarterExercises()
            }
            runDesktopComposeUiTest(width = 720, height = 1560) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(2f, fontScale)) { App(store, icon) }
                }
                waitUntil(timeoutMillis = 10_000) { onAllNodes(isSelectable()).fetchSemanticsNodes().isNotEmpty() }
                visitEverything(store) { name -> picture("$name-$suffix") }
            }
        } finally {
            store.close()
            directory.deleteRecursively()
        }
    }

    private fun DesktopComposeUiTest.visitEverything(store: KarteriaStore, picture: (String) -> Unit) {
        fun tab(name: String) = onNode(isSelectable() and (hasText(name) or hasContentDescription(name))).performClick()

        for (page in Page.entries) {
            tab(page.title)
            picture("page-${page.route}")
        }
        tab("Library")
        tab("Exercises")
        picture("exercises")
        onNodeWithContentDescription("Muscle").performClick()
        picture("exercises-muscles")
        onNodeWithText("Chest").performClick()
        onNodeWithText("Bench press").performClick()
        picture("exercise")
        onNodeWithContentDescription("Edit").performClick()
        picture("exercise-edit")
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("Archive exercise").performClick()
        onNodeWithText("New exercise").performClick()
        onNodeWithText("Save").performClick()
        picture("exercise-new")
        onNodeWithContentDescription("Back").performClick()
    }

    private fun DesktopComposeUiTest.picture(name: String) {
        waitForIdle()
        val roots = onAllNodes(isRoot())
        val image = Image.makeFromBitmap(roots[0].captureToImage().asSkiaBitmap())
        val file = File("build/look/$name.png")
        file.parentFile.mkdirs()
        file.writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
    }
}

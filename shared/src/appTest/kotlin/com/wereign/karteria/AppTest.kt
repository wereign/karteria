package com.wereign.karteria

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.Settings
import com.wereign.karteria.data.Theme
import com.wereign.karteria.data.openTestStore
import com.wereign.karteria.data.starterExercises
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PhoneLayout
import com.wereign.karteria.ui.DarkColors
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.LightColors
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalTestApi::class)
class AppTest {
    private val directory = Files.createTempDirectory("karteria-app-test").toFile()
    private val store: KarteriaStore = openTestStore(File(directory, "test.db"), Clock.System)

    @AfterTest
    fun cleanUp() {
        store.close()
        directory.deleteRecursively()
    }

    private fun ComposeUiTest.tab(page: Page) =
        onNode(isSelectable() and (hasText(page.title) or hasContentDescription(page.title)))

    private fun ComposeUiTest.waitForApp() =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(isHeading()).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.backgroundColor(): Color = onRoot().captureToImage().toPixelMap()[2, 2]

    @Test
    fun opensOnWorkoutAndEveryPageOpensFromTheBar() = runComposeUiTest {
        setContent { App(store) }
        waitForApp()
        tab(Page.Workout).assertIsSelected()
        for (page in Page.entries.reversed()) {
            tab(page).performClick()
            tab(page).assertIsSelected()
            onNode(isHeading() and hasText(page.title)).assertIsDisplayed()
        }
    }

    @Test
    fun startingTheAppAddsTheStarterExercises() = runComposeUiTest {
        setContent { App(store) }
        waitUntil(timeoutMillis = 10_000) { runBlocking { store.exercises.first().size == starterExercises.size } }
    }

    @Test
    fun backGoesToWorkoutAndThenLeavesTheApp() = runComposeUiTest {
        lateinit var navController: NavHostController
        setContent {
            navController = rememberNavController()
            KarteriaTheme { PhoneLayout(navController) { Text(it.route) } }
        }
        for (page in listOf(Page.History, Page.Library, Page.Account)) tab(page).performClick()
        runOnIdle { assertTrue(navController.popBackStack()) }
        tab(Page.Workout).assertIsSelected()
        runOnIdle { assertNull(navController.previousBackStackEntry, "Nothing left to go back to") }
    }

    @Test
    fun canStartOnAnotherPageWithWorkoutBehindIt() = runComposeUiTest {
        lateinit var navController: NavHostController
        setContent {
            navController = rememberNavController()
            KarteriaTheme { PhoneLayout(navController, startPage = Page.Account) { Text(it.route) } }
        }
        tab(Page.Account).assertIsSelected()
        runOnIdle { assertTrue(navController.popBackStack()) }
        tab(Page.Workout).assertIsSelected()
    }

    @Test
    fun everyTabKeepsItsState() = runComposeUiTest {
        setContent {
            KarteriaTheme {
                PhoneLayout { page ->
                    var count by rememberSaveable { mutableStateOf(0) }
                    Text("${page.route} $count", Modifier.clickable { count++ })
                }
            }
        }
        for (page in Page.entries) {
            tab(page).performClick()
            repeat(page.ordinal + 1) { onNodeWithText("${page.route} $it").performClick() }
        }
        for (page in Page.entries) {
            tab(page).performClick()
            onNodeWithText("${page.route} ${page.ordinal + 1}").assertIsDisplayed()
        }
    }

    @Test
    fun themeFollowsTheStoredSettingAndStartsDark() = runComposeUiTest {
        val reported = mutableListOf<Boolean>()
        setContent { App(store, onDarkChange = { reported += it }) }
        waitForApp()
        assertEquals(DarkColors.background, backgroundColor())

        runBlocking { store.save(Settings(theme = Theme.Light)) }
        waitUntil(timeoutMillis = 10_000) { reported.lastOrNull() == false }
        waitForIdle()
        assertEquals(LightColors.background, backgroundColor())
        assertEquals(listOf(true, false), reported)
    }
}

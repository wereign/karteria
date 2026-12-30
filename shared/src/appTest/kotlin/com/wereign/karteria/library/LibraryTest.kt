package com.wereign.karteria.library

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.wereign.karteria.App
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.openTestStore
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Uses the whole app with a real database, the way a person would. */
@OptIn(ExperimentalTestApi::class)
abstract class LibraryTest {
    private val directory = Files.createTempDirectory("karteria-library-test").toFile()
    internal val store: KarteriaStore = openTestStore(File(directory, "test.db"), Clock.System)

    @AfterTest
    fun cleanUp() {
        store.close()
        directory.deleteRecursively()
    }

    /** What is saved, once every change made so far is. */
    internal fun saved(): LibraryData = runBlocking { store.afterChanges { library().first() } }

    /** Every haptic feedback the app asked for. */
    internal val felt = mutableListOf<HapticFeedbackType>()
    private val haptics = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            felt += hapticFeedbackType
        }
    }

    internal fun library(tab: LibraryTab, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        runBlocking { store.addStarterExercises() }
        setContent { CompositionLocalProvider(LocalHapticFeedback provides haptics) { App(store) } }
        openLibrary(tab)
        block()
    }

    internal fun ComposeUiTest.openLibrary(tab: LibraryTab) {
        waitFor("Library")
        page("Library").performClick()
        page(tab.name).performClick()
        waitForIdle()
    }

    internal fun ComposeUiTest.page(name: String) =
        onNode(isSelectable() and (hasText(name) or hasContentDescription(name)))

    internal fun ComposeUiTest.waitFor(text: String) = waitUntil("\"$text\" is shown", timeoutMillis = 10_000) {
        onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
    }

    internal fun ComposeUiTest.waitForHeading(text: String) = waitUntil("The heading \"$text\" is shown", timeoutMillis = 10_000) {
        onAllNodes(isHeading() and hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    internal fun ComposeUiTest.waitUntilGone(text: String) = waitUntil("\"$text\" is gone", timeoutMillis = 10_000) {
        onAllNodes(hasText(text) or hasContentDescription(text)).fetchSemanticsNodes().isEmpty()
    }

    internal fun ComposeUiTest.input(label: String): SemanticsNodeInteraction =
        onNode(hasSetTextAction() and hasContentDescription(label))

    /** Picks from one of the lists that open below a field. */
    internal fun ComposeUiTest.choose(field: String, option: String) {
        onNodeWithContentDescription(field).performClick()
        onNode(hasText(option) and hasAnyAncestor(isPopup())).performScrollTo().performClick()
        waitForIdle()
    }

    /** Finds a row in a list that only draws what is visible. */
    internal fun ComposeUiTest.row(text: String): SemanticsNodeInteraction {
        onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return onNodeWithText(text)
    }
}

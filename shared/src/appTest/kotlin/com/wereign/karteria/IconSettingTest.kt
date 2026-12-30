package com.wereign.karteria

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.wereign.karteria.data.Theme
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PageContent
import com.wereign.karteria.ui.KarteriaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class IconSettingTest {
    private class FakeIcon(override var staysRed: Boolean = true) : LauncherIcon {
        var changes = 0

        override fun change(staysRed: Boolean) {
            this.staysRed = staysRed
            changes++
        }
    }

    private val ComposeUiTest.switch get() = onNode(isToggleable())

    private fun ComposeUiTest.showAccount(icon: LauncherIcon?, theme: Theme = Theme.Dark) =
        setContent { KarteriaTheme(theme) { PageContent(Page.Account, icon) } }

    @Test
    fun theSwitchShowsAndChangesTheIconInBothDirections() = runComposeUiTest {
        val icon = FakeIcon()
        showAccount(icon)
        switch.assertIsOn()

        switch.performClick()
        assertEquals(0, icon.changes, "Asks first")
        onNodeWithText("Change").performClick()
        switch.assertIsOff()
        assertEquals(false, icon.staysRed)

        switch.performClick()
        onNodeWithText("Change").performClick()
        switch.assertIsOn()
        assertEquals(true, icon.staysRed)
        assertEquals(2, icon.changes)
    }

    @Test
    fun cancelChangesNothing() = runComposeUiTest {
        val icon = FakeIcon()
        showAccount(icon)
        switch.performClick()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Change the icon?").assertDoesNotExist()
        switch.assertIsOn()
        assertEquals(0, icon.changes)
    }

    @Test
    fun theSwitchStartsOffWhenTheThemedIconIsInUse() = runComposeUiTest {
        showAccount(FakeIcon(staysRed = false))
        switch.assertIsOff()
    }

    @Test
    fun theSettingIsHiddenWhereIconsAreNotRecoloured() = runComposeUiTest {
        showAccount(icon = null)
        onAllNodes(isToggleable()).assertCountEquals(0)
        onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun theRowFillsThePageInTheDarkTheme() = checkLayout(Theme.Dark)

    @Test
    fun theRowFillsThePageInTheLightTheme() = checkLayout(Theme.Light)

    private fun checkLayout(theme: Theme) = runComposeUiTest {
        showAccount(FakeIcon(), theme)
        onNodeWithText("Settings").assertIsDisplayed()
        switch.assertHeightIsAtLeast(60.dp)
        // The title and description are part of the switch, so all of it is read out and can be tapped.
        switch.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        val row = switch.fetchSemanticsNode()
        val texts = row.config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf("Keep the icon red", "Your phone's theme won't recolour it"), texts)
        val page = onRoot().fetchSemanticsNode().boundsInRoot
        val margin = with(density) { 16.dp.toPx() }
        assertEquals(margin, row.boundsInRoot.left, 1f)
        assertEquals(page.right - margin, row.boundsInRoot.right, 1f)
    }
}

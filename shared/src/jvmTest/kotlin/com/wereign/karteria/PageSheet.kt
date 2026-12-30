package com.wereign.karteria

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.wereign.karteria.data.Theme
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PageContent
import com.wereign.karteria.pages.PhoneLayout
import com.wereign.karteria.ui.KarteriaTheme
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** Renders every page at phone size to build/look, for checking by eye. */
@OptIn(ExperimentalTestApi::class)
class PageSheet {
    private val icon = object : LauncherIcon {
        override val staysRed = true
        override fun change(staysRed: Boolean) = Unit
    }

    @Test
    fun renderEveryPageInBothThemes() {
        for (theme in listOf(Theme.Dark, Theme.Light)) {
            runDesktopComposeUiTest(width = 720, height = 1560) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(2f)) {
                        KarteriaTheme(theme) { PhoneLayout { PageContent(it, icon) } }
                    }
                }
                for (page in Page.entries) {
                    onNode(isSelectable() and (hasText(page.title) or hasContentDescription(page.title))).performClick()
                    waitForIdle()
                    val image = Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap())
                    val file = File("build/look/page-${page.route}-${theme.name.lowercase()}.png")
                    file.parentFile.mkdirs()
                    file.writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
                }
            }
        }
    }
}

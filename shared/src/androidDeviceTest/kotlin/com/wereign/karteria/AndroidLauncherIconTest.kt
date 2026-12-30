package com.wereign.karteria

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Runs against stand-in entries in the test app, so it never touches the real icon. */
class AndroidLauncherIconTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val red = ComponentName(context, "com.wereign.karteria.test.Red")
    private val themed = ComponentName(context, "com.wereign.karteria.test.Themed")
    private val icon = checkNotNull(launcherIcon(context, red, themed)) { "Needs Android 13 or later" }

    @AfterTest
    fun reset() = icon.change(staysRed = true)

    private fun enabledEntries(): List<ComponentName> {
        val all = PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
        return listOf(red, themed).filter { entry ->
            when (context.packageManager.getComponentEnabledSetting(entry)) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                    context.packageManager.getActivityInfo(entry, all).enabled
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
        }
    }

    @Test
    fun exactlyOneEntryIsOnAndItMatchesTheSetting() {
        assertEquals(listOf(red), enabledEntries())
        assertEquals(true, icon.staysRed)
        // Repeating a choice must not change anything either.
        for (staysRed in listOf(false, false, true, true, false)) {
            icon.change(staysRed)
            assertEquals(listOf(if (staysRed) red else themed), enabledEntries())
            assertEquals(staysRed, icon.staysRed)
        }
    }
}

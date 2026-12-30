package com.wereign.karteria

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.ComponentEnabledSetting
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Switches between two launcher entries in the manifest, of which [red] is on by default and [themed]
 * is off. [beforeChange] runs before each switch. Null before Android 13, which doesn't recolour app icons.
 */
fun launcherIcon(
    context: Context,
    red: ComponentName,
    themed: ComponentName,
    beforeChange: () -> Unit = {},
): LauncherIcon? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AndroidLauncherIcon(context.packageManager, red, themed, beforeChange)
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AndroidLauncherIcon(
    private val packages: PackageManager,
    private val red: ComponentName,
    private val themed: ComponentName,
    private val beforeChange: () -> Unit,
) : LauncherIcon {
    override val staysRed: Boolean
        get() = packages.getComponentEnabledSetting(themed) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED

    /** Android applies both changes together, so there is always exactly one entry. */
    override fun change(staysRed: Boolean) {
        beforeChange()
        packages.setComponentEnabledSettings(
            if (staysRed) {
                listOf(
                    setting(red, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT),
                    setting(themed, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT),
                )
            } else {
                listOf(
                    setting(themed, PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
                    setting(red, PackageManager.COMPONENT_ENABLED_STATE_DISABLED),
                )
            },
        )
    }

    private fun setting(entry: ComponentName, state: Int) =
        ComponentEnabledSetting(entry, state, PackageManager.DONT_KILL_APP)
}

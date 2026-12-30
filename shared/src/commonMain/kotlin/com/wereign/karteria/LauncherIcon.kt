package com.wereign.karteria

/** The app's icon on phones whose theme can recolour icons. It belongs to the device, so it isn't synced. */
interface LauncherIcon {
    /** Whether the icon stays red. Read from the system each time, so it can't disagree with the icon. */
    val staysRed: Boolean

    fun change(staysRed: Boolean)
}

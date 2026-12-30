package com.wereign.karteria

import android.app.Application
import android.content.ComponentName
import com.wereign.karteria.data.openKarteriaStore

class KarteriaApplication : Application() {
    /** Opened once and kept, because activities come and go. */
    val store by lazy { openKarteriaStore(this) }

    /** The names are the two launcher entries in the manifest. */
    val icon by lazy {
        launcherIcon(
            this,
            red = ComponentName(this, "com.wereign.karteria.MainActivity"),
            themed = ComponentName(this, "com.wereign.karteria.ThemedIcon"),
            beforeChange = { KarteriaActivity.stayOpenOnAccount(this) },
        )
    }
}

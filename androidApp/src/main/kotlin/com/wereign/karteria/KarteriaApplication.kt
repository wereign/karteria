package com.wereign.karteria

import android.app.Application
import com.wereign.karteria.data.openKarteriaStore

class KarteriaApplication : Application() {
    /** Opened once and kept, because activities come and go. */
    val store by lazy { openKarteriaStore(this) }
}

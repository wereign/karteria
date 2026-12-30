package com.wereign.karteria

import kotlin.test.Test
import kotlin.test.assertEquals

class AppNameTest {
    // The escape catches source files being saved or compiled in the wrong encoding.
    @Test
    fun appNameKeepsItsAccent() {
        assertEquals("karter\u00EDa", APP_NAME)
    }
}

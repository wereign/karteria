package com.wereign.karteria.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

internal fun openTestStore(file: File, clock: Clock) = openKarteriaStore(file, clock)

class DesktopStoreTest {
    @Test
    fun desktopDataLivesInTheUsersLocalAppData() {
        val expected = File("C:/Users/me/AppData/Local/karteria/karteria.db")
        assertEquals(expected, desktopDatabaseFile("C:/Users/me/AppData/Local", "D:/other"))
        assertEquals(expected, desktopDatabaseFile(null, "C:/Users/me"))
    }
}

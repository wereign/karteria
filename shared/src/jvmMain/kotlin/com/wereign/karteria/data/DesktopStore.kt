package com.wereign.karteria.data

import androidx.room3.Room
import java.io.File
import kotlin.time.Clock

/** Opens the desktop app's data, kept for each Windows user in %LOCALAPPDATA%\karteria. */
fun openKarteriaStore(): KarteriaStore = openKarteriaStore(desktopDatabaseFile())

internal fun openKarteriaStore(file: File, clock: Clock = Clock.System): KarteriaStore {
    file.absoluteFile.parentFile.mkdirs()
    return Room.databaseBuilder<KarteriaDatabase>(name = file.absolutePath).openStore(clock)
}

internal fun desktopDatabaseFile(
    localAppData: String? = System.getenv("LOCALAPPDATA"),
    userHome: String = System.getProperty("user.home"),
): File {
    val appData = localAppData?.takeIf { it.isNotBlank() }?.let(::File) ?: File(userHome, "AppData/Local")
    return File(appData, "karteria/$DATABASE_FILE_NAME")
}

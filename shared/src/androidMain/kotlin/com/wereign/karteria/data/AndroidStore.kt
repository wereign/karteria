package com.wereign.karteria.data

import android.content.Context
import androidx.room3.Room

/** Opens the Android app's data, kept in the app's private storage. */
fun openKarteriaStore(context: Context): KarteriaStore {
    val appContext = context.applicationContext
    return Room.databaseBuilder<KarteriaDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(DATABASE_FILE_NAME).absolutePath,
    ).openStore()
}

package com.bhopala.hishob

import android.app.Application
import com.bhopala.hishob.data.AppDatabase
import com.bhopala.hishob.data.CloudSyncManager
import com.bhopala.hishob.data.SettingsStore

class BhopalaApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val cloudSyncManager: CloudSyncManager by lazy {
        CloudSyncManager(this, database, settingsStore)
    }
}

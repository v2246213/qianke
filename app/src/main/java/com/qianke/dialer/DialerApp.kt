package com.qianke.dialer

import android.app.Application
import com.qianke.dialer.data.AppDatabase
import com.qianke.dialer.data.DialRepository
import com.qianke.dialer.data.SettingsRepository

class DialerApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val dialRepository by lazy { DialRepository(database.phoneNumberDao()) }
    val settingsRepository by lazy { SettingsRepository(this) }
}

package com.gerardo.wurf

import android.app.Application
import com.gerardo.wurf.data.SettingsRepo

class WurfApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsRepo.init(this)
    }
}

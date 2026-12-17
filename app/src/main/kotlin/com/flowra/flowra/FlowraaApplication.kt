package com.flowra.flowra

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FlowraaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StudyLockManager.initialize(this)
    }
}

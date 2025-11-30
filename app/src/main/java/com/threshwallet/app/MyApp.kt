package com.threshwallet.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Main Application class with Hilt setup
 * This is the entry point for Dependency Injection
 */
@HiltAndroidApp
class MyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize any app-level dependencies here
    }
}

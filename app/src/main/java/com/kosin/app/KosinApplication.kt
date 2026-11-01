package com.kosin.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration

@HiltAndroidApp
class KosinApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Konfigurasi User-Agent OSMDroid sesuai kebijakan penggunaan ubin OpenStreetMap
        Configuration.getInstance().userAgentValue = packageName
    }
}

package com.example.dynamicisland

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.example.dynamicisland.core.Store
import com.example.dynamicisland.core.TimerEngine
import com.example.dynamicisland.data.Cfg

class IslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Cfg.init(this)
        Store.init(this)
        TimerEngine.init(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Dynamic Island", NotificationManager.IMPORTANCE_MIN).apply {
                description = "Background service for the island overlay"
                setShowBadge(false)
            }
        )
    }

    companion object {
        const val CHANNEL = "keepalive"
    }
}

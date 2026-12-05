package com.mintdroid.launcher

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class MintDroidApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return

            val connectChannel = NotificationChannel(
                CHANNEL_MINT_CONNECT,
                "Mint Connect Wi-Fi Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while Mint Connect LAN Wi-Fi pairing server is running"
            }

            val screenChannel = NotificationChannel(
                CHANNEL_SCREEN_SHARE,
                "Mint Connect Screen Mirroring",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Active while screen sharing over local Wi-Fi is enabled by user"
            }

            nm.createNotificationChannel(connectChannel)
            nm.createNotificationChannel(screenChannel)
        }
    }

    companion object {
        const val CHANNEL_MINT_CONNECT = "mint_connect_channel"
        const val CHANNEL_SCREEN_SHARE = "mint_screen_channel"
    }
}

package com.freedom.vpn

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.freedom.vpn.data.db.AppDatabase
import com.freedom.vpn.data.prefs.AppPreferences

class FreedomVpnApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AppDatabase.getInstance(this)
        preferences = AppPreferences(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val vpnChannel = NotificationChannel(
                CHANNEL_VPN_SERVICE,
                "VPN Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifications for VPN connection status"
                setShowBadge(false)
            }

            val trafficChannel = NotificationChannel(
                CHANNEL_TRAFFIC_LIMIT,
                "Traffic Limit",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications when traffic limit is reached"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(vpnChannel)
            manager.createNotificationChannel(trafficChannel)
        }
    }

    companion object {
        const val CHANNEL_VPN_SERVICE = "vpn_service_channel"
        const val CHANNEL_TRAFFIC_LIMIT = "traffic_limit_channel"

        lateinit var instance: FreedomVpnApp
            private set
    }
}

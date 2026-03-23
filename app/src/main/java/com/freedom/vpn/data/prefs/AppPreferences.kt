package com.freedom.vpn.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.freedom.vpn.data.model.VpnProtocol

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var subscriptionUrl: String
        get() = prefs.getString(KEY_SUBSCRIPTION_URL, DEFAULT_SUBSCRIPTION_URL) ?: DEFAULT_SUBSCRIPTION_URL
        set(value) = prefs.edit().putString(KEY_SUBSCRIPTION_URL, value).apply()

    var selectedServerId: String
        get() = prefs.getString(KEY_SELECTED_SERVER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SELECTED_SERVER, value).apply()

    var selectedProtocol: VpnProtocol
        get() {
            val name = prefs.getString(KEY_SELECTED_PROTOCOL, VpnProtocol.SHADOWSOCKS.name)
                ?: VpnProtocol.SHADOWSOCKS.name
            return try {
                VpnProtocol.valueOf(name)
            } catch (_: IllegalArgumentException) {
                VpnProtocol.SHADOWSOCKS
            }
        }
        set(value) = prefs.edit().putString(KEY_SELECTED_PROTOCOL, value.name).apply()

    var dailyTrafficLimitMb: Long
        get() = prefs.getLong(KEY_DAILY_TRAFFIC_LIMIT, 0L)
        set(value) = prefs.edit().putLong(KEY_DAILY_TRAFFIC_LIMIT, value).apply()

    var excludedApps: Set<String>
        get() = prefs.getStringSet(KEY_EXCLUDED_APPS, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_EXCLUDED_APPS, value).apply()

    var totalTrafficUsedBytes: Long
        get() = prefs.getLong(KEY_TOTAL_TRAFFIC_USED, 0L)
        set(value) = prefs.edit().putLong(KEY_TOTAL_TRAFFIC_USED, value).apply()

    var lastSessionTrafficBytes: Long
        get() = prefs.getLong(KEY_LAST_SESSION_TRAFFIC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SESSION_TRAFFIC, value).apply()

    var isAutoDisconnectEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_DISCONNECT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_DISCONNECT, value).apply()

    var totalSubscriptionTrafficBytes: Long
        get() = prefs.getLong(KEY_TOTAL_SUB_TRAFFIC, -1L)
        set(value) = prefs.edit().putLong(KEY_TOTAL_SUB_TRAFFIC, value).apply()

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "freedom_vpn_prefs"
        private const val KEY_SUBSCRIPTION_URL = "subscription_url"
        private const val KEY_SELECTED_SERVER = "selected_server"
        private const val KEY_SELECTED_PROTOCOL = "selected_protocol"
        private const val KEY_DAILY_TRAFFIC_LIMIT = "daily_traffic_limit_mb"
        private const val KEY_EXCLUDED_APPS = "excluded_apps"
        private const val KEY_TOTAL_TRAFFIC_USED = "total_traffic_used"
        private const val KEY_LAST_SESSION_TRAFFIC = "last_session_traffic"
        private const val KEY_AUTO_DISCONNECT = "auto_disconnect"
        private const val KEY_TOTAL_SUB_TRAFFIC = "total_subscription_traffic"

        // Set your subscription URL here or enter it in the app Settings screen
        const val DEFAULT_SUBSCRIPTION_URL = ""
    }
}

package com.freedom.vpn.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.freedom.vpn.FreedomVpnApp
import com.freedom.vpn.data.model.ServerConfig
import com.freedom.vpn.data.model.VpnProtocol
import com.freedom.vpn.data.repository.SubscriptionRepository
import com.freedom.vpn.util.AppInfo
import com.freedom.vpn.util.getInstalledApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FreedomVpnApp
    private val subscriptionRepository = SubscriptionRepository()

    private val _servers = MutableLiveData<List<ServerConfig>>(emptyList())
    val servers: LiveData<List<ServerConfig>> = _servers

    private val _installedApps = MutableLiveData<List<AppInfo>>(emptyList())
    val installedApps: LiveData<List<AppInfo>> = _installedApps

    private val _excludedApps = MutableLiveData<Set<String>>(emptySet())
    val excludedApps: LiveData<Set<String>> = _excludedApps

    private val _dailyLimit = MutableLiveData(0L)
    val dailyLimit: LiveData<Long> = _dailyLimit

    private val _selectedProtocol = MutableLiveData(VpnProtocol.SHADOWSOCKS)
    val selectedProtocol: LiveData<VpnProtocol> = _selectedProtocol

    private val _subscriptionUrl = MutableLiveData("")
    val subscriptionUrl: LiveData<String> = _subscriptionUrl

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    init {
        loadSettings()
    }

    private fun loadSettings() {
        _excludedApps.value = app.preferences.excludedApps
        _dailyLimit.value = app.preferences.dailyTrafficLimitMb
        _selectedProtocol.value = app.preferences.selectedProtocol
        _subscriptionUrl.value = app.preferences.subscriptionUrl
    }

    fun loadServers() {
        viewModelScope.launch {
            _isLoading.value = true
            val url = app.preferences.subscriptionUrl
            val result = subscriptionRepository.fetchSubscription(url)
            result.onSuccess { data ->
                _servers.value = data.servers
            }
            result.onFailure { e ->
                _message.value = "Failed to load servers: ${e.message}"
            }
            _isLoading.value = false
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                app.getInstalledApps()
            }
            _installedApps.value = apps
        }
    }

    fun selectServer(server: ServerConfig) {
        app.preferences.selectedServerId = server.id
        _message.value = "Server selected: ${server.name}"
    }

    fun setDailyLimit(limitMb: Long) {
        app.preferences.dailyTrafficLimitMb = limitMb
        _dailyLimit.value = limitMb
    }

    fun setProtocol(protocol: VpnProtocol) {
        app.preferences.selectedProtocol = protocol
        _selectedProtocol.value = protocol
    }

    fun toggleAppExclusion(packageName: String) {
        val current = app.preferences.excludedApps.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        app.preferences.excludedApps = current
        _excludedApps.value = current
    }

    fun setSubscriptionUrl(url: String) {
        app.preferences.subscriptionUrl = url
        _subscriptionUrl.value = url
    }

    fun setAutoDisconnect(enabled: Boolean) {
        app.preferences.isAutoDisconnectEnabled = enabled
    }

    fun isAutoDisconnectEnabled(): Boolean = app.preferences.isAutoDisconnectEnabled

    fun clearMessage() {
        _message.value = null
    }
}

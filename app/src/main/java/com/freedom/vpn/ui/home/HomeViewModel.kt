package com.freedom.vpn.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.freedom.vpn.FreedomVpnApp
import com.freedom.vpn.data.model.ConnectionInfo
import com.freedom.vpn.data.model.ConnectionState
import com.freedom.vpn.data.model.ServerConfig
import com.freedom.vpn.data.model.SubscriptionData
import com.freedom.vpn.data.repository.SubscriptionRepository
import com.freedom.vpn.data.repository.TrafficRepository
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FreedomVpnApp
    private val subscriptionRepository = SubscriptionRepository()
    val trafficRepository = TrafficRepository(
        app.database.trafficStatsDao(),
        app.database.sessionDao()
    )

    private val _connectionInfo = MutableLiveData(ConnectionInfo())
    val connectionInfo: LiveData<ConnectionInfo> = _connectionInfo

    private val _subscriptionData = MutableLiveData<SubscriptionData?>()
    val subscriptionData: LiveData<SubscriptionData?> = _subscriptionData

    private val _servers = MutableLiveData<List<ServerConfig>>(emptyList())
    val servers: LiveData<List<ServerConfig>> = _servers

    private val _selectedServer = MutableLiveData<ServerConfig?>()
    val selectedServer: LiveData<ServerConfig?> = _selectedServer

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _todayTraffic = MutableLiveData(0L)
    val todayTraffic: LiveData<Long> = _todayTraffic

    val todayTrafficRecord = trafficRepository.getTodayTrafficLive()

    init {
        loadSubscription()
        loadTodayTraffic()
    }

    fun loadSubscription() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            val url = app.preferences.subscriptionUrl
            val result = subscriptionRepository.fetchSubscription(url)

            result.onSuccess { data ->
                _subscriptionData.value = data
                _servers.value = data.servers

                if (data.totalTrafficBytes > 0) {
                    app.preferences.totalSubscriptionTrafficBytes = data.totalTrafficBytes
                }

                val selectedId = app.preferences.selectedServerId
                val server = data.servers.find { it.id == selectedId }
                    ?: data.servers.firstOrNull()
                _selectedServer.value = server
                server?.let { app.preferences.selectedServerId = it.id }
            }

            result.onFailure { e ->
                _error.value = e.message ?: "Failed to load subscription"
            }

            _isLoading.value = false
        }
    }

    fun selectServer(server: ServerConfig) {
        _selectedServer.value = server
        app.preferences.selectedServerId = server.id
    }

    fun updateConnectionInfo(info: ConnectionInfo) {
        _connectionInfo.postValue(info)
    }

    private fun loadTodayTraffic() {
        viewModelScope.launch {
            _todayTraffic.value = trafficRepository.getTodayTraffic()
        }
    }

    fun refreshTodayTraffic() {
        loadTodayTraffic()
    }

    fun getTrafficLimit(): Long = app.preferences.dailyTrafficLimitMb

    fun getTotalSubscriptionTraffic(): Long = app.preferences.totalSubscriptionTrafficBytes

    fun clearError() {
        _error.value = null
    }
}

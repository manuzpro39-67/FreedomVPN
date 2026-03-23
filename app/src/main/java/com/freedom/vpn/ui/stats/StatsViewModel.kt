package com.freedom.vpn.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.freedom.vpn.FreedomVpnApp
import com.freedom.vpn.data.db.entities.TrafficRecord
import com.freedom.vpn.data.db.entities.VpnSession
import com.freedom.vpn.data.repository.TrafficRepository
import kotlinx.coroutines.launch

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FreedomVpnApp
    private val repository = TrafficRepository(
        app.database.trafficStatsDao(),
        app.database.sessionDao()
    )

    val recentTrafficRecords: LiveData<List<TrafficRecord>> = repository.getRecentRecords()
    val weekTrafficRecords: LiveData<List<TrafficRecord>> = repository.getRecordsForWeek()
    val allSessions: LiveData<List<VpnSession>> = repository.getAllSessions()
    val weekSessions: LiveData<List<VpnSession>> = repository.getSessionsSinceWeek()

    private val _todayTraffic = MutableLiveData(0L)
    val todayTraffic: LiveData<Long> = _todayTraffic

    private val _weekTraffic = MutableLiveData(0L)
    val weekTraffic: LiveData<Long> = _weekTraffic

    private val _allTimeTraffic = MutableLiveData(0L)
    val allTimeTraffic: LiveData<Long> = _allTimeTraffic

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            _todayTraffic.value = repository.getTodayTraffic()
            _weekTraffic.value = repository.getWeekTraffic()
            _allTimeTraffic.value = repository.getAllTimeTraffic()
        }
    }
}

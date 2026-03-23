package com.freedom.vpn.service

import android.net.TrafficStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TrafficMonitor {

    private var monitorJob: Job? = null

    private var lastRxBytes: Long = 0L
    private var lastTxBytes: Long = 0L
    private var sessionStartRxBytes: Long = 0L
    private var sessionStartTxBytes: Long = 0L

    var downloadSpeed: Long = 0L
        private set
    var uploadSpeed: Long = 0L
        private set
    var sessionDownloadBytes: Long = 0L
        private set
    var sessionUploadBytes: Long = 0L
        private set
    val sessionTotalBytes: Long
        get() = sessionDownloadBytes + sessionUploadBytes

    private var onUpdate: ((downloadSpeed: Long, uploadSpeed: Long, totalDown: Long, totalUp: Long) -> Unit)? = null

    fun setUpdateListener(listener: (downloadSpeed: Long, uploadSpeed: Long, totalDown: Long, totalUp: Long) -> Unit) {
        onUpdate = listener
    }

    fun start(scope: CoroutineScope) {
        sessionStartRxBytes = TrafficStats.getTotalRxBytes()
        sessionStartTxBytes = TrafficStats.getTotalTxBytes()
        lastRxBytes = sessionStartRxBytes
        lastTxBytes = sessionStartTxBytes
        sessionDownloadBytes = 0L
        sessionUploadBytes = 0L

        monitorJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(1000)
                updateStats()
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private fun updateStats() {
        val currentRx = TrafficStats.getTotalRxBytes()
        val currentTx = TrafficStats.getTotalTxBytes()

        downloadSpeed = (currentRx - lastRxBytes).coerceAtLeast(0)
        uploadSpeed = (currentTx - lastTxBytes).coerceAtLeast(0)

        sessionDownloadBytes = (currentRx - sessionStartRxBytes).coerceAtLeast(0)
        sessionUploadBytes = (currentTx - sessionStartTxBytes).coerceAtLeast(0)

        lastRxBytes = currentRx
        lastTxBytes = currentTx

        onUpdate?.invoke(downloadSpeed, uploadSpeed, sessionDownloadBytes, sessionUploadBytes)
    }

    fun reset() {
        downloadSpeed = 0L
        uploadSpeed = 0L
        sessionDownloadBytes = 0L
        sessionUploadBytes = 0L
    }
}

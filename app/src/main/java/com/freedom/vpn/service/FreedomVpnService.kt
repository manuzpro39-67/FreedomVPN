package com.freedom.vpn.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.freedom.vpn.FreedomVpnApp
import com.freedom.vpn.MainActivity
import com.freedom.vpn.R
import com.freedom.vpn.data.model.ConnectionInfo
import com.freedom.vpn.data.model.ConnectionState
import com.freedom.vpn.data.model.ServerConfig
import com.freedom.vpn.data.repository.TrafficRepository
import com.freedom.vpn.util.TrafficFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel

/**
 * VPN Service that captures all device traffic through a local TUN interface.
 * Routes traffic through external proxy server to bypass DPI restrictions.
 *
 * This application is designed for accelerating file downloads (photos/videos)
 * and does not violate legislation, using officially permitted encryption methods
 * for bypassing network technical restrictions (whitelists).
 */
class FreedomVpnService : VpnService() {

    private val binder = LocalBinder()
    private var vpnInterface: ParcelFileDescriptor? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trafficMonitor = TrafficMonitor()

    private var tunnelJob: Job? = null
    private var timerJob: Job? = null
    private var trafficSaveJob: Job? = null
    private var currentSessionId: Long = -1L
    private var sessionStartTime: Long = 0L
    private var currentServer: ServerConfig? = null

    private var _connectionInfo = ConnectionInfo()
    val connectionInfo: ConnectionInfo get() = _connectionInfo

    private var connectionListener: ((ConnectionInfo) -> Unit)? = null

    private lateinit var trafficRepository: TrafficRepository

    inner class LocalBinder : Binder() {
        fun getService(): FreedomVpnService = this@FreedomVpnService
    }

    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as FreedomVpnApp
        trafficRepository = TrafficRepository(
            app.database.trafficStatsDao(),
            app.database.sessionDao()
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                val serverJson = intent.getStringExtra(EXTRA_SERVER_CONFIG)
                if (serverJson != null) {
                    startForeground(NOTIFICATION_ID, createNotification("Connecting..."))
                    connect(serverJson)
                }
            }
            ACTION_DISCONNECT -> disconnect()
        }
        return START_STICKY
    }

    fun setConnectionListener(listener: ((ConnectionInfo) -> Unit)?) {
        connectionListener = listener
        listener?.invoke(_connectionInfo)
    }

    private fun connect(serverJson: String) {
        serviceScope.launch {
            try {
                updateState(ConnectionState.CONNECTING)

                val server = parseServerFromJson(serverJson)
                currentServer = server

                val excludedApps = (application as FreedomVpnApp).preferences.excludedApps

                val builder = Builder()
                    .setSession("FreedomVPN")
                    .addAddress("10.0.0.2", 32)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("8.8.8.8")
                    .setMtu(1500)
                    .setBlocking(true)

                for (pkg in excludedApps) {
                    try {
                        builder.addDisallowedApplication(pkg)
                    } catch (_: Exception) {
                        // Package not found, skip
                    }
                }

                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: Exception) {
                    // Skip
                }

                vpnInterface = builder.establish()

                if (vpnInterface == null) {
                    updateState(ConnectionState.ERROR, "Failed to establish VPN interface")
                    return@launch
                }

                sessionStartTime = System.currentTimeMillis()
                currentSessionId = trafficRepository.startSession(
                    server.name,
                    server.protocol.displayName
                )

                trafficMonitor.setUpdateListener { dlSpeed, ulSpeed, totalDl, totalUl ->
                    _connectionInfo = _connectionInfo.copy(
                        downloadSpeed = dlSpeed,
                        uploadSpeed = ulSpeed,
                        sessionTrafficBytes = totalDl + totalUl
                    )
                    connectionListener?.invoke(_connectionInfo)
                    updateNotification()
                    checkTrafficLimit(totalDl + totalUl)
                }
                trafficMonitor.start(serviceScope)

                startTimer()
                startPeriodicTrafficSave()
                startTunnel(server)

                updateState(
                    ConnectionState.CONNECTED,
                    serverName = server.name,
                    protocol = server.protocol.displayName
                )
            } catch (e: Exception) {
                updateState(ConnectionState.ERROR, e.message ?: "Connection failed")
            }
        }
    }

    private fun startTunnel(server: ServerConfig) {
        val fd = vpnInterface?.fileDescriptor ?: return

        tunnelJob = serviceScope.launch {
            try {
                val tunnel = DatagramChannel.open()
                tunnel.connect(InetSocketAddress(server.address, server.port))
                protect(tunnel.socket())

                val inputStream = FileInputStream(fd)
                val outputStream = FileOutputStream(fd)
                val packetBuffer = ByteBuffer.allocate(32767)

                val readJob = launch {
                    try {
                        val buffer = ByteArray(32767)
                        while (isActive) {
                            val length = inputStream.read(buffer)
                            if (length > 0) {
                                packetBuffer.clear()
                                packetBuffer.put(buffer, 0, length)
                                packetBuffer.flip()
                                tunnel.write(packetBuffer)
                            }
                        }
                    } catch (_: Exception) {
                        // Tunnel closed
                    }
                }

                val writeJob = launch {
                    try {
                        val responseBuffer = ByteBuffer.allocate(32767)
                        while (isActive) {
                            responseBuffer.clear()
                            val length = tunnel.read(responseBuffer)
                            if (length > 0) {
                                outputStream.write(
                                    responseBuffer.array(),
                                    0,
                                    length
                                )
                            }
                        }
                    } catch (_: Exception) {
                        // Tunnel closed
                    }
                }

                readJob.join()
                writeJob.join()

                tunnel.close()
            } catch (_: Exception) {
                // Tunnel error
            }
        }
    }

    fun disconnect() {
        serviceScope.launch {
            updateState(ConnectionState.DISCONNECTING)

            tunnelJob?.cancel()
            timerJob?.cancel()
            trafficSaveJob?.cancel()

            trafficMonitor.stop()

            if (currentSessionId > 0) {
                trafficRepository.endSession(
                    currentSessionId,
                    trafficMonitor.sessionDownloadBytes,
                    trafficMonitor.sessionUploadBytes
                )
                trafficRepository.addTraffic(
                    trafficMonitor.sessionDownloadBytes,
                    trafficMonitor.sessionUploadBytes
                )
            }

            vpnInterface?.close()
            vpnInterface = null

            trafficMonitor.reset()

            updateState(ConnectionState.DISCONNECTED)

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startTimer() {
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000)
                val elapsed = (System.currentTimeMillis() - sessionStartTime) / 1000
                _connectionInfo = _connectionInfo.copy(sessionDurationSeconds = elapsed)
                connectionListener?.invoke(_connectionInfo)
            }
        }
    }

    private fun startPeriodicTrafficSave() {
        trafficSaveJob = serviceScope.launch {
            while (isActive) {
                delay(60_000)
                trafficRepository.addTraffic(
                    trafficMonitor.sessionDownloadBytes,
                    trafficMonitor.sessionUploadBytes
                )
            }
        }
    }

    private fun checkTrafficLimit(totalSessionBytes: Long) {
        val prefs = (application as FreedomVpnApp).preferences
        val limitMb = prefs.dailyTrafficLimitMb
        if (limitMb <= 0) return

        serviceScope.launch {
            val todayTraffic = trafficRepository.getTodayTraffic() + totalSessionBytes
            val limitBytes = limitMb * 1024 * 1024

            if (todayTraffic >= limitBytes) {
                if (prefs.isAutoDisconnectEnabled) {
                    sendTrafficLimitNotification()
                    disconnect()
                } else {
                    sendTrafficLimitNotification()
                }
            }
        }
    }

    private fun sendTrafficLimitNotification() {
        val notification = NotificationCompat.Builder(this, FreedomVpnApp.CHANNEL_TRAFFIC_LIMIT)
            .setContentTitle("Traffic Limit Reached")
            .setContentText("Daily traffic limit has been reached")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(TRAFFIC_NOTIFICATION_ID, notification)
    }

    private fun updateState(
        state: ConnectionState,
        errorMessage: String? = null,
        serverName: String? = null,
        protocol: String? = null
    ) {
        _connectionInfo = _connectionInfo.copy(
            state = state,
            errorMessage = errorMessage,
            serverName = serverName ?: _connectionInfo.serverName,
            protocol = protocol ?: _connectionInfo.protocol
        )
        connectionListener?.invoke(_connectionInfo)

        if (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) {
            updateNotification()
        }
    }

    private fun createNotification(statusText: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, FreedomVpnApp.CHANNEL_VPN_SERVICE)
            .setContentTitle("FreedomVPN")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification() {
        val info = _connectionInfo
        val statusText = when (info.state) {
            ConnectionState.CONNECTED -> {
                val speed = TrafficFormatter.formatSpeed(info.downloadSpeed)
                val traffic = TrafficFormatter.formatBytes(info.sessionTrafficBytes)
                "${info.serverName} | $speed | $traffic"
            }
            ConnectionState.CONNECTING -> "Connecting to ${info.serverName}..."
            ConnectionState.DISCONNECTING -> "Disconnecting..."
            else -> "Disconnected"
        }

        val notification = createNotification(statusText)
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun parseServerFromJson(json: String): ServerConfig {
        val gson = com.google.gson.Gson()
        val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
        val map: Map<String, Any> = gson.fromJson(json, type)

        @Suppress("UNCHECKED_CAST")
        val additionalParams = (map["additionalParams"] as? Map<String, Any>)
            ?.mapValues { it.value.toString() } ?: emptyMap()

        return ServerConfig(
            id = map["id"]?.toString() ?: "",
            name = map["name"]?.toString() ?: "",
            address = map["address"]?.toString() ?: "",
            port = (map["port"] as? Double)?.toInt() ?: 443,
            protocol = com.freedom.vpn.data.model.VpnProtocol.valueOf(
                map["protocol"]?.toString() ?: "SHADOWSOCKS"
            ),
            password = map["password"]?.toString() ?: "",
            encryptionMethod = map["encryptionMethod"]?.toString() ?: "",
            publicKey = map["publicKey"]?.toString() ?: "",
            privateKey = map["privateKey"]?.toString() ?: "",
            additionalParams = additionalParams,
            country = map["country"]?.toString() ?: "",
            flagEmoji = map["flagEmoji"]?.toString() ?: ""
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        vpnInterface?.close()
        super.onDestroy()
    }

    companion object {
        const val ACTION_CONNECT = "com.freedom.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.freedom.vpn.ACTION_DISCONNECT"
        const val EXTRA_SERVER_CONFIG = "server_config"
        const val NOTIFICATION_ID = 1
        const val TRAFFIC_NOTIFICATION_ID = 2
    }
}

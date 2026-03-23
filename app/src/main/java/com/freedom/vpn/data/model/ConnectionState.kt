package com.freedom.vpn.data.model

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}

data class ConnectionInfo(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val serverName: String = "",
    val protocol: String = "",
    val downloadSpeed: Long = 0L,
    val uploadSpeed: Long = 0L,
    val sessionTrafficBytes: Long = 0L,
    val sessionDurationSeconds: Long = 0L,
    val errorMessage: String? = null
)

package com.freedom.vpn.data.model

data class SubscriptionData(
    val servers: List<ServerConfig>,
    val totalTrafficBytes: Long = -1L,
    val usedTrafficBytes: Long = 0L,
    val expiryDate: String = "",
    val subscriptionName: String = ""
)

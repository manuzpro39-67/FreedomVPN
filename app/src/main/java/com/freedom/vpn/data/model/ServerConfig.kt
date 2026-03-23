package com.freedom.vpn.data.model

data class ServerConfig(
    val id: String,
    val name: String,
    val address: String,
    val port: Int,
    val protocol: VpnProtocol,
    val password: String = "",
    val encryptionMethod: String = "",
    val publicKey: String = "",
    val privateKey: String = "",
    val additionalParams: Map<String, String> = emptyMap(),
    val country: String = "",
    val flagEmoji: String = ""
)

enum class VpnProtocol(val displayName: String) {
    SHADOWSOCKS("Shadowsocks"),
    WIREGUARD("WireGuard"),
    CUSTOM_TLS("Custom TLS");

    companion object {
        fun fromString(value: String): VpnProtocol {
            return when {
                value.contains("ss://", ignoreCase = true) -> SHADOWSOCKS
                value.contains("wireguard", ignoreCase = true) -> WIREGUARD
                value.contains("vless", ignoreCase = true) ||
                    value.contains("vmess", ignoreCase = true) ||
                    value.contains("trojan", ignoreCase = true) -> CUSTOM_TLS
                else -> SHADOWSOCKS
            }
        }
    }
}

package com.freedom.vpn.subscription

import android.util.Base64
import com.freedom.vpn.data.model.ServerConfig
import com.freedom.vpn.data.model.SubscriptionData
import com.freedom.vpn.data.model.VpnProtocol
import java.net.URI
import java.net.URLDecoder

object SubscriptionParser {

    fun parse(rawBody: String, headers: Map<String, String> = emptyMap()): SubscriptionData {
        val decoded = tryBase64Decode(rawBody.trim())
        val lines = decoded.split("\n", "\r\n").filter { it.isNotBlank() }

        val servers = mutableListOf<ServerConfig>()
        var index = 0

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val config = parseLine(trimmed, index)
            if (config != null) {
                servers.add(config)
                index++
            }
        }

        val totalTraffic = parseTrafficFromHeaders(headers)
        val usedTraffic = parseUsedTrafficFromHeaders(headers)
        val expiry = headers["subscription-userinfo"]
            ?.let { parseExpiryFromUserInfo(it) } ?: ""
        val subName = headers["content-disposition"]
            ?.let { parseFilenameFromDisposition(it) } ?: "FreedomVPN"

        return SubscriptionData(
            servers = servers,
            totalTrafficBytes = totalTraffic,
            usedTrafficBytes = usedTraffic,
            expiryDate = expiry,
            subscriptionName = subName
        )
    }

    private fun tryBase64Decode(input: String): String {
        return try {
            val decoded = Base64.decode(input, Base64.DEFAULT)
            val result = String(decoded, Charsets.UTF_8)
            if (result.contains("://") || result.contains("ss://") ||
                result.contains("vmess://") || result.contains("vless://") ||
                result.contains("trojan://") || result.contains("wireguard://")) {
                result
            } else {
                input
            }
        } catch (_: Exception) {
            input
        }
    }

    private fun parseLine(line: String, index: Int): ServerConfig? {
        return when {
            line.startsWith("ss://") -> parseShadowsocks(line, index)
            line.startsWith("vmess://") -> parseVmess(line, index)
            line.startsWith("vless://") -> parseVless(line, index)
            line.startsWith("trojan://") -> parseTrojan(line, index)
            line.startsWith("wireguard://") -> parseWireGuard(line, index)
            else -> null
        }
    }

    private fun parseShadowsocks(uri: String, index: Int): ServerConfig? {
        return try {
            val withoutScheme = uri.removePrefix("ss://")
            val fragmentSplit = withoutScheme.split("#", limit = 2)
            val name = if (fragmentSplit.size > 1) {
                URLDecoder.decode(fragmentSplit[1], "UTF-8")
            } else {
                "Server ${index + 1}"
            }

            val mainPart = fragmentSplit[0]
            val atSplit = mainPart.split("@", limit = 2)

            val (method, password) = if (atSplit.size == 2) {
                val userInfo = tryBase64Decode(atSplit[0])
                val parts = userInfo.split(":", limit = 2)
                if (parts.size == 2) parts[0] to parts[1]
                else userInfo to ""
            } else {
                val decoded = tryBase64Decode(mainPart)
                val atIdx = decoded.lastIndexOf('@')
                if (atIdx > 0) {
                    val userInfo = decoded.substring(0, atIdx)
                    val parts = userInfo.split(":", limit = 2)
                    if (parts.size == 2) parts[0] to parts[1]
                    else userInfo to ""
                } else {
                    "" to ""
                }
            }

            val hostPort = if (atSplit.size == 2) {
                atSplit[1].split("?")[0]
            } else {
                val decoded = tryBase64Decode(mainPart)
                val atIdx = decoded.lastIndexOf('@')
                if (atIdx > 0) decoded.substring(atIdx + 1).split("?")[0]
                else ""
            }

            val colonIdx = hostPort.lastIndexOf(':')
            if (colonIdx < 0) return null

            val host = hostPort.substring(0, colonIdx)
            val port = hostPort.substring(colonIdx + 1).toIntOrNull() ?: 443

            val country = extractCountry(name)

            ServerConfig(
                id = "ss_$index",
                name = name,
                address = host,
                port = port,
                protocol = VpnProtocol.SHADOWSOCKS,
                password = password,
                encryptionMethod = method,
                country = country,
                flagEmoji = countryToFlag(country)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseVmess(uri: String, index: Int): ServerConfig? {
        return try {
            val encoded = uri.removePrefix("vmess://")
            val json = tryBase64Decode(encoded)

            val address = extractJsonField(json, "add") ?: return null
            val port = extractJsonField(json, "port")?.toIntOrNull() ?: 443
            val id = extractJsonField(json, "id") ?: ""
            val name = extractJsonField(json, "ps")
                ?: URLDecoder.decode(extractJsonField(json, "remark") ?: "Server ${index + 1}", "UTF-8")
            val net = extractJsonField(json, "net") ?: "tcp"
            val tls = extractJsonField(json, "tls") ?: ""
            val sni = extractJsonField(json, "sni") ?: ""
            val host = extractJsonField(json, "host") ?: ""

            val params = mutableMapOf<String, String>()
            params["net"] = net
            params["tls"] = tls
            params["sni"] = sni
            params["host"] = host
            params["type"] = "vmess"

            val country = extractCountry(name)

            ServerConfig(
                id = "vmess_$index",
                name = name,
                address = address,
                port = port,
                protocol = VpnProtocol.CUSTOM_TLS,
                password = id,
                encryptionMethod = "auto",
                country = country,
                flagEmoji = countryToFlag(country),
                additionalParams = params
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseVless(uri: String, index: Int): ServerConfig? {
        return try {
            val parsed = URI(uri)
            val uuid = parsed.userInfo ?: ""
            val host = parsed.host ?: return null
            val port = if (parsed.port > 0) parsed.port else 443

            val fragment = parsed.fragment ?: ""
            val name = if (fragment.isNotBlank()) {
                URLDecoder.decode(fragment, "UTF-8")
            } else {
                "Server ${index + 1}"
            }

            val queryParams = parseQueryString(parsed.query ?: "")
            queryParams["type"] = "vless"

            val country = extractCountry(name)

            ServerConfig(
                id = "vless_$index",
                name = name,
                address = host,
                port = port,
                protocol = VpnProtocol.CUSTOM_TLS,
                password = uuid,
                encryptionMethod = queryParams["encryption"] ?: "none",
                country = country,
                flagEmoji = countryToFlag(country),
                additionalParams = queryParams
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTrojan(uri: String, index: Int): ServerConfig? {
        return try {
            val parsed = URI(uri)
            val password = parsed.userInfo ?: ""
            val host = parsed.host ?: return null
            val port = if (parsed.port > 0) parsed.port else 443

            val fragment = parsed.fragment ?: ""
            val name = if (fragment.isNotBlank()) {
                URLDecoder.decode(fragment, "UTF-8")
            } else {
                "Server ${index + 1}"
            }

            val queryParams = parseQueryString(parsed.query ?: "")
            queryParams["type"] = "trojan"

            val country = extractCountry(name)

            ServerConfig(
                id = "trojan_$index",
                name = name,
                address = host,
                port = port,
                protocol = VpnProtocol.CUSTOM_TLS,
                password = password,
                encryptionMethod = "tls",
                country = country,
                flagEmoji = countryToFlag(country),
                additionalParams = queryParams
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseWireGuard(uri: String, index: Int): ServerConfig? {
        return try {
            val parsed = URI(uri)
            val privateKey = parsed.userInfo ?: ""
            val host = parsed.host ?: return null
            val port = if (parsed.port > 0) parsed.port else 51820

            val fragment = parsed.fragment ?: ""
            val name = if (fragment.isNotBlank()) {
                URLDecoder.decode(fragment, "UTF-8")
            } else {
                "Server ${index + 1}"
            }

            val queryParams = parseQueryString(parsed.query ?: "")

            val country = extractCountry(name)

            ServerConfig(
                id = "wg_$index",
                name = name,
                address = host,
                port = port,
                protocol = VpnProtocol.WIREGUARD,
                privateKey = privateKey,
                publicKey = queryParams["publickey"] ?: "",
                country = country,
                flagEmoji = countryToFlag(country),
                additionalParams = queryParams
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseQueryString(query: String): MutableMap<String, String> {
        val map = mutableMapOf<String, String>()
        if (query.isBlank()) return map
        query.split("&").forEach { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) {
                map[URLDecoder.decode(parts[0], "UTF-8")] =
                    URLDecoder.decode(parts[1], "UTF-8")
            }
        }
        return map
    }

    private fun extractJsonField(json: String, field: String): String? {
        val pattern = "\"$field\"\\s*:\\s*\"([^\"]*)\""
        val regex = Regex(pattern)
        val match = regex.find(json)
        return match?.groupValues?.get(1)
            ?: run {
                val numPattern = "\"$field\"\\s*:\\s*([0-9]+)"
                val numRegex = Regex(numPattern)
                numRegex.find(json)?.groupValues?.get(1)
            }
    }

    private fun parseTrafficFromHeaders(headers: Map<String, String>): Long {
        val userInfo = headers["subscription-userinfo"] ?: return -1L
        val totalMatch = Regex("total=(\\d+)").find(userInfo)
        return totalMatch?.groupValues?.get(1)?.toLongOrNull() ?: -1L
    }

    private fun parseUsedTrafficFromHeaders(headers: Map<String, String>): Long {
        val userInfo = headers["subscription-userinfo"] ?: return 0L
        val uploadMatch = Regex("upload=(\\d+)").find(userInfo)
        val downloadMatch = Regex("download=(\\d+)").find(userInfo)
        val upload = uploadMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val download = downloadMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        return upload + download
    }

    private fun parseExpiryFromUserInfo(userInfo: String): String {
        val expiryMatch = Regex("expire=(\\d+)").find(userInfo)
        val timestamp = expiryMatch?.groupValues?.get(1)?.toLongOrNull() ?: return ""
        val date = java.util.Date(timestamp * 1000)
        return java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.US).format(date)
    }

    private fun parseFilenameFromDisposition(disposition: String): String {
        val filenameMatch = Regex("filename=\"?([^\"]+)\"?").find(disposition)
        return filenameMatch?.groupValues?.get(1)?.trim() ?: "FreedomVPN"
    }

    private fun extractCountry(name: String): String {
        val countryPatterns = mapOf(
            "US" to listOf("USA", "United States", "US ", "America"),
            "DE" to listOf("Germany", "Deutschland", "DE "),
            "NL" to listOf("Netherlands", "Holland", "NL "),
            "GB" to listOf("UK", "United Kingdom", "Britain", "GB "),
            "FR" to listOf("France", "FR "),
            "JP" to listOf("Japan", "JP "),
            "SG" to listOf("Singapore", "SG "),
            "HK" to listOf("Hong Kong", "HK "),
            "RU" to listOf("Russia", "RU "),
            "CA" to listOf("Canada", "CA "),
            "AU" to listOf("Australia", "AU "),
            "FI" to listOf("Finland", "FI "),
            "SE" to listOf("Sweden", "SE "),
            "CH" to listOf("Switzerland", "CH "),
            "TR" to listOf("Turkey", "TR "),
            "KZ" to listOf("Kazakhstan", "KZ ")
        )
        val upperName = name.uppercase()
        for ((code, patterns) in countryPatterns) {
            if (patterns.any { upperName.contains(it.uppercase()) }) {
                return code
            }
        }
        return ""
    }

    private fun countryToFlag(countryCode: String): String {
        if (countryCode.length != 2) return ""
        val first = Character.toChars(0x1F1E6 + (countryCode[0].uppercaseChar() - 'A'))
        val second = Character.toChars(0x1F1E6 + (countryCode[1].uppercaseChar() - 'A'))
        return String(first) + String(second)
    }
}

package com.freedom.vpn.util

import java.util.Locale

object TrafficFormatter {

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024))
        }
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        return when {
            bytesPerSecond < 1024 -> "$bytesPerSecond B/s"
            bytesPerSecond < 1024 * 1024 -> String.format(Locale.US, "%.1f KB/s", bytesPerSecond / 1024.0)
            else -> String.format(Locale.US, "%.2f MB/s", bytesPerSecond / (1024.0 * 1024))
        }
    }

    fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
    }

    fun mbToBytes(mb: Long): Long = mb * 1024 * 1024

    fun bytesToMb(bytes: Long): Long = bytes / (1024 * 1024)

    fun formatPercentage(used: Long, total: Long): String {
        if (total <= 0) return "N/A"
        val percentage = (used.toDouble() / total * 100).coerceIn(0.0, 100.0)
        return String.format(Locale.US, "%.1f%%", percentage)
    }
}

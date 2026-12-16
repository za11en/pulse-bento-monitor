package com.pulsebento.monitor.data.telemetry

import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.TempUnit
import java.util.Locale
import kotlin.math.roundToInt

object TelemetryFormatters {

    fun formatPercent(value: Float): String {
        return "${value.coerceIn(0f, 100f).roundToInt()}%"
    }

    fun formatTemperature(celsius: Float, unit: TempUnit): String {
        return when (unit) {
            TempUnit.CELSIUS -> String.format(Locale.US, "%.1f°C", celsius)
            TempUnit.FAHRENHEIT -> {
                val f = celsius * 9f / 5f + 32f
                String.format(Locale.US, "%.1f°F", f)
            }
        }
    }

    fun convertTemperature(celsius: Float, unit: TempUnit): Float {
        return when (unit) {
            TempUnit.CELSIUS -> celsius
            TempUnit.FAHRENHEIT -> celsius * 9f / 5f + 32f
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L) return "$safe B"
        val kb = safe / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        if (gb < 1024.0) return String.format(Locale.US, "%.1f GB", gb)
        val tb = gb / 1024.0
        return String.format(Locale.US, "%.2f TB", tb)
    }

    fun formatNetworkSpeed(bytesPerSec: Long, unit: NetworkUnit): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when (unit) {
            NetworkUnit.MBPS -> {
                val mbps = (safe * 8.0) / 1_000_000.0
                when {
                    mbps < 0.01 -> "0.0 Mbps"
                    mbps < 10.0 -> String.format(Locale.US, "%.2f Mbps", mbps)
                    else -> String.format(Locale.US, "%.1f Mbps", mbps)
                }
            }
            NetworkUnit.MB_PER_SEC -> {
                val mbPerSec = safe / 1_000_000.0
                when {
                    mbPerSec < 0.01 -> "0.0 MB/s"
                    mbPerSec < 10.0 -> String.format(Locale.US, "%.2f MB/s", mbPerSec)
                    else -> String.format(Locale.US, "%.1f MB/s", mbPerSec)
                }
            }
        }
    }

    fun formatNetworkSpeedCompact(bytesPerSec: Long, unit: NetworkUnit): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when (unit) {
            NetworkUnit.MBPS -> {
                val mbps = (safe * 8.0) / 1_000_000.0
                when {
                    mbps < 0.05 -> "0M"
                    mbps < 100.0 -> String.format(Locale.US, "%.1fM", mbps)
                    else -> String.format(Locale.US, "%.0fM", mbps)
                }
            }
            NetworkUnit.MB_PER_SEC -> {
                val mbPerSec = safe / 1_000_000.0
                when {
                    mbPerSec < 0.05 -> "0M/s"
                    mbPerSec < 100.0 -> String.format(Locale.US, "%.1fM/s", mbPerSec)
                    else -> String.format(Locale.US, "%.0fM/s", mbPerSec)
                }
            }
        }
    }

    fun bytesPerSecToMbps(bytesPerSec: Long): Float {
        return ((bytesPerSec.coerceAtLeast(0L) * 8.0) / 1_000_000.0).toFloat()
    }

    fun formatFrequencyMhz(mhz: Int): String {
        return if (mhz >= 1000) {
            String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
        } else {
            "$mhz MHz"
        }
    }

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "${diffSec}s ago"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86400L -> "${diffSec / 3600L}h ago"
            else -> "${diffSec / 86400L}d ago"
        }
    }
}

package com.pulsebento.monitor

import com.pulsebento.monitor.data.model.NetworkUnit
import com.pulsebento.monitor.data.model.TempUnit
import com.pulsebento.monitor.data.telemetry.TelemetryFormatters
import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetryFormattersTest {

    @Test
    fun formatBytes_scalesAcrossUnits() {
        assertEquals("512 B", TelemetryFormatters.formatBytes(512L))
        assertEquals("2.0 KB", TelemetryFormatters.formatBytes(2048L))
        assertEquals("4.5 MB", TelemetryFormatters.formatBytes((4.5 * 1024 * 1024).toLong()))
        assertEquals("8.0 GB", TelemetryFormatters.formatBytes(8L * 1024 * 1024 * 1024))
    }

    @Test
    fun formatTemperature_convertsCelsiusAndFahrenheit() {
        assertEquals("36.5°C", TelemetryFormatters.formatTemperature(36.5f, TempUnit.CELSIUS))
        assertEquals("97.7°F", TelemetryFormatters.formatTemperature(36.5f, TempUnit.FAHRENHEIT))
        assertEquals("32.0°F", TelemetryFormatters.formatTemperature(0f, TempUnit.FAHRENHEIT))
    }

    @Test
    fun formatNetworkSpeed_supportsMbpsAndMBPerSec() {
        val twoMegabytesPerSec = 2_000_000L
        assertEquals("16.0 Mbps", TelemetryFormatters.formatNetworkSpeed(twoMegabytesPerSec, NetworkUnit.MBPS))
        assertEquals("2.00 MB/s", TelemetryFormatters.formatNetworkSpeed(twoMegabytesPerSec, NetworkUnit.MB_PER_SEC))
        assertEquals("0.0 Mbps", TelemetryFormatters.formatNetworkSpeed(0L, NetworkUnit.MBPS))
    }

    @Test
    fun formatNetworkSpeedCompact_formatsTightWidgetLabels() {
        val twoMegabytesPerSec = 2_000_000L
        assertEquals("16.0M", TelemetryFormatters.formatNetworkSpeedCompact(twoMegabytesPerSec, NetworkUnit.MBPS))
        assertEquals("2.0M/s", TelemetryFormatters.formatNetworkSpeedCompact(twoMegabytesPerSec, NetworkUnit.MB_PER_SEC))
        assertEquals("0M", TelemetryFormatters.formatNetworkSpeedCompact(0L, NetworkUnit.MBPS))
    }

    @Test
    fun formatPercent_clampsBounds() {
        assertEquals("0%", TelemetryFormatters.formatPercent(-4f))
        assertEquals("43%", TelemetryFormatters.formatPercent(42.6f))
        assertEquals("100%", TelemetryFormatters.formatPercent(120f))
    }
}

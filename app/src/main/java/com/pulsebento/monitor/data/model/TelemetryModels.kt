package com.pulsebento.monitor.data.model

enum class StatusLevel(val label: String) {
    NOMINAL("Nominal"),
    WARNING("Elevated"),
    CRITICAL("Critical")
}

enum class MetricType(val title: String, val unitLabel: String) {
    CPU("CPU", "%"),
    RAM("RAM", "%"),
    TEMPERATURE("Temp", "°C"),
    WIFI("Wi-Fi", "Mbps"),
    STORAGE("Storage", "%"),
    BATTERY("Battery", "%")
}

enum class ThemeMode(val label: String) {
    OBSIDIAN("Obsidian Dark"),
    OLED("True OLED"),
    MATERIAL_YOU("Material You")
}

enum class TempUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

enum class NetworkUnit(val label: String) {
    MBPS("Mbps"),
    MB_PER_SEC("MB/s")
}

enum class CornerStyle(val label: String, val radiusDp: Int) {
    ROUNDED("Rounded", 22),
    PILL("Soft Pill", 28),
    SHARP("Crisp", 12)
}

enum class WidgetType(val label: String, val metricType: MetricType?) {
    CPU("CPU", MetricType.CPU),
    RAM("RAM", MetricType.RAM),
    TEMP("Temp", MetricType.TEMPERATURE),
    WIFI("Wi-Fi", MetricType.WIFI),
    STORAGE("Storage", MetricType.STORAGE),
    BATTERY("Battery", MetricType.BATTERY),
    BENTO("Bento", null)
}

enum class WidgetSizeClass(val label: String, val widthDp: Int, val heightDp: Int) {
    SMALL_2X1("2×1", 110, 56),
    SQUARE_2X2("2×2", 130, 130),
    WIDE_4X2("4×2", 260, 130),
    LARGE_4X3("4×3", 260, 210)
}

enum class WallpaperBackdrop(val label: String) {
    DARK_ABSTRACT("Dark Abstract"),
    LIGHT_PASTEL("Light Pastel"),
    SOLID("Solid")
}

data class CpuTelemetry(
    val usagePercent: Float = 0f,
    val coreCount: Int = 8,
    val currentFreqMhz: Int = 0,
    val maxFreqMhz: Int = 0,
    val history: List<Float> = emptyList(),
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class RamTelemetry(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usagePercent: Float = 0f,
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class TempTelemetry(
    val celsius: Float = 0f,
    val sourceLabel: String = "Battery Sensor",
    val history: List<Float> = emptyList(),
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class WifiTelemetry(
    val isConnected: Boolean = false,
    val ssid: String = "Disconnected",
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val linkSpeedMbps: Int = 0,
    val rssiDbm: Int = -100,
    val downloadHistoryMbps: List<Float> = emptyList(),
    val uploadHistoryMbps: List<Float> = emptyList(),
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class StorageTelemetry(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usagePercent: Float = 0f,
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeType: String = "Discharging",
    val voltageMv: Int = 0,
    val currentMa: Int = 0,
    val wattageWatts: Float = 0f,
    val healthLabel: String = "Good",
    val status: StatusLevel = StatusLevel.NOMINAL
)

data class TelemetrySnapshot(
    val timestampMillis: Long = System.currentTimeMillis(),
    val cpu: CpuTelemetry = CpuTelemetry(),
    val ram: RamTelemetry = RamTelemetry(),
    val temp: TempTelemetry = TempTelemetry(),
    val wifi: WifiTelemetry = WifiTelemetry(),
    val storage: StorageTelemetry = StorageTelemetry(),
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val overallStatus: StatusLevel = StatusLevel.NOMINAL,
    val healthScore: Int = 100
)

data class AlertRule(
    val metricType: MetricType,
    val enabled: Boolean,
    val threshold: Float,
    val cooldownMinutes: Int,
    val isBelowThreshold: Boolean = false
)

data class AlertEvent(
    val id: String,
    val metricType: MetricType,
    val title: String,
    val detail: String,
    val timestampMillis: Long,
    val severity: StatusLevel
)

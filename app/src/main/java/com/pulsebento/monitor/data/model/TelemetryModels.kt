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

enum class IndicatorStyle(val label: String) {
    GRADIENT_BAR("Gradient Bar"),
    HALF_CIRCLE("Half-Circle"),
    RADIAL_ARC("Radial Arc"),
    SEGMENTED("Segmented")
}

enum class WidgetColorMode(val label: String) {
    SEMANTIC("Semantic"),
    SMOOTH_GRADIENT("Gradient"),
    CUSTOM_ACCENT("Accent"),
    MATERIAL_YOU("Material You")
}

enum class AccentPreset(val label: String, val startHex: Long, val endHex: Long) {
    OCEAN("Ocean", 0xFF38BDF8L, 0xFF6366F1L),
    MINT("Mint", 0xFF2DD4BFL, 0xFF34D399L),
    VIOLET("Violet", 0xFFA78BFAL, 0xFFF472B6L),
    AMBER("Amber", 0xFFFBBF24L, 0xFFF97316L),
    ROSE("Rose", 0xFFFB7185L, 0xFFE11D48L),
    MONOCHROME("Mono", 0xFFE2E8F0L, 0xFF94A3B8L)
}

enum class WidgetStylePreset(val label: String) {
    OCEAN_GRADIENT("Ocean Gradient"),
    PIXEL_MINIMAL("Pixel Minimal"),
    OLED_PRO("OLED Pro"),
    THERMAL_STRIP("Thermal Strip")
}

enum class WidgetBackgroundStyle(val label: String) {
    SOLID("Solid"),
    TRANSLUCENT_GLASS("Glass"),
    TRANSPARENT("Transparent")
}

enum class SparklineScaleMode(val label: String) {
    AUTO_SCALE("Auto-Scale"),
    FIXED_100("Fixed 100 Mbps")
}

enum class ChargingTier(val label: String) {
    NOT_CHARGING("Discharging"),
    SLOW("Slow"),
    STANDARD("Standard"),
    FAST("Fast"),
    RAPID_PD("Rapid PD");

    companion object {
        fun classify(isCharging: Boolean, watts: Float, chargeType: String = ""): ChargingTier {
            if (!isCharging) return NOT_CHARGING
            if (watts <= 0f) {
                return if (chargeType == "AC Fast") STANDARD else SLOW
            }
            return when {
                watts < 5f -> SLOW
                watts < 12f -> STANDARD
                watts < 22f -> FAST
                else -> RAPID_PD
            }
        }
    }
}

enum class CombinedPreset(val label: String) {
    ALL_BENTO("All Bento"),
    CPU_RAM("CPU + RAM"),
    CPU_TEMP("CPU + Temp"),
    WIFI_BATTERY("Wi-Fi + Bat"),
    RAM_STORAGE("RAM + Disk")
}

enum class LayoutOrientation(val label: String) {
    AUTO("Auto"),
    HORIZONTAL("Horizontal"),
    VERTICAL("Vertical")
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
    TALL_1X2("1×2", 56, 120),
    STRIP_1X5("1×5", 56, 280),
    COMPACT_2X1("2×1", 110, 56),
    SQUARE_2X2("2×2", 130, 130),
    WIDE_4X1("4×1", 260, 56),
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
    val perCoreFreqMhz: List<Int> = emptyList(),
    val clusterSummary: String = "",
    val isThrottled: Boolean = false,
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
    val connectionType: String = "Offline",
    val ssid: String = "Disconnected",
    val wifiStandard: String = "",
    val signalQuality: String = "",
    val localIpAddress: String = "",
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
    val chargingTier: ChargingTier = ChargingTier.NOT_CHARGING,
    val peakChargeWatts: Float = 0f,
    val cableQualityNote: String = "",
    val healthLabel: String = "Good",
    val cycleCount: Int? = null,
    val ratePercentPerHour: Float? = null,
    val estimatedRemainingLabel: String? = null,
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

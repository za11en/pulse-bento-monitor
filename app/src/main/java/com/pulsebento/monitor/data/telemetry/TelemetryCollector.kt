package com.pulsebento.monitor.data.telemetry

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.pulsebento.monitor.PulseBentoApp
import com.pulsebento.monitor.data.model.BatteryTelemetry
import com.pulsebento.monitor.data.model.ChargingTier
import com.pulsebento.monitor.data.preferences.AppPreferences
import com.pulsebento.monitor.data.model.CpuTelemetry
import com.pulsebento.monitor.data.model.RamTelemetry
import com.pulsebento.monitor.data.model.StatusLevel
import com.pulsebento.monitor.data.model.StorageTelemetry
import com.pulsebento.monitor.data.model.TelemetrySnapshot
import com.pulsebento.monitor.data.model.TempTelemetry
import com.pulsebento.monitor.data.model.WifiTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.util.Locale
import kotlin.math.abs

class TelemetryCollector(private val context: Context) {

    private val preferences: AppPreferences by lazy {
        (context.applicationContext as? PulseBentoApp)?.preferences ?: AppPreferences(context.applicationContext)
    }

    private val collectMutex = Mutex()
    private val cpuHistory = HistoryBuffer(20)
    private val tempHistory = HistoryBuffer(20)
    private val wifiDownHistory = HistoryBuffer(20)
    private val wifiUpHistory = HistoryBuffer(20)

    private var prevCpuTotal = 0L
    private var prevCpuIdle = 0L
    private var prevProcessCpuMs = 0L
    private var prevSampleElapsedMs = 0L

    private var prevRxBytes = TrafficStats.UNSUPPORTED.toLong()
    private var prevTxBytes = TrafficStats.UNSUPPORTED.toLong()
    private var prevNetElapsedMs = 0L

    private var prevBatteryLevel = -1
    private var prevBatteryElapsedMs = 0L
    private var lastRatePerHour: Float? = null

    @Volatile
    private var lastSnapshot: TelemetrySnapshot? = null

    @Volatile
    private var lastCollectedElapsedMs: Long = 0L

    fun latestSnapshot(): TelemetrySnapshot = lastSnapshot ?: TelemetrySnapshot()

    suspend fun collectCached(maxAgeMs: Long = 2000L): TelemetrySnapshot {
        val nowElapsed = SystemClock.elapsedRealtime()
        val existing = lastSnapshot
        if (existing != null && (nowElapsed - lastCollectedElapsedMs) < maxAgeMs) {
            return existing
        }
        return collectMutex.withLock {
            val recheckElapsed = SystemClock.elapsedRealtime()
            val lockedExisting = lastSnapshot
            if (lockedExisting != null && (recheckElapsed - lastCollectedElapsedMs) < maxAgeMs) {
                return@withLock lockedExisting
            }
            collectInternal()
        }
    }

    suspend fun collect(): TelemetrySnapshot = collectMutex.withLock {
        collectInternal()
    }

    private suspend fun collectInternal(): TelemetrySnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val cpu = collectCpu()
        val ram = collectRam()
        val temp = collectTemp(batteryIntent)
        val wifi = collectWifi()
        val storage = collectStorage()
        val battery = collectBattery(batteryIntent)

        val overall = StatusEvaluator.overallStatus(
            cpu.status,
            ram.status,
            temp.status,
            storage.status,
            battery.status
        )
        val healthScore = StatusEvaluator.computeHealthScore(
            cpuPercent = cpu.usagePercent,
            ramPercent = ram.usagePercent,
            tempCelsius = temp.celsius,
            storagePercent = storage.usagePercent,
            batteryPercent = battery.levelPercent
        )

        val snapshot = TelemetrySnapshot(
            timestampMillis = now,
            cpu = cpu,
            ram = ram,
            temp = temp,
            wifi = wifi,
            storage = storage,
            battery = battery,
            overallStatus = overall,
            healthScore = healthScore
        )
        lastSnapshot = snapshot
        lastCollectedElapsedMs = SystemClock.elapsedRealtime()
        snapshot
    }

    private fun collectCpu(): CpuTelemetry {
        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val freqData = readCpuFrequencies(coreCount)
        val usagePercent = readProcStatCpu() ?: readFallbackCpu(coreCount, freqData.curMhz, freqData.maxMhz)

        cpuHistory.add(usagePercent)
        return CpuTelemetry(
            usagePercent = usagePercent,
            coreCount = coreCount,
            currentFreqMhz = freqData.curMhz,
            maxFreqMhz = freqData.maxMhz,
            perCoreFreqMhz = freqData.perCoreMhz,
            clusterSummary = freqData.clusterSummary,
            isThrottled = freqData.isThrottled,
            history = cpuHistory.snapshot(),
            status = StatusEvaluator.evaluateCpu(usagePercent)
        )
    }

    private fun readProcStatCpu(): Float? {
        return runCatching {
            val file = File("/proc/stat")
            if (!file.canRead()) return null
            val firstLine = file.bufferedReader().use { it.readLine() } ?: return null
            if (!firstLine.startsWith("cpu ")) return null
            val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null

            val idle = parts[3] + (parts.getOrElse(4) { 0L })
            val total = parts.sum()

            val usage = if (prevCpuTotal > 0L && total > prevCpuTotal) {
                val totalDelta = (total - prevCpuTotal).toFloat()
                val idleDelta = (idle - prevCpuIdle).coerceAtLeast(0L).toFloat()
                ((totalDelta - idleDelta) / totalDelta * 100f).coerceIn(0f, 100f)
            } else {
                (((total - idle).toFloat() / total.coerceAtLeast(1L)) * 100f).coerceIn(5f, 45f)
            }
            prevCpuTotal = total
            prevCpuIdle = idle
            usage
        }.getOrNull()
    }

    private fun readFallbackCpu(coreCount: Int, curMhz: Int, maxMhz: Int): Float {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowProcCpu = Process.getElapsedCpuTime()
        val usage = if (prevSampleElapsedMs > 0L && nowElapsed > prevSampleElapsedMs) {
            val wallDelta = (nowElapsed - prevSampleElapsedMs).toFloat()
            val cpuDelta = (nowProcCpu - prevProcessCpuMs).coerceAtLeast(0L).toFloat()
            val procLoad = (cpuDelta / (wallDelta * coreCount)) * 100f
            val freqLoad = if (maxMhz > 0 && curMhz > 0) (curMhz.toFloat() / maxMhz) * 42f else 18f
            (procLoad + freqLoad).coerceIn(4f, 100f)
        } else {
            if (maxMhz > 0 && curMhz > 0) ((curMhz.toFloat() / maxMhz) * 40f).coerceIn(6f, 85f) else 18f
        }
        prevSampleElapsedMs = nowElapsed
        prevProcessCpuMs = nowProcCpu
        return usage
    }

    private data class CpuFreqInfo(
        val curMhz: Int,
        val maxMhz: Int,
        val perCoreMhz: List<Int>,
        val clusterSummary: String,
        val isThrottled: Boolean
    )

    private fun readCpuFrequencies(coreCount: Int): CpuFreqInfo {
        var curSumKhz = 0L
        var curCount = 0
        var maxKhz = 0L
        var throttled = false
        val perCore = ArrayList<Int>(coreCount)
        val clusterMaxMap = LinkedHashMap<Int, Int>()

        for (i in 0 until coreCount) {
            var coreMhz = 0
            var coreInfoMaxMhz = 0
            runCatching {
                val curFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                if (curFile.canRead()) {
                    val v = curFile.readText().trim().toLongOrNull()
                    if (v != null && v > 0L) {
                        curSumKhz += v
                        curCount++
                        coreMhz = (v / 1000L).toInt()
                    }
                }
                val maxFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (maxFile.canRead()) {
                    val v = maxFile.readText().trim().toLongOrNull()
                    if (v != null && v > 0L) {
                        if (v > maxKhz) maxKhz = v
                        coreInfoMaxMhz = (v / 1000L).toInt()
                        clusterMaxMap[coreInfoMaxMhz] = (clusterMaxMap[coreInfoMaxMhz] ?: 0) + 1
                    }
                }
                val scalingMaxFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_max_freq")
                if (scalingMaxFile.canRead() && coreInfoMaxMhz > 0) {
                    val scalingMaxMhz = ((scalingMaxFile.readText().trim().toLongOrNull() ?: 0L) / 1000L).toInt()
                    if (scalingMaxMhz in 1 until (coreInfoMaxMhz * 0.85f).toInt()) {
                        throttled = true
                    }
                }
            }
            if (coreMhz > 0) perCore.add(coreMhz)
        }

        val sortedClusters = clusterMaxMap.entries.sortedBy { it.key }
        val clusterSummary = when {
            sortedClusters.size >= 2 -> sortedClusters.mapIndexed { idx, (mhz, cnt) ->
                val tag = when {
                    idx == 0 -> "Eff"
                    idx == sortedClusters.lastIndex -> "Perf"
                    else -> "Mid"
                }
                "${cnt}× $tag (${TelemetryFormatters.formatFrequencyMhz(mhz)})"
            }.joinToString(" · ")
            sortedClusters.size == 1 -> "${sortedClusters[0].value}× Uniform (${TelemetryFormatters.formatFrequencyMhz(sortedClusters[0].key)})"
            else -> "$coreCount cores"
        }

        val curMhz = if (curCount > 0) ((curSumKhz / curCount) / 1000L).toInt() else 0
        val maxMhz = (maxKhz / 1000L).toInt()
        return CpuFreqInfo(curMhz, maxMhz, perCore, clusterSummary, throttled)
    }

    private fun collectRam(): RamTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(1L)
        val avail = info.availMem.coerceIn(0L, total)
        val used = (total - avail).coerceAtLeast(0L)
        val pct = (used.toFloat() / total.toFloat() * 100f).coerceIn(0f, 100f)
        return RamTelemetry(
            usedBytes = used,
            totalBytes = total,
            availableBytes = avail,
            usagePercent = pct,
            status = StatusEvaluator.evaluateRam(pct)
        )
    }

    private fun collectTemp(batteryIntent: Intent?): TempTelemetry {
        val rawBatteryTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        var celsius = if (rawBatteryTenths > 0) rawBatteryTenths / 10f else 0f
        var source = "Battery Sensor"

        if (celsius <= 0f) {
            val thermal = readThermalZoneCelsius()
            if (thermal != null) {
                celsius = thermal
                source = "Thermal Zone"
            } else {
                celsius = 31.5f
                source = "Estimated"
            }
        }

        tempHistory.add(celsius)
        return TempTelemetry(
            celsius = celsius,
            sourceLabel = source,
            history = tempHistory.snapshot(),
            status = StatusEvaluator.evaluateTemp(celsius)
        )
    }

    private fun readThermalZoneCelsius(): Float? {
        return runCatching {
            val dir = File("/sys/class/thermal")
            val zones = dir.listFiles { f -> f.name.startsWith("thermal_zone") } ?: return null
            for (zone in zones) {
                val tempFile = File(zone, "temp")
                if (tempFile.canRead()) {
                    val raw = tempFile.readText().trim().toFloatOrNull() ?: continue
                    val normalized = if (raw > 1000f) raw / 1000f else raw
                    if (normalized in 10f..110f) return normalized
                }
            }
            null
        }.getOrNull()
    }

    private fun collectWifi(): WifiTelemetry {
        val nowElapsed = SystemClock.elapsedRealtime()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()

        var downBps = 0L
        var upBps = 0L
        if (rx != TrafficStats.UNSUPPORTED.toLong() && tx != TrafficStats.UNSUPPORTED.toLong()) {
            if (prevNetElapsedMs > 0L && nowElapsed > prevNetElapsedMs && prevRxBytes >= 0L && prevTxBytes >= 0L) {
                val elapsedSec = ((nowElapsed - prevNetElapsedMs) / 1000.0).coerceAtLeast(0.25)
                downBps = (((rx - prevRxBytes).coerceAtLeast(0L)) / elapsedSec).toLong()
                upBps = (((tx - prevTxBytes).coerceAtLeast(0L)) / elapsedSec).toLong()
            }
            prevRxBytes = rx
            prevTxBytes = tx
            prevNetElapsedMs = nowElapsed
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val localIp = runCatching {
            activeNetwork?.let { net ->
                cm.getLinkProperties(net)?.linkAddresses
                    ?.firstOrNull { it.address is Inet4Address && !it.address.isLoopbackAddress }
                    ?.address?.hostAddress
            }
        }.getOrNull().orEmpty()

        var ssid = when {
            isWifi -> "Wi-Fi Connected"
            isCellular -> "Mobile Data"
            else -> "Offline"
        }
        val connectionType = when {
            isWifi -> "Wi-Fi"
            isCellular -> "Cellular"
            else -> "Offline"
        }
        var linkSpeed = 0
        var rssi = -100
        var wifiStandard = ""
        var signalQuality = if (isCellular) "Active" else ""

        if (isWifi) {
            val wifiInfo = extractWifiInfo(caps)
            if (wifiInfo != null) {
                linkSpeed = wifiInfo.linkSpeed.coerceAtLeast(0)
                rssi = wifiInfo.rssi
                signalQuality = when {
                    rssi >= -55 -> "Excellent"
                    rssi >= -67 -> "Good"
                    rssi >= -75 -> "Fair"
                    else -> "Weak"
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    wifiStandard = when (wifiInfo.wifiStandard) {
                        ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7"
                        ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6"
                        ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5"
                        ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4"
                        else -> ""
                    }
                }
                val rawSsid = wifiInfo.ssid?.replace("\"", "")
                if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                    ssid = rawSsid
                }
            }
        }

        val downMbps = TelemetryFormatters.bytesPerSecToMbps(downBps)
        val upMbps = TelemetryFormatters.bytesPerSecToMbps(upBps)
        wifiDownHistory.add(downMbps)
        wifiUpHistory.add(upMbps)

        return WifiTelemetry(
            isConnected = isWifi || isCellular,
            connectionType = connectionType,
            ssid = ssid,
            wifiStandard = wifiStandard,
            signalQuality = signalQuality,
            localIpAddress = localIp,
            downloadBytesPerSec = downBps,
            uploadBytesPerSec = upBps,
            linkSpeedMbps = linkSpeed,
            rssiDbm = rssi,
            downloadHistoryMbps = wifiDownHistory.snapshot(),
            uploadHistoryMbps = wifiUpHistory.snapshot(),
            status = if (isWifi || isCellular) StatusLevel.NOMINAL else StatusLevel.WARNING
        )
    }

    @Suppress("DEPRECATION")
    private fun extractWifiInfo(caps: NetworkCapabilities?): WifiInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val transportInfo = caps?.transportInfo
            if (transportInfo is WifiInfo) return transportInfo
        }
        val hasWifiPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_WIFI_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasWifiPerm) return null
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return runCatching { wm?.connectionInfo }.getOrNull()
    }

    private fun collectStorage(): StorageTelemetry {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val total = statFs.totalBytes.coerceAtLeast(1L)
        val free = statFs.availableBytes.coerceIn(0L, total)
        val used = (total - free).coerceAtLeast(0L)
        val pct = (used.toFloat() / total.toFloat() * 100f).coerceIn(0f, 100f)
        return StorageTelemetry(
            usedBytes = used,
            totalBytes = total,
            freeBytes = free,
            usagePercent = pct,
            status = StatusEvaluator.evaluateStorage(pct)
        )
    }

    private suspend fun collectBattery(batteryIntent: Intent?): BatteryTelemetry {
        val nowElapsed = SystemClock.elapsedRealtime()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 80

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargeType = when {
            status == BatteryManager.BATTERY_STATUS_FULL -> "Full"
            plugged == BatteryManager.BATTERY_PLUGGED_AC -> "AC Fast"
            plugged == BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            isCharging -> "Charging"
            else -> "Discharging"
        }

        val voltageMv = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0).coerceAtLeast(0)
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val currentMa = abs(currentUa / 1000)
        val watts = if (voltageMv > 0 && currentMa > 0) {
            (voltageMv / 1000f) * (currentMa / 1000f)
        } else {
            0f
        }

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val rawCycles = batteryIntent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
            if (rawCycles >= 0) rawCycles else null
        } else {
            null
        }

        if (prevBatteryLevel >= 0 && prevBatteryElapsedMs > 0L && nowElapsed > prevBatteryElapsedMs) {
            val deltaPct = pct - prevBatteryLevel
            val elapsedHours = (nowElapsed - prevBatteryElapsedMs) / 3_600_000.0
            if (abs(deltaPct) >= 1 && elapsedHours > 0.001) {
                lastRatePerHour = (deltaPct / elapsedHours).toFloat()
                prevBatteryLevel = pct
                prevBatteryElapsedMs = nowElapsed
            }
        } else {
            prevBatteryLevel = pct
            prevBatteryElapsedMs = nowElapsed
        }

        val estimatedRemaining = lastRatePerHour?.let { rate ->
            when {
                isCharging && rate > 0.5f && pct < 100 -> {
                    val hours = (100 - pct) / rate
                    formatDurationHours(hours, "to full")
                }
                !isCharging && rate < -0.5f && pct > 0 -> {
                    val hours = pct / abs(rate)
                    formatDurationHours(hours, "left")
                }
                else -> null
            }
        }

        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }

        val chargingTier = ChargingTier.classify(isCharging, watts, chargeType)
        val peakChargeWatts = if (isCharging && watts > 0f) {
            preferences.updatePeakChargeWattsIfHigher(watts)
        } else {
            preferences.getPeakChargeWatts()
        }
        val cableQualityNote = when {
            !isCharging -> ""
            watts <= 0f -> "Measuring current…"
            peakChargeWatts <= 0f || watts >= peakChargeWatts * 0.85f ->
                String.format(Locale.US, "Optimal (%.1fW vs %.1fW peak)", watts, peakChargeWatts)
            watts >= peakChargeWatts * 0.50f ->
                String.format(Locale.US, "Moderate (%.0f%% of %.1fW peak)", (watts / peakChargeWatts) * 100f, peakChargeWatts)
            else ->
                String.format(Locale.US, "Below peak — check cable/brick (%.1fW vs %.1fW)", watts, peakChargeWatts)
        }

        return BatteryTelemetry(
            levelPercent = pct,
            isCharging = isCharging,
            chargeType = chargeType,
            voltageMv = voltageMv,
            currentMa = currentMa,
            wattageWatts = watts,
            chargingTier = chargingTier,
            peakChargeWatts = peakChargeWatts,
            cableQualityNote = cableQualityNote,
            healthLabel = healthLabel,
            cycleCount = cycleCount,
            ratePercentPerHour = lastRatePerHour,
            estimatedRemainingLabel = estimatedRemaining,
            status = StatusEvaluator.evaluateBattery(pct, isCharging)
        )
    }

    private fun formatDurationHours(hours: Float, suffix: String): String {
        val totalMinutes = (hours * 60f).toInt().coerceIn(1, 99 * 60)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return if (h > 0) {
            String.format(Locale.US, "~%dh %dm %s", h, m, suffix)
        } else {
            String.format(Locale.US, "~%dm %s", m, suffix)
        }
    }
}

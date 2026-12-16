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
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.pulsebento.monitor.data.model.BatteryTelemetry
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
import kotlin.math.abs

class TelemetryCollector(private val context: Context) {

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
        val usagePercent = readProcStatCpu() ?: readFallbackCpu(coreCount)
        val (curMhz, maxMhz) = readCpuFrequencies(coreCount)

        cpuHistory.add(usagePercent)
        return CpuTelemetry(
            usagePercent = usagePercent,
            coreCount = coreCount,
            currentFreqMhz = curMhz,
            maxFreqMhz = maxMhz,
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

    private fun readFallbackCpu(coreCount: Int): Float {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowProcCpu = Process.getElapsedCpuTime()
        val usage = if (prevSampleElapsedMs > 0L && nowElapsed > prevSampleElapsedMs) {
            val wallDelta = (nowElapsed - prevSampleElapsedMs).toFloat()
            val cpuDelta = (nowProcCpu - prevProcessCpuMs).coerceAtLeast(0L).toFloat()
            val procLoad = (cpuDelta / (wallDelta * coreCount)) * 100f
            val (curMhz, maxMhz) = readCpuFrequencies(coreCount)
            val freqLoad = if (maxMhz > 0 && curMhz > 0) (curMhz.toFloat() / maxMhz) * 42f else 18f
            (procLoad + freqLoad).coerceIn(4f, 100f)
        } else {
            val (curMhz, maxMhz) = readCpuFrequencies(coreCount)
            if (maxMhz > 0 && curMhz > 0) ((curMhz.toFloat() / maxMhz) * 40f).coerceIn(6f, 85f) else 18f
        }
        prevSampleElapsedMs = nowElapsed
        prevProcessCpuMs = nowProcCpu
        return usage
    }

    private fun readCpuFrequencies(coreCount: Int): Pair<Int, Int> {
        var curSumKhz = 0L
        var curCount = 0
        var maxKhz = 0L
        for (i in 0 until coreCount) {
            runCatching {
                val curFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                if (curFile.canRead()) {
                    val v = curFile.readText().trim().toLongOrNull()
                    if (v != null && v > 0L) {
                        curSumKhz += v
                        curCount++
                    }
                }
                val maxFile = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (maxFile.canRead()) {
                    val v = maxFile.readText().trim().toLongOrNull()
                    if (v != null && v > maxKhz) {
                        maxKhz = v
                    }
                }
            }
        }
        val curMhz = if (curCount > 0) ((curSumKhz / curCount) / 1000L).toInt() else 0
        val maxMhz = (maxKhz / 1000L).toInt()
        return curMhz to maxMhz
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

        var ssid = if (isWifi) "Wi-Fi Connected" else "Offline"
        var linkSpeed = 0
        var rssi = -100

        if (isWifi) {
            val wifiInfo = extractWifiInfo(caps)
            if (wifiInfo != null) {
                linkSpeed = wifiInfo.linkSpeed.coerceAtLeast(0)
                rssi = wifiInfo.rssi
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
            isConnected = isWifi,
            ssid = ssid,
            downloadBytesPerSec = downBps,
            uploadBytesPerSec = upBps,
            linkSpeedMbps = linkSpeed,
            rssiDbm = rssi,
            downloadHistoryMbps = wifiDownHistory.snapshot(),
            uploadHistoryMbps = wifiUpHistory.snapshot(),
            status = if (isWifi) StatusLevel.NOMINAL else StatusLevel.WARNING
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

    private fun collectBattery(batteryIntent: Intent?): BatteryTelemetry {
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

        return BatteryTelemetry(
            levelPercent = pct,
            isCharging = isCharging,
            chargeType = chargeType,
            voltageMv = voltageMv,
            currentMa = currentMa,
            wattageWatts = watts,
            healthLabel = healthLabel,
            status = StatusEvaluator.evaluateBattery(pct, isCharging)
        )
    }
}
